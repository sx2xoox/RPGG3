package kr.rift.client.wear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kr.rift.Rift;
import kr.rift.client.mob.Rig;
import kr.rift.wear.Outfit;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** 바닐라 사람 모델의 관절 위에 우리 옷과 얼굴을 입힌다. 자세와 손에 든 것은 그대로 이어진다. */
public final class Dress {
	public static final RenderStateDataKey<Outfit> OUTFIT = RenderStateDataKey.create(() -> "rift:outfit");
	private static final Dress[] ALL = new Dress[Outfit.values().length];
	private final Rig rig;
	private final RenderType solid, glow;

	private Dress(Outfit o) {
		String name = "outfit_" + o.ordinal();
		rig = new Rig(name);
		solid = RenderTypes.entityCutout(Rift.id("textures/mob/" + name + ".png"));
		glow = RenderTypes.eyes(Rift.id("textures/mob/" + name + "_glow.png"));
	}

	private static Dress of(Outfit o) {
		Dress d = ALL[o.ordinal()];
		return d != null ? d : (ALL[o.ordinal()] = new Dress(o));
	}

	public static void body(Outfit o, PlayerModel m, PoseStack stack, SubmitNodeCollector out, int light, int overlay) {
		Dress d = of(o);
		stack.pushPose();
		m.root().translateAndRotate(stack);
		d.part("head", m.head, stack, out, light, overlay);
		d.part("body", m.body, stack, out, light, overlay);
		d.part("right_arm", m.rightArm, stack, out, light, overlay);
		d.part("left_arm", m.leftArm, stack, out, light, overlay);
		d.part("right_leg", m.rightLeg, stack, out, light, overlay);
		d.part("left_leg", m.leftLeg, stack, out, light, overlay);
		stack.popPose();
	}

	public static void hand(Outfit o, boolean right, ModelPart arm, PoseStack stack, SubmitNodeCollector out, int light, int overlay) {
		of(o).part(right ? "right_arm" : "left_arm", arm, stack, out, light, overlay);
	}

	private void part(String bone, ModelPart at, PoseStack stack, SubmitNodeCollector out, int light, int overlay) {
		stack.pushPose();
		at.translateAndRotate(stack);
		// 바닐라 모델은 위아래가 뒤집힌 좌표를 쓴다
		stack.rotate(Axis.ZP.rotationDegrees(180));
		stack.scale(1 / 16F, 1 / 16F, 1 / 16F);
		rig.bone(bone, stack, light, overlay, (p, body, shine) -> {
			out.submitCustomGeometry(p, solid, body::accept);
			if (rig.glows) {
				out.submitCustomGeometry(p, glow, shine::accept);
			}
		});
		stack.popPose();
	}
}
