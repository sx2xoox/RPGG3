package kr.rift.client.ride;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import kr.rift.Rift;
import kr.rift.client.fx.Sounds;
import kr.rift.client.mob.Rig;
import kr.rift.ride.MetroSeat;
import kr.rift.ride.Vehicle;
import kr.rift.world.Ferry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 유람선을 시간표대로 그리고, 배와 제트스키가 지나간 물 위에 물거품을 남긴다. */
public final class Boats {
	private static final int SEE = 320, KEEP = 64;
	private static final double TOP = Ferry.SURFACE + 0.03;
	private static final RenderType HULL = RenderTypes.entityCutout(Rift.id("textures/mob/ferry.png")), LIT = RenderTypes.eyes(Rift.id("textures/mob/ferry_glow.png"));
	private static final RenderType FOAM = RenderTypes.entityTranslucent(Rift.id("textures/fx/foam.png"));
	private static final Random RNG = new Random();
	private static Rig rig;

	/** 배가 지나간 자리 한 마디. */
	private static final class Wash {
		final Vec3 at, side;
		final float power, wide;
		final int seed;
		int age;

		Wash(Vec3 at, Vec3 side, float power, float wide) {
			this.at = at;
			this.side = side;
			this.power = power;
			this.wide = wide;
			seed = RNG.nextInt(1 << 20);
		}
	}

	private static final class Drop {
		Vec3 at, old, go;
		final float size;
		final int color;
		int left;

		Drop(Vec3 at, Vec3 go, float size, int color, int left) {
			this.at = old = at;
			this.go = go;
			this.size = size;
			this.color = color;
			this.left = left;
		}
	}

	/** 탈것 번호나 -1-유람선 번호마다 남긴 자취. */
	private static final Map<Integer, ArrayDeque<Wash>> TRAILS = new HashMap<>();
	private static final List<Drop> DROPS = new ArrayList<>();

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.player == null) {
				TRAILS.clear();
				DROPS.clear();
			} else if (!mc.isPaused()) {
				tick(mc);
			}
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(Boats::draw);
	}

	private static void tick(Minecraft mc) {
		TRAILS.values().forEach(q -> {
			q.forEach(w -> w.age++);
			while (!q.isEmpty() && q.peekFirst().age > KEEP) {
				q.removeFirst();
			}
		});
		TRAILS.values().removeIf(ArrayDeque::isEmpty);
		DROPS.removeIf(d -> --d.left <= 0 || d.at.y < TOP - 0.05 && d.go.y < 0);
		for (Drop d : DROPS) {
			d.old = d.at;
			d.at = d.at.add(d.go);
			d.go = d.go.multiply(0.97, 1, 0.97).add(0, -0.035, 0);
		}
		Vec3 me = mc.player.position();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof Vehicle v) || !v.ride.boat()) {
				continue;
			}
			float fast = Math.min(1.3F, Math.abs(v.speed) / v.ride.top);
			if (fast < 0.06F || v.getY() > TOP + 0.5) {
				continue;
			}
			float a = v.getYRot() * Mth.DEG_TO_RAD;
			Vec3 f = new Vec3(-Mth.sin(a), 0, Mth.cos(a)), r = new Vec3(-f.z, 0, f.x), from = new Vec3(v.getX(), TOP, v.getZ());
			trail(v.getId(), from.subtract(f.scale(1.3)), r, Math.min(1, fast * 1.25F), 0.62F, 0.22);
			if (me.distanceTo(from) > 90) {
				continue;
			}
			// 뱃머리 양옆으로 가르는 물과 추진기 뒤로 솟는 물
			for (int k = 0; k < 11 * fast + 1; k++) {
				int s = RNG.nextBoolean() ? 1 : -1;
				Vec3 at = from.add(f.scale(1.25 - RNG.nextDouble() * 1.6)).add(r.scale(s * (0.55 + RNG.nextDouble() * 0.25)));
				drop(at, f.scale(v.speed * (0.25 + RNG.nextDouble() * 0.25)).add(r.scale(s * (0.07 + RNG.nextDouble() * 0.17) * fast)).add(0, (0.1 + RNG.nextDouble() * 0.3) * fast, 0), fast);
			}
			for (int k = 0; k < 13 * fast; k++) {
				Vec3 at = from.subtract(f.scale(1.7 + RNG.nextDouble() * 0.5)).add(r.scale((RNG.nextDouble() - 0.5) * 0.9));
				drop(at, f.scale(-0.05 - RNG.nextDouble() * 0.16).add(r.scale((RNG.nextDouble() - 0.5) * 0.2)).add(0, (0.13 + RNG.nextDouble() * 0.28) * fast, 0), fast);
			}
		}
		for (int i = 0; i < Ferry.BOATS; i++) {
			Ferry.Boat b = Ferry.boat(i, MetroSeat.clock);
			double far = b.at().distanceTo(me);
			if (far > SEE) {
				continue;
			}
			double was = Ferry.boat(i, MetroSeat.clock - 1).since();
			if (b.since() >= 0 && was < 0) {
				Sounds.play(b.at().add(0, 5, 0), "ferry_bell");
			} else if (was >= 0 && b.since() < 0) {
				Sounds.play(b.at().add(0, 8, 0), "ferry_horn");
			}
			if (b.speed() > 0.08) {
				float a = b.yaw() * Mth.DEG_TO_RAD, p = (float) (b.speed() / 0.85);
				Vec3 f = new Vec3(-Mth.sin(a), 0, Mth.cos(a)), r = new Vec3(-f.z, 0, f.x);
				trail(-1 - i, new Vec3(b.at().x, TOP, b.at().z).subtract(f.scale(10.4)), r, p * 0.85F, 2.6F, 0.5);
				if (far < 90 && RNG.nextFloat() < p) {
					int s = RNG.nextBoolean() ? 1 : -1;
					drop(new Vec3(b.at().x, TOP, b.at().z).add(f.scale(8.5)).add(r.scale(s * 2.7)), f.scale(0.1).add(r.scale(s * 0.09)).add(0, 0.13 * p, 0), p);
				}
			}
		}
	}

	private static void drop(Vec3 at, Vec3 go, float power) {
		if (DROPS.size() < 900) {
			int k = RNG.nextInt(10);
			DROPS.add(new Drop(at, go, 0.022F + RNG.nextFloat() * RNG.nextFloat() * 0.07F * Math.min(1, power + 0.3F), k < 5 ? 0xF4FCFC : k < 8 ? 0xBDEBEC : 0x7FDDE2, 16 + RNG.nextInt(14)));
		}
	}

	private static void trail(int id, Vec3 at, Vec3 side, float power, float wide, double step) {
		ArrayDeque<Wash> q = TRAILS.computeIfAbsent(id, k -> new ArrayDeque<>());
		Wash last = q.peekLast();
		if (last != null && last.at.distanceTo(at) > 12) {
			q.clear();
			last = null;
		}
		if (last == null) {
			q.add(new Wash(at, side, power, wide));
			return;
		}
		// 빠를 때도 마디 사이가 벌어지지 않게 채운다
		Vec3 d = at.subtract(last.at);
		int n = (int) (d.length() / step);
		for (int k = 1; k <= n; k++) {
			q.add(new Wash(last.at.add(d.scale((double) k / n)), side, power, wide));
		}
	}

	private static void draw(LevelSubmitContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.level.dimension() != Level.OVERWORLD) {
			return;
		}
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		double time = Trains.now(partial);
		for (int i = 0; i < Ferry.BOATS; i++) {
			Ferry.Boat b = Ferry.boat(i, time);
			if (Math.hypot(b.at().x - cam.x, b.at().z - cam.z) < SEE) {
				ferry(ctx, mc.level, cam, b, time + i * 41);
			}
		}
		if (TRAILS.isEmpty() && DROPS.isEmpty()) {
			return;
		}
		ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), FOAM, (pose, out) -> {
			for (ArrayDeque<Wash> q : TRAILS.values()) {
				if (q.peekLast().at.distanceTo(cam) > 200) {
					continue;
				}
				int light = LightCoordsUtil.getLightCoords(mc.level, BlockPos.containing(q.peekLast().at.add(0, 1.2, 0)));
				for (Wash w : q) {
					foam(pose, out, w, cam, partial, light);
				}
			}
			for (Drop d : DROPS) {
				Vec3 at = d.old.lerp(d.at, partial);
				cube(pose, out, at.subtract(cam), d.size * Math.min(1, d.left / 8F), d.color, LightCoordsUtil.getLightCoords(mc.level, BlockPos.containing(at.add(0, 0.3, 0))));
			}
		});
	}

	private static void ferry(LevelSubmitContext ctx, Level level, Vec3 cam, Ferry.Boat b, double time) {
		if (rig == null) {
			rig = new Rig("ferry");
		}
		PoseStack stack = ctx.poseStack();
		stack.pushPose();
		stack.translate(b.at().x - cam.x, b.at().y - cam.y + Math.sin(time * 0.05) * 0.05, b.at().z - cam.z);
		stack.rotate(Axis.YP.rotationDegrees(180 - b.yaw()));
		stack.rotate(Axis.XP.rotationDegrees((float) (Math.sin(time * 0.041) * 0.35 + b.speed() * 0.7)));
		stack.rotate(Axis.ZP.rotationDegrees((float) Math.sin(time * 0.033) * 0.6F));
		Rig.Pose pose = rig.pose();
		pose.turn("radar", 0, (float) (time * 4 % 360), 0);
		int light = LightCoordsUtil.getLightCoords(level, BlockPos.containing(b.at().add(0, 9, 0)));
		rig.draw(stack, pose, level.isLoaded(BlockPos.containing(b.at())) ? light : 0xF00000, OverlayTexture.NO_OVERLAY, -1, (at, body, lit) -> {
			ctx.submitNodeCollector().submitCustomGeometry(at, HULL, body::accept);
			ctx.submitNodeCollector().submitCustomGeometry(at, LIT, lit::accept);
		});
		stack.popPose();
	}

	private static int mix(int a, int b) {
		int h = a * 374761393 + b * 668265263;
		h = (h ^ h >>> 13) * 1274126177;
		return (h ^ h >>> 16) & 0x7fffffff;
	}

	/** 포말 한 칸의 크기(블록). 모두 이 격자에 맞춰 놓여 잘게 부서진 한 덩어리로 보인다. */
	private static final double GRAIN = 0.125;

	/** 한 마디의 물거품: 가운데는 추진기가 휘저은 잔거품, 양옆으로는 벌어지며 흩어지는 물마루. */
	private static void foam(PoseStack.Pose pose, VertexConsumer out, Wash w, Vec3 cam, float partial, int light) {
		float t = (w.age + partial) / KEEP, fade = (1 - t) * w.power;
		if (fade <= 0.02F) {
			return;
		}
		double open = w.wide * (1 + t * 2.3);
		Vec3 along = new Vec3(-w.side.z, 0, w.side.x);
		int edge = w.wide > 1 ? 9 : 5, mid = w.wide > 1 ? 16 : 7;
		for (int k = 0; k < edge * 2 + mid; k++) {
			int h = mix(w.seed, k), h2 = mix(h, 17);
			boolean rim = k < edge * 2;
			// 늦게까지 남는 칸과 먼저 꺼지는 칸이 섞인다
			float life = (h % 1000) / 1000F, left = rim ? 1 - t * 1.15F : 1 - t * 1.9F;
			if (life > left) {
				continue;
			}
			double a = (h2 % 1000) / 1000.0, u = rim ? (k % 2 == 0 ? 1 : -1) * open * (1 - a * a * 0.42) : (a * 2 - 1) * w.wide * (0.72 + t * 0.5), f = ((h2 / 1000 % 1000) / 1000.0 - 0.5) * w.wide * 0.9;
			Vec3 at = w.at.add(w.side.scale(u)).add(along.scale(f));
			int wideX = 1 + h2 % 3, wideZ = 1 + h2 / 7 % 3, pick = h / 1000 % 10;
			int rgb = rim ? pick < 6 ? 0xF1FBFB : 0xB9E6E8 : pick < 4 ? 0xEAF8F8 : pick < 8 ? 0x9FDDE1 : 0x5FC6CE;
			double x = Math.floor(at.x / GRAIN) * GRAIN, z = Math.floor(at.z / GRAIN) * GRAIN, y = at.y + (h2 % 5) * 0.004;
			int c = alpha(Math.min(1, (left - life) * 5) * (0.35F + 0.6F * fade)) | rgb;
			double x1 = x + wideX * GRAIN, z1 = z + wideZ * GRAIN;
			put(pose, out, new Vec3[] {new Vec3(x - cam.x, y - cam.y, z - cam.z), new Vec3(x - cam.x, y - cam.y, z1 - cam.z), new Vec3(x1 - cam.x, y - cam.y, z1 - cam.z), new Vec3(x1 - cam.x, y - cam.y, z - cam.z)}, c, light, 0, 1, 0);
		}
	}

	private static int alpha(float a) {
		return Math.round(Math.clamp(a, 0, 1) * 255) << 24;
	}

	private static void cube(PoseStack.Pose pose, VertexConsumer out, Vec3 c, float r, int rgb, int light) {
		for (int n = 0; n < 6; n++) {
			Vec3 f = n < 2 ? new Vec3(0, n == 0 ? r : -r, 0) : n < 4 ? new Vec3(n == 2 ? r : -r, 0, 0) : new Vec3(0, 0, n == 4 ? r : -r);
			if (f.dot(c) > 0) {
				continue;      // 등진 면은 그리지 않는다
			}
			Vec3 u = n < 2 ? new Vec3(r, 0, 0) : new Vec3(0, r, 0), v = n < 2 || n < 4 ? new Vec3(0, 0, r) : new Vec3(r, 0, 0), m = c.add(f);
			put(pose, out, new Vec3[] {m.subtract(u).subtract(v), m.subtract(u).add(v), m.add(u).add(v), m.add(u).subtract(v)}, 0xFF000000 | rgb, light, 0, 1, 0);
		}
	}

	private static void put(PoseStack.Pose pose, VertexConsumer out, Vec3[] q, int color, int light, float nx, float ny, float nz) {
		for (int k = 0; k < 4; k++) {
			out.addVertex(pose, (float) q[k].x, (float) q[k].y, (float) q[k].z).setColor(color).setUv(k < 2 ? 0 : 1, k == 0 || k == 3 ? 0 : 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
		}
	}

	private Boats() {
	}
}
