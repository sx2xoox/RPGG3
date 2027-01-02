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
			trail(v.getId(), from.subtract(f.scale(1.3)), r, Math.min(1, fast * 1.25F), 0.62F, 0.55);
			if (me.distanceTo(from) > 90) {
				continue;
			}
			// 뱃머리 양옆으로 가르는 물과 추진기 뒤로 솟는 물
			for (int k = 0; k < 5 * fast + 1; k++) {
				int s = RNG.nextBoolean() ? 1 : -1;
				Vec3 at = from.add(f.scale(1.25 - RNG.nextDouble() * 1.6)).add(r.scale(s * (0.55 + RNG.nextDouble() * 0.25)));
				drop(at, f.scale(v.speed * (0.25 + RNG.nextDouble() * 0.25)).add(r.scale(s * (0.07 + RNG.nextDouble() * 0.17) * fast)).add(0, (0.1 + RNG.nextDouble() * 0.2) * fast, 0), fast);
			}
			for (int k = 0; k < 6 * fast; k++) {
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
				trail(-1 - i, new Vec3(b.at().x, TOP, b.at().z).subtract(f.scale(10.4)), r, p * 0.85F, 2.6F, 0.75);
				if (far < 90 && RNG.nextFloat() < p) {
					int s = RNG.nextBoolean() ? 1 : -1;
					drop(new Vec3(b.at().x, TOP, b.at().z).add(f.scale(8.5)).add(r.scale(s * 2.7)), f.scale(0.1).add(r.scale(s * 0.09)).add(0, 0.13 * p, 0), p);
				}
			}
		}
	}

	private static void drop(Vec3 at, Vec3 go, float power) {
		if (DROPS.size() < 420) {
			int k = RNG.nextInt(10);
			DROPS.add(new Drop(at, go, 0.05F + RNG.nextFloat() * 0.09F * Math.min(1, power + 0.3F), k < 5 ? 0xF4FCFC : k < 8 ? 0xBDEBEC : 0x7FDDE2, 16 + RNG.nextInt(14)));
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

	/** 한 마디의 물거품: 양옆으로 벌어지는 두 줄과 가운데의 잔거품. */
	private static void foam(PoseStack.Pose pose, VertexConsumer out, Wash w, Vec3 cam, float partial, int light) {
		float t = (w.age + partial) / KEEP, fade = (1 - t) * w.power;
		if (fade <= 0.02F) {
			return;
		}
		double open = w.wide * (1 + t * 2.3);
		for (int s = -1; s <= 1; s += 2) {
			for (int k = 0; k < 3; k++) {
				int h = mix(w.seed, s * 5 + k);
				if (h % 100 > 128 * (1 - t) - k * 16) {
					continue;
				}
				double u = open - k * w.wide * 0.24 + (h / 100 % 10 - 5) * 0.022 * w.wide, size = (0.13 + h / 1000 % 10 * 0.016) * Math.sqrt(w.wide + 0.5);
				tile(pose, out, w.at.add(w.side.scale(s * u)).subtract(cam), w.side, size, alpha(fade * (k == 0 ? 0.95F : 0.6F)) | (k == 0 ? 0xF4FCFC : 0xBFE9EA), light);
			}
		}
		// 추진기가 휘저은 가운데 물
		for (int k = 0; k < 4; k++) {
			int h = mix(w.seed, 40 + k);
			if (t > 0.55F || h % 100 > 105 * (1 - t * 1.8)) {
				continue;
			}
			double u = (k - 1.5 + (h / 100 % 10 - 5) * 0.07) * w.wide * 0.34;
			tile(pose, out, w.at.add(w.side.scale(u)).subtract(cam), w.side, (0.14 + h / 1000 % 10 * 0.014) * Math.sqrt(w.wide + 0.5), alpha(fade * (1 - t * 1.6F) * 0.9F) | (h % 3 == 0 ? 0x8FE0E4 : 0xE9F8F8), light);
		}
	}

	private static int alpha(float a) {
		return Math.round(Math.clamp(a, 0, 1) * 255) << 24;
	}

	private static void tile(PoseStack.Pose pose, VertexConsumer out, Vec3 c, Vec3 side, double r, int color, int light) {
		Vec3 a = side.scale(r), b = new Vec3(-side.z, 0, side.x).scale(r);
		put(pose, out, new Vec3[] {c.subtract(a).subtract(b), c.subtract(a).add(b), c.add(a).add(b), c.add(a).subtract(b)}, color, light, 0, 1, 0);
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
