package kr.rift.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import kr.rift.client.wear.Dress;
import kr.rift.wear.Outfit;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 사람의 몸은 바닐라 스킨 대신 입은 옷으로 그린다. 관전 중이거나 숨은 사람은 원래대로 둔다. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
	@WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"))
	private void rift$dress(SubmitNodeCollector out, Model<?> model, Object state, PoseStack stack, RenderType type, int light, int overlay, int tint, UvMapping uv, int outline, Operation<Void> old) {
		Outfit o = state instanceof AvatarRenderState s && !s.isInvisible && !s.isSpectator ? s.getData(Dress.OUTFIT) : null;
		if (o == null) {
			old.call(out, model, state, stack, type, light, overlay, tint, uv, outline);
			return;
		}
		PlayerModel m = (PlayerModel) model;
		m.setupAnim((AvatarRenderState) state);
		Dress.body(o, m, stack, out, light, overlay);
	}
}
