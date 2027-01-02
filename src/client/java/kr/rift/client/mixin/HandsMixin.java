package kr.rift.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kr.rift.gear.Edge;
import kr.rift.item.RiftItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 해머는 치켜들었다가 내려치고, 할버드는 옆으로 길게 벤다. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class HandsMixin {
	@Inject(method = "applyItemSwingAnimation", at = @At("HEAD"), cancellable = true)
	private void rift$heavy(InteractionHand hand, float at, PoseStack pose, SwingDescription swing, int side, HumanoidArm arm, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (hand != InteractionHand.MAIN_HAND || mc.player == null || at <= 0 || swing == null) {
			return;
		}
		ItemStack held = mc.player.getMainHandItem();
		if (held.is(RiftItems.get(Edge.HAMMER.item))) {
			float up = Mth.sin(Math.clamp(at / 0.42F, 0, 1) * (float) Math.PI / 2), down = Math.clamp((at - 0.42F) / 0.1F, 0, 1), back = Math.clamp((at - 0.68F) / 0.32F, 0, 1);
			float lift = up * (1 - down), fall = down * down * (1 - back * back * (3 - 2 * back));
			pose.translate(side * (-0.1F * lift - 0.3F * fall), 0.34F * lift - 0.24F * fall, 0.16F * lift - 0.34F * fall);
			pose.rotateDegrees(Axis.XP, 46 * lift - 62 * fall);
			pose.rotateDegrees(Axis.ZP, side * (-10 * lift + 16 * fall));
			ci.cancel();
		} else if (held.is(RiftItems.get(Edge.HALBERD.item)) && swing.animation().type() == net.minecraft.world.item.SwingAnimationType.STAB) {
			float back = Mth.sin(Math.clamp(at / 0.16F, 0, 1) * (float) Math.PI), out = Math.clamp((at - 0.1F) / 0.16F, 0, 1) * (1 - Math.clamp((at - 0.45F) / 0.55F, 0, 1));
			pose.translate(side * -0.34F * out, 0.1F * out, 0.1F * back - 0.95F * out);
			pose.rotateDegrees(Axis.XP, -26 * out);
			ci.cancel();
		}
	}
}
