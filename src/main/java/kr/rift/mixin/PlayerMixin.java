package kr.rift.mixin;

import kr.rift.ride.MetroSeat;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 달리는 지하철에서는 웅크려도 곧바로 내리지 않는다. 자리가 다음 역까지 기다린다. */
@Mixin(Player.class)
abstract class PlayerMixin {
	@Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
	private void rift$seated(CallbackInfoReturnable<Boolean> out) {
		if (((Player) (Object) this).getVehicle() instanceof MetroSeat || ((Player) (Object) this).getVehicle() instanceof kr.rift.ride.FerrySeat) {
			out.setReturnValue(false);
		}
	}
}
