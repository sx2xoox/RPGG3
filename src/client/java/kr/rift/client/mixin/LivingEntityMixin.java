package kr.rift.client.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 사람이 쓰러질 때 나오는 네모 연기를 뺀다. 눈앞을 통째로 가린다. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Inject(method = "makePoofParticles", at = @At("HEAD"), cancellable = true)
	private void rift$noPoof(CallbackInfo ci) {
		if ((Object) this instanceof Player) {
			ci.cancel();
		}
	}
}
