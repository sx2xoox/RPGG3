package kr.rift.client.mixin;

import kr.rift.client.hud.DeliveryScreen;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 배달 화면을 열면 세워 둔 바이크 옆으로 시점이 옮겨 간다. */
@Mixin(Camera.class)
abstract class CameraMixin {
	@Shadow
	private boolean detached;

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(Vec3 position);

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void rift$bike(float partial, CallbackInfo ci) {
		DeliveryScreen.View v = DeliveryScreen.view(partial);
		if (v != null) {
			detached = true;
			setRotation(v.yaw(), v.pitch());
			setPosition(v.at());
		}
	}
}
