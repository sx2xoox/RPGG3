package kr.rift.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import kr.rift.Rift;
import kr.rift.client.fx.Halo;
import kr.rift.client.mob.Rig;
import kr.rift.gear.Grade;
import kr.rift.gear.LootDrop;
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
import net.minecraft.world.phys.Vec3;

/** 떨어진 장비: 등급 색 결정과 빛기둥. 등급이 높을수록 기둥이 높아 멀리서도 보인다. */
public final class LootRenderer extends EntityRenderer<LootDrop, LootRenderer.State> {
	public static final class State extends EntityRenderState {
		int grade;
		float age;
	}

	private final Rig rig = new Rig("crystal_small");
	private final RenderType[] solid = new RenderType[Grade.values().length], glow = new RenderType[solid.length];

	public LootRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
		shadowRadius = 0.2F;
		for (int i = 0; i < solid.length; i++) {
			solid[i] = RenderTypes.entityCutout(Rift.id("textures/mob/loot_" + i + ".png"));
			glow[i] = RenderTypes.eyes(Rift.id("textures/mob/loot_" + i + "_glow.png"));
		}
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(LootDrop e, State s, float partial) {
		super.extractRenderState(e, s, partial);
		s.grade = e.grade().ordinal();
		s.age = e.tickCount + partial;
	}

	@Override
	public void submit(State s, PoseStack stack, SubmitNodeCollector out, CameraRenderState camera) {
		int color = Grade.values()[s.grade].color;
		float in = Math.min(1, s.age / 14), bob = 0.12F + 0.05F * Mth.sin(s.age * 0.09F);
		stack.pushPose();
		stack.translate(0, bob, 0);
		stack.rotate(Axis.YP.rotationDegrees(s.age * 2.4F));
		stack.scale(0.42F, 0.42F, 0.42F);
		rig.draw(stack, rig.pose(), s.lightCoords, OverlayTexture.NO_OVERLAY, -1, (at, body, shine) -> {
			out.submitCustomGeometry(at, solid[s.grade], body::accept);
			out.submitCustomGeometry(at, glow[s.grade], shine::accept);
		});
		stack.popPose();
		// 몬스터가 쓰러진 섬광이 가시면서 기둥이 자란다
		float height = (1.3F + 0.75F * s.grade) * in, wide = 0.05F + 0.018F * s.grade;
		stack.pushPose();
		stack.rotate(Axis.YP.rotationDegrees(180 - camera.yRot));
		out.submitCustomGeometry(stack, Halo.TYPE, (p, b) -> {
			beam(p, b, wide * 2.4F, height, color, 0.26F);
			beam(p, b, wide * 0.7F, height * 0.86F, color, 0.6F);
			Halo.draw(p, b, new Vec3(0, 0.3, 0), new Vec3(0.55, 0, 0), new Vec3(0, 0.55, 0), color, 0.4F);
			Halo.draw(p, b, new Vec3(0, 0.03, 0), new Vec3(0.7, 0, 0), new Vec3(0, 0, 0.7), color, 0.5F);
		});
		stack.popPose();
		super.submit(s, stack, out, camera);
	}

	/** 가운데가 밝고 가장자리와 위로 갈수록 사라지는 세로 띠. */
	private static void beam(PoseStack.Pose p, VertexConsumer b, float w, float h, int rgb, float strength) {
		int lit = Math.round(255 * strength) << 24 | rgb, off = rgb;
		for (int side = -1; side <= 1; side += 2) {
			float[][] q = {{0, 0}, {side * w, 0}, {side * w * 0.4F, h}, {0, h}};
			for (int k = 0; k < 8; k++) {
				int i = k < 4 ? k : 7 - k;
				b.addVertex(p, q[i][0], q[i][1], 0).setColor(i == 0 ? lit : off);
			}
		}
	}

	@Override
	protected AABB getBoundingBoxForCulling(LootDrop e, float partial) {
		return super.getBoundingBoxForCulling(e, partial).inflate(1, 5, 1);
	}
}
