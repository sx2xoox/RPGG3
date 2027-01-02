package kr.rift.client.mixin;

import kr.rift.client.hud.CraftScreen;
import kr.rift.ride.MetroSeat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 지하철에 앉아 있거나 조준경을 볼 때는 손과 무기를 내려 둔다. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
	private void rift$lower(CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && (mc.player.getVehicle() instanceof MetroSeat || mc.player.getVehicle() instanceof kr.rift.ride.FerrySeat || CraftScreen.up() || kr.rift.client.ClientState.scope > 0.5F)) {
			ci.cancel();
		}
	}
}
