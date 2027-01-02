package kr.rift.client.street;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import kr.rift.Rift;
import kr.rift.client.mob.Rig;
import kr.rift.street.Person;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** 거리의 사람. 걸음에 맞춰 팔다리를 흔들고, 손에 든 것이 있는 팔은 덜 흔든다. */
public final class PersonRenderer extends EntityRenderer<Person, PersonRenderer.State> {
	private record Look(Rig rig, RenderType solid, RenderType glow) {
	}

	private static final Map<String, Look> LOOKS = new HashMap<>();

	public static final class State extends EntityRenderState {
		float age, yaw, head, nod, step, stride;
		int kind;
		String look;
		/** 편 우산의 무늬. 안 들었으면 -1. */
		int umbrella;
	}

	public PersonRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
		shadowRadius = 0.4F;
	}

	private static Look look(String name) {
		return LOOKS.computeIfAbsent(name, n -> new Look(new Rig(n), RenderTypes.entityCutout(Rift.id("textures/mob/" + n + ".png")), RenderTypes.eyes(Rift.id("textures/mob/" + n + "_glow.png"))));
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(Person p, State s, float partial) {
		super.extractRenderState(p, s, partial);
		s.age = p.tickCount + partial + p.getId() * 13;
		s.yaw = Mth.rotLerp(partial, p.yRotO, p.getYRot());
		s.head = Mth.lerp(partial, p.headO, p.head);
		s.nod = Mth.lerp(partial, p.nodO, p.nod);
		s.step = Mth.lerp(partial, p.stepO, p.step);
		s.stride = Mth.lerp(partial, p.strideO, p.stride);
		s.kind = p.kind();
		s.umbrella = s.stride < 1.2F && kr.rift.client.fx.Rain.wet((net.minecraft.client.multiplayer.ClientLevel) p.level(), p.getX(), p.getY(), p.getZ()) ? SHADES[Math.floorMod(p.getUUID().hashCode(), SHADES.length)] : -1;
		s.look = "person_" + s.kind + (s.kind < Person.CITIZEN ? "" : "_" + Math.min(2, p.outfit()));
	}

	/** 오른팔과 왼팔이 걸음을 따라 흔들리는 정도, 그리고 가만히 있을 때의 팔 자세(오른팔 x z, 왼팔 x z). */
	private static final float[][] ARMS = {
		{0.8F, 0.1F, 0, 0, 34, -6}, {0.8F, 0.25F, 0, 0, 0, 0}, {0.35F, 0.8F, 14, 0, 0, 0}, {0.7F, 0.7F, 0, 3, 0, -3}, {0, 0, 24, -22, 24, 22},
		{0.25F, 0.15F, 0, 0, 30, -4}, {0.5F, 0.9F, 0, 4, 0, 0}, {0.9F, 0.35F, 0, 0, 0, 0}, {0.8F, 0.15F, 0, 0, 12, 0}, {0.1F, 0.25F, 16, 0, 0, -3}, {0.15F, 0.7F, 0, 0, 0, 0}};

	/** 남색이 가장 흔하고, 비닐우산이 그다음이다. */
	private static final int[] SHADES = {0, 0, 0, 2, 2, 1, 3, 3};

	/** 오른손에 이미 든 것이 있는 사람은 왼손으로 우산을 든다. */
	private static boolean left(int kind) {
		return kind == 2 || kind == 5 || kind == 6 || kind >= 9;
	}

	private static void pose(Rig.Pose p, State s) {
		float w = Math.min(1, s.stride), run = Math.clamp(s.stride - 1, 0, 0.6F) / 0.6F, t = s.step * Mth.TWO_PI, leg = Mth.sin(t) * w * (27 + run * 20), breath = Mth.sin(s.age * 0.07F);
		float[] a = ARMS[s.kind];
		float bob = Math.abs(Mth.cos(t)) * w * (0.5F + run * 0.7F), lean = run * 11;
		p.turn("right_leg", leg, 0, 0).turn("left_leg", -leg, 0, 0);
		float right = -leg * a[0] * (1 + run * 0.5F), left = leg * a[1] * (1 + run * 0.5F);
		p.turn("right_arm", right + a[2] + lean * 0.6F, 0, a[3] + 1.2F + breath * 0.8F).turn("left_arm", left + a[4] + lean * 0.6F, 0, a[5] - 1.2F - breath * 0.8F);
		if (s.umbrella >= 0) {
			p.turn(left(s.kind) ? "left_arm" : "right_arm", 62 + bob, left(s.kind) ? -8 : 8, 0);
		}
		p.turn("body", -lean, Mth.sin(t) * w * 3, 0).turn("head", s.nod, -s.head, 0);
		for (String b : new String[] {"body", "head", "right_arm", "left_arm"}) {
			p.move(b, 0, bob + breath * 0.08F, 0);
		}
		// 노인은 걸음이 짧고 등이 조금 굽었다
		if (s.kind == 10 || s.kind == 8) {
			p.turn("body", -4, 0, 0).move("head", 0, -0.3F, -0.6F);
		}
	}

	@Override
	public void submit(State s, PoseStack stack, SubmitNodeCollector out, CameraRenderState camera) {
		Look l = look(s.look);
		Rig.Pose pose = l.rig.pose();
		pose(pose, s);
		stack.pushPose();
		stack.rotate(Axis.YP.rotationDegrees(180 - s.yaw));
		stack.scale(0.94F, 0.94F, 0.94F);
		l.rig.draw(stack, pose, s.lightCoords, OverlayTexture.NO_OVERLAY, -1, (at, body, lit) -> {
			out.submitCustomGeometry(at, l.solid, body::accept);
			if (l.rig.glows) {
				out.submitCustomGeometry(at, l.glow, lit::accept);
			}
		});
		if (s.umbrella >= 0) {
			Look u = LOOKS.computeIfAbsent("umbrella_" + s.umbrella, n -> new Look(new Rig(n), n.endsWith("2") ? RenderTypes.entityTranslucent(Rift.id("textures/mob/" + n + ".png")) : RenderTypes.entityCutout(Rift.id("textures/mob/" + n + ".png")), null));
			float side = left(s.kind) ? -1 : 1;
			stack.translate(side * 5.4F / 16, (18.2F + Math.abs(Mth.cos(s.step * Mth.TWO_PI)) * 0.5F) / 16, -9.4F / 16);
			stack.rotate(Axis.XP.rotationDegrees(13));
			stack.rotate(Axis.ZP.rotationDegrees(side * 9));
			u.rig.draw(stack, u.rig.pose(), s.lightCoords, OverlayTexture.NO_OVERLAY, -1, (at, body, lit) -> out.submitCustomGeometry(at, u.solid, body::accept));
		}
		stack.popPose();
		super.submit(s, stack, out, camera);
	}
}
