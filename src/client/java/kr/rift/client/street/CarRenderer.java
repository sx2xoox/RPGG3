package kr.rift.client.street;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.Map;
import kr.rift.Rift;
import kr.rift.client.mob.Rig;
import kr.rift.street.Car;
import kr.rift.street.Model;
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

/** 길을 달리는 차. 굴러간 만큼 바퀴가 돌고, 제동등과 방향지시등이 켜진다. */
public final class CarRenderer extends EntityRenderer<Car, CarRenderer.State> {
	private record Look(Rig rig, RenderType solid, RenderType glow) {
	}

	private static final Map<Model, Look> LOOKS = new EnumMap<>(Model.class);

	public static final class State extends EntityRenderState {
		float yaw, rolled, steer;
		int lamps;
		boolean blink;
		Model model;
	}

	public CarRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
		shadowRadius = 1.3F;
	}

	@Override
	protected AABB getBoundingBoxForCulling(Car c, float partial) {
		return c.getBoundingBox().inflate(0.5);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(Car c, State s, float partial) {
		super.extractRenderState(c, s, partial);
		s.yaw = Mth.rotLerp(partial, c.yRotO, c.getYRot());
		s.rolled = Mth.lerp(partial, c.rolledO, c.rolled);
		s.steer = Mth.lerp(partial, c.steerO, c.steer);
		s.lamps = c.lamps();
		s.blink = (c.tickCount + c.getId()) % 16 < 9;
		s.model = c.model();
	}

	@Override
	public void submit(State s, PoseStack stack, SubmitNodeCollector out, CameraRenderState camera) {
		Look l = LOOKS.computeIfAbsent(s.model, m -> new Look(new Rig(m.id), RenderTypes.entityCutout(Rift.id("textures/mob/" + m.id + ".png")), RenderTypes.eyes(Rift.id("textures/mob/" + m.id + "_glow.png"))));
		Rig.Pose pose = l.rig.pose();
		float spin = -s.rolled / s.model.wheel * Mth.RAD_TO_DEG % 360;
		if (l.rig.has("fl")) {
			pose.turn("fl", spin, -s.steer, 0).turn("fr", spin, -s.steer, 0).turn("bl", spin, 0, 0).turn("br", spin, 0, 0);
		}
		if (l.rig.has("stop")) {
			if ((s.lamps & Car.BRAKE) == 0) {
				pose.hide("stop");
			}
			if ((s.lamps & Car.RIGHT) == 0 || !s.blink) {
				pose.hide("turn_r");
			}
			if ((s.lamps & Car.LEFT) == 0 || !s.blink) {
				pose.hide("turn_l");
			}
		}
		// 경광등은 좌우가 번갈아, 한 번에 두 번씩 깜박인다
		if (l.rig.has("beacon_r")) {
			int k = (int) s.ageInTicks % 20;
			pose.hide(k < 3 || k >= 5 && k < 8 ? "beacon_b" : "beacon_r");
			if (k >= 3 && k < 5 || k >= 8 && k < 10 || k >= 13 && k < 15 || k >= 18) {
				pose.hide("beacon_r").hide("beacon_b");
			}
		}
		stack.pushPose();
		stack.rotate(Axis.YP.rotationDegrees(180 - s.yaw));
		l.rig.draw(stack, pose, s.lightCoords, OverlayTexture.NO_OVERLAY, -1, (at, body, lit) -> {
			out.submitCustomGeometry(at, l.solid, body::accept);
			out.submitCustomGeometry(at, l.glow, lit::accept);
		});
		stack.popPose();
		super.submit(s, stack, out, camera);
	}
}
