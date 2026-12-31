package kr.rift.combat;

import kr.rift.Rift;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** 사격장 표적. 움직이지 않고, 맞으면 뒤로 젖혀졌다 돌아온다. */
public final class TrainingTarget extends LivingEntity {
	public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, Rift.id("training_target"));
	public static final EntityType<TrainingTarget> TYPE = EntityType.Builder.<TrainingTarget>of(TrainingTarget::new, MobCategory.MISC).noLootTable().sized(0.9F, 1.95F).clientTrackingRange(8).build(KEY);

	public TrainingTarget(EntityType<TrainingTarget> type, Level level) {
		super(type, level);
	}

	public static void register() {
		Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, TYPE);
		FabricDefaultAttributeRegistry.register(TYPE, LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 5).add(Attributes.KNOCKBACK_RESISTANCE, 1));
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public HumanoidArm getMainArm() {
		return HumanoidArm.RIGHT;
	}
}
