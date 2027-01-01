package kr.rift.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.math.Axis;
import kr.rift.client.ride.Riding;
import kr.rift.client.wear.Dress;
import kr.rift.ride.Ride;
import kr.rift.ride.Vehicle;
import kr.rift.wear.Outfit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 탈것에 탄 사람: 바이크에서는 몸을 숙이고 함께 기울며, 차 안에서는 보이지 않는다. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void rift$seat(Avatar who, AvatarRenderState s, float partial, CallbackInfo ci) {
		s.setData(Dress.OUTFIT, who instanceof Player p ? Outfit.of(p) : Outfit.WIND);
		Vehicle v = who.getVehicle() instanceof Vehicle x ? x : null;
		s.setData(Riding.SEAT, v == null ? null : new Riding.Seat(v.ride, Mth.lerp(partial, v.leanO, v.lean), Mth.lerp(partial, v.pitchO, v.pitch), Mth.lerp(partial, v.steerO, v.steer)));
		if (who == Minecraft.getInstance().player && kr.rift.client.hud.DeliveryScreen.view(partial) != null) {
			s.isInvisible = true;      // 배달 화면은 탈것만 비춘다
			s.isInvisibleToPlayer = true;
		}
		if (v == null) {
			return;
		}
		s.bodyRot = Mth.rotLerp(partial, v.yRotO, v.getYRot());
		if (v.ride != Ride.BIKE) {
			s.isInvisible = true;
			s.isInvisibleToPlayer = true;
			s.showCape = false;
		}
		if (v.ride != Ride.BIKE || v.getControllingPassenger() == who) {
			s.rightHandItemState.clear();
			s.leftHandItemState.clear();
			s.rightHandItemStack = ItemStack.EMPTY;
			s.leftHandItemStack = ItemStack.EMPTY;
		}
	}

	/** 1인칭에서 보이는 팔도 입은 옷의 소매로 그린다. */
	@WrapOperation(method = "submitHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModelPart(Lnet/minecraft/client/model/geom/ModelPart;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IILnet/minecraft/client/renderer/texture/UvMapping;)V"))
	private void rift$sleeve(SubmitNodeCollector out, ModelPart arm, PoseStack stack, RenderType type, int light, int overlay, UvMapping sprite, Operation<Void> old) {
		Player me = Minecraft.getInstance().player;
		if (me == null) {
			old.call(out, arm, stack, type, light, overlay, sprite);
		} else {
			Dress.hand(Outfit.of(me), arm == ((AvatarRenderer<?>) (Object) this).getModel().rightArm, arm, stack, out, light, overlay);
		}
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
	private void rift$lean(AvatarRenderState s, PoseStack stack, float body, float scale, CallbackInfo ci) {
		Riding.Seat seat = s.getData(Riding.SEAT);
		if (seat != null && seat.ride() == Ride.BIKE) {
			// 바이크 바닥을 축으로 함께 기울고, 엉덩이를 축으로 앞으로 숙인다
			stack.translate(0, -0.4F, 0);
			stack.rotate(Axis.ZP.rotationDegrees(-seat.lean()));
			stack.translate(0, 0.4F + 0.62F, 0);
			stack.rotate(Axis.XP.rotationDegrees(seat.pitch() - 27));
			stack.translate(0, -0.62F, 0);
		}
	}
}
