package kr.rift.client.mixin;

import kr.rift.client.ClientState;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 조준경을 보면 시야가 좁아져 멀리 있는 것이 크게 보인다. */
@Mixin(Camera.class)
abstract class ScopeMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void rift$zoom(float partial, CallbackInfoReturnable<Float> ci) {
		if (ClientState.scope > 0) {
			ci.setReturnValue(ci.getReturnValue() * (1 - 0.74F * ClientState.scope));
		}
	}
}
