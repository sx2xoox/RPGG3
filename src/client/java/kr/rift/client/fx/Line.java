package kr.rift.client.fx;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import kr.rift.Rift;
import kr.rift.client.Keys;
import kr.rift.combat.Wire;
import kr.rift.net.Packets;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** 와이어: 모두의 화면에 줄을 그리고, 내 몸은 여기서 끌어당긴다. */
public final class Line {
	private static final int CYAN = 0x4FE3EC, WHITE = 0xF2FFFF;
	private static final Random RNG = new Random();

	private static final class Shot {
		final Vec3 to;
		final boolean held;
		int age, gone;

		Shot(Vec3 to, boolean held) {
			this.to = to;
			this.held = held;
		}
	}

	private static final Map<Integer, Shot> SHOTS = new HashMap<>();
	/** 지금 나를 끌어당기는 줄. */
	private static Wire.Line mine;
	private static int left;

	static void start(int owner, Vec3 to, boolean held) {
		SHOTS.put(owner, new Shot(to, held));
		LocalPlayer p = Minecraft.getInstance().player;
		if (held && p != null && p.getId() == owner) {
			// 서버가 건 자리를 향해 같은 규칙으로 길을 정한다
			Vec3 eye = p.getEyePosition(), dir = to.subtract(eye).normalize();
			var hit = p.level().clip(new net.minecraft.world.level.ClipContext(to.subtract(dir.scale(0.3)), to.add(dir.scale(0.3)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
			mine = hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? new Wire.Line(to, to, false) : Wire.line(p.level(), hit);
			left = Wire.TIME;
			if (p.onGround()) {
				p.setDeltaMovement(p.getDeltaMovement().add(0, 0.42, 0));
			}
		}
	}

	static void stop(int owner) {
		Shot s = SHOTS.get(owner);
		if (s != null && s.gone == 0) {
			s.gone = 1;
		}
		LocalPlayer p = Minecraft.getInstance().player;
		if (p != null && p.getId() == owner) {
			mine = null;
		}
	}

	public static boolean pulling() {
		return mine != null;
	}

	public static void clear() {
		SHOTS.clear();
		mine = null;
	}

	public static void tick(Minecraft mc, LocalPlayer p) {
		SHOTS.values().removeIf(s -> ++s.age > 160 || !s.held && s.age > 5 || s.gone > 0 && ++s.gone > 4);
		for (Map.Entry<Integer, Shot> e : SHOTS.entrySet()) {
			Shot s = e.getValue();
			if (s.held && s.gone == 0 && s.age % 2 == 0) {
				Effects.sparks(s.to, Vec3.ZERO, 2, 0.9, CYAN);
			}
		}
		if (mine == null) {
			return;
		}
		Vec3 v = --left <= 0 || p.isShiftKeyDown() || mc.options.keyJump.isDown() && left < Wire.TIME - 6 ? null : Wire.pull(p.position(), p.getDeltaMovement(), mine, p.horizontalCollision);
		if (v == null) {
			p.setDeltaMovement(Wire.release(p.position(), p.getDeltaMovement(), mine));
			mine = null;
			Keys.send(Packets.RELEASE);
		} else {
			p.setDeltaMovement(v);
			p.resetFallDistance();
		}
	}

	/** 줄이 나가는 곳. 내 눈에는 팔에 찬 발사기 끝, 남의 눈에는 손. */
	private static Vec3 hand(Minecraft mc, Entity e, float partial) {
		Vec3 eye = e.getEyePosition(partial), look = e.getViewVector(partial);
		Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(look);
		if (e == mc.player && mc.options.getCameraType().isFirstPerson()) {
			return mc.gameRenderer.mainCamera().position().add(look.scale(1.1)).add(right.scale(0.42)).add(up.scale(-0.27));
		}
		return eye.add(look.scale(0.7)).add(right.scale(0.35)).add(0, -0.35, 0);
	}

	static void draw(LevelSubmitContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		if (SHOTS.isEmpty() || mc.level == null) {
			return;
		}
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (Map.Entry<Integer, Shot> en : Map.copyOf(SHOTS).entrySet()) {
			Entity e = mc.level.getEntity(en.getKey());
			if (e == null) {
				continue;
			}
			Shot s = en.getValue();
			Vec3 a = hand(mc, e, partial).subtract(cam);
			// 쏘면 두 틱 만에 닿고, 놓으면 손 쪽으로 감긴다
			float out = Math.min(1, (s.age + partial) / 2.5F), back = s.gone > 0 ? Math.max(0, 1 - (s.gone + partial) / 4) : s.held ? 1 : Math.max(0, 1 - (s.age + partial - 2) / 3);
			Vec3 b = a.lerp(s.to.subtract(cam), out * Math.min(1, back));
			ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.eyes(Rift.id("textures/fx/beam.png")), (pose, buf) -> {
				strand(pose, buf, a, b, 0.075, CYAN, 0);
				strand(pose, buf, a, b, 0.05, CYAN, 0.16);
				strand(pose, buf, a, b, 0.03, WHITE, 0.03);
			});
			// 빛무리는 깊이를 쓰므로 줄보다 나중에 그린다
			ctx.submitNodeCollector().order(1).submitCustomGeometry(ctx.poseStack(), Halo.TYPE, (pose, buf) -> {
				for (Vec3 at : new Vec3[] {a, b}) {
					Vec3 n = at.normalize(), u = n.cross(new Vec3(0, 1, 0)).normalize().scale(at == a ? 0.16 : 0.55);
					Halo.draw(pose, buf, at, u, u.cross(n), CYAN, 0.8F);
				}
			});
		}
	}

	/** 떨리는 전기 한 가닥. 양 끝은 고정된다. */
	private static void strand(com.mojang.blaze3d.vertex.PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer out, Vec3 a, Vec3 b, double w, int color, double jitter) {
		int n = Math.clamp((int) (a.distanceTo(b) / 1.2), 4, 40);
		Vec3 last = a;
		for (int i = 1; i <= n; i++) {
			double t = i / (double) n, j = jitter * Math.sin(Math.PI * t);
			Vec3 q = a.lerp(b, t).add(RNG.nextGaussian() * j, RNG.nextGaussian() * j, RNG.nextGaussian() * j);
			// 멀어도 가늘어 사라지지 않게 거리만큼 굵힌다
			double k0 = w * (0.35 + last.length() * 0.035), k1 = w * (0.35 + q.length() * 0.035);
			Vec3 side = q.subtract(last).cross(last.add(q)).normalize();
			Effects.quad(pose, out, 0xFF000000 | color, last.subtract(side.scale(k0)), last.add(side.scale(k0)), q.add(side.scale(k1)), q.subtract(side.scale(k1)));
			last = q;
		}
	}

	private Line() {
	}
}
