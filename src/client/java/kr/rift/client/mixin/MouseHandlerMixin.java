package kr.rift.client.mixin;

import kr.rift.client.ClientState;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** 조준경으로 볼 때는 커진 만큼 마우스를 천천히 돌린다. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 0)
	private double rift$yaw(double v) {
		return v * (1 - 0.7 * ClientState.scope);
	}

	@ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 1)
	private double rift$pitch(double v) {
		return v * (1 - 0.7 * ClientState.scope);
	}
}
