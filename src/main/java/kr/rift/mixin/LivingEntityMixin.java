package kr.rift.mixin;

import kr.rift.combat.Combat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** 결계가 켜져 있으면 받는 피해를 줄인다. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float rift$ward(float damage, ServerLevel level, DamageSource source) {
		return (Object) this instanceof ServerPlayer p ? Combat.fighter(p).incoming(damage) : damage;
	}
}
