package kr.rift.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kr.rift.Rift;
import kr.rift.mob.Boss;
import kr.rift.mob.Colossus;
import kr.rift.mob.Crawler;
import kr.rift.mob.RiftMob;
import kr.rift.mob.RiftMobs;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public final class RiftMobRenderer<T extends RiftMob> extends EntityRenderer<T, RiftMobRenderer.State> {
	/** 움직임 계산에 쓰는 값 전부. at 은 현재 행동이 시작된 뒤 지난 시간(틱). */
	public static final class State extends EntityRenderState {
		public float age, yaw, look, pitch, step, pace, at, death, flash;
		public int action, phase = 1;
		public float[] bend = {};
		/** 아직 만나지 못한 것. 윤곽만 보인다. */
		public boolean shade;
		/** 몬스터 대신 그릴 모형(도감의 물고기). */
		public String other;
	}

	@FunctionalInterface
	public interface Motion {
		void apply(Rig.Pose pose, State s);
	}

	private final Rig rig;
	private final Motion motion;
	private final RenderType[] solid, glow;
	/** 모형을 키워 그리는 배율. */
	private final float scale;
	private final boolean lit;

	public RiftMobRenderer(EntityRendererProvider.Context ctx, String name, Motion motion, float shadow, boolean phases, float scale) {
		super(ctx);
		this.scale = scale;
		rig = new Rig(name);
		lit = name.equals("titan") || name.equals("jelly");
		this.motion = motion;
		shadowRadius = shadow;
		String[] skins = phases ? new String[] {name, name + "_2"} : new String[] {name};
		solid = new RenderType[skins.length];
		glow = new RenderType[skins.length];
		for (int i = 0; i < skins.length; i++) {
			solid[i] = RenderTypes.entityCutout(Rift.id("textures/mob/" + skins[i] + ".png"));
			glow[i] = RenderTypes.eyes(Rift.id("textures/mob/" + skins[i] + "_glow.png"));
		}
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(T e, State s, float partial) {
		super.extractRenderState(e, s, partial);
		s.age = e.tickCount + partial;
		s.yaw = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
		s.look = Math.clamp(Mth.wrapDegrees(Mth.rotLerp(partial, e.yHeadRotO, e.yHeadRot) - s.yaw), -60F, 60F);
		s.pitch = e.getXRot(partial);
		s.step = e.walkAnimation.position(partial);
		s.pace = Math.min(1, e.walkAnimation.speed(partial));
		s.action = e.action();
		s.at = e.actionTime + partial;
		s.death = e.deathTime > 0 ? (e.deathTime + partial) / e.deathLength() : 0;
		s.flash = e.hurtTime > 6 ? 0.4F : 0;
		s.phase = e.phase();
		if (e instanceof Crawler c) {
			s.bend = s.bend.length == 0 ? new float[Crawler.SEGMENTS] : s.bend;
			for (int i = 0; i < s.bend.length; i++) {
				s.bend[i] = c.bend(i, partial);
			}
		}
		// 껍질이 터지는 순간에 맞춰 겉모습을 바꾼다
		if (s.phase == 2 && s.action == Boss.BREAK && s.at < 30) {
			s.phase = 1;
		}
	}

	private record Look(Rig rig, RenderType solid, RenderType glow) {
	}

	private static final java.util.Map<String, Look> OTHERS = new java.util.HashMap<>();

	private static void other(State s, PoseStack stack, SubmitNodeCollector out) {
		Look l = OTHERS.computeIfAbsent(s.other, n -> new Look(new Rig(n), RenderTypes.entityCutout(Rift.id("textures/mob/" + n + ".png")), RenderTypes.eyes(Rift.id("textures/mob/" + n + "_glow.png"))));
		Rig.Pose pose = l.rig.pose();
		pose.turn("rear", 0, Mth.sin(s.age * 0.16F) * 7, 0).turn("tail", 0, Mth.sin(s.age * 0.16F - 0.9F) * 13, 0);
		stack.pushPose();
		stack.rotate(Axis.YP.rotationDegrees(180 - s.yaw));
		if (s.shade) {
			l.rig.shade(stack, pose, OverlayTexture.NO_OVERLAY, (at, body, shine) -> out.submitCustomGeometry(at, l.solid, body::accept));
		} else {
			l.rig.draw(stack, pose, s.lightCoords, OverlayTexture.NO_OVERLAY, -1, (at, body, shine) -> {
				out.submitCustomGeometry(at, l.solid, body::accept);
				if (l.rig.glows) {
					out.submitCustomGeometry(at, l.glow, shine::accept);
				}
			});
		}
		stack.popPose();
	}

	@Override
	public void submit(State s, PoseStack stack, SubmitNodeCollector out, CameraRenderState camera) {
		if (s.other != null) {
			other(s, stack, out);
			return;
		}
		Rig.Pose pose = rig.pose();
		motion.apply(pose, s);
		stack.pushPose();
		stack.rotate(Axis.YP.rotationDegrees(180 - s.yaw));
		stack.scale(scale, scale, scale);
		float dim = 1;
		if (s.death > 0) {
			float t = Math.min(1, s.death);
			pose.burst(t * 7, t * t * 16);
			stack.scale(1, 1 - 0.55F * t * t, 1);
			dim = 1 - t;
		}
		if (s.shade) {
			rig.shade(stack, pose, OverlayTexture.NO_OVERLAY, (at, body, shine) -> out.submitCustomGeometry(at, solid[0], body::accept));
			stack.popPose();
			return;
		}
		// 붉은 신호 동안에는 몸의 빛이 전부 붉어진다
		boolean red = s.entityType == RiftMobs.COLOSSUS && s.action == Colossus.SIGNAL && s.at >= Colossus.AMBER && s.at < Colossus.RED_END;
		int i = Math.min(s.phase, solid.length) - 1, g = Math.round(255 * dim);
		// 큰 거인은 하늘의 틈이 비추고, 해파리는 제 등불이 비춘다
		int light = lit ? net.minecraft.util.LightCoordsUtil.pack(Math.max(8, net.minecraft.util.LightCoordsUtil.block(s.lightCoords)), 15) : s.lightCoords;
		rig.draw(stack, pose, light, OverlayTexture.pack(OverlayTexture.u(s.flash), OverlayTexture.v(false)), 0xFF000000 | g << 16 | (red ? g / 5 : g) << 8 | (red ? g / 6 : g), (at, body, shine) -> {
			out.submitCustomGeometry(at, solid[i], body::accept);
			out.submitCustomGeometry(at, glow[i], shine::accept);
		});
		stack.popPose();
		super.submit(s, stack, out, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(T e, float partial) {
		return super.getBoundingBoxForCulling(e, partial).inflate(e instanceof Crawler ? 7 : e.getBbHeight() * 0.8);
	}
}
