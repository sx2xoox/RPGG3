package kr.rift.client.mixin;

import kr.rift.client.fx.Rain;
import kr.rift.client.fx.Tear;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 비가 오거나 경보가 울리는 동안 하늘과 안개의 색을 바꾼다. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@Inject(method = "addEnvironmentAttributeLayers", at = @At("RETURN"))
	private void rift$tear(EnvironmentAttributeSystem.Builder b, CallbackInfoReturnable<EnvironmentAttributeSystem.Builder> ci) {
		Rain.air(b);
		Tear.air(b);
	}
}
