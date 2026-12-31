package kr.rift.client.mixin;

import kr.rift.client.ride.Riding;
import kr.rift.ride.Ride;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 바이크를 타는 자세: 손은 핸들에, 무릎은 연료통 옆에. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void rift$ride(AvatarRenderState s, CallbackInfo ci) {
		Riding.Seat seat = s.getData(Riding.SEAT);
		if (seat == null || seat.ride() != Ride.BIKE) {
			return;
		}
		HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
		float turn = seat.steer() * 0.006F;
		m.head.xRot -= 0.42F;
		m.rightArm.xRot = -1.02F - turn;
		m.leftArm.xRot = -1.02F + turn;
		m.rightArm.yRot = -0.12F;
		m.leftArm.yRot = 0.12F;
		m.rightArm.zRot = 0.12F;
		m.leftArm.zRot = -0.12F;
		m.rightLeg.xRot = m.leftLeg.xRot = -0.62F;
		m.rightLeg.yRot = 0.22F;
		m.leftLeg.yRot = -0.22F;
		m.rightLeg.zRot = 0.2F;
		m.leftLeg.zRot = -0.2F;
	}
}
