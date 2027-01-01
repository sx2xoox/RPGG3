package kr.rift.gear;

import java.util.UUID;
import kr.rift.Rift;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** 바닥에 떨어진 장비. 주인에게만 보이고, 다가가면 끌려온다. 못 주웠어도 시간이 지나면 가방으로 들어간다. */
public final class LootDrop extends Entity {
	private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, Rift.id("loot"));
	public static final EntityType<LootDrop> TYPE = EntityType.Builder.<LootDrop>of(LootDrop::new, MobCategory.MISC).noLootTable().noSave().noSummon().sized(0.5F, 0.6F).clientTrackingRange(6).updateInterval(1).build(KEY);
	private static final EntityDataAccessor<Integer> GRADE = SynchedEntityData.defineId(LootDrop.class, EntityDataSerializers.INT);
	private static final int REST = 18, KEEP = 1200;

	private UUID owner;
	private Gear gear;

	public LootDrop(EntityType<LootDrop> type, Level level) {
		super(type, level);
	}

	static void register() {
		Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, TYPE);
	}

	/** 쓰러진 자리에서 주인 쪽으로 부채꼴로 튀어나온다. */
	static void toss(ServerLevel level, Entity from, ServerPlayer owner, Gear gear, int i, int n) {
		Vec3 to = owner.position().subtract(from.position()).multiply(1, 0, 1).normalize().yRot((float) ((i - (n - 1) / 2.0) * 0.6));
		// 멀리서 쓰러진 거인의 몫은 받는 사람 가까이에 떨어진다
		Vec3 at = owner.distanceTo(from) > 24 ? owner.position().subtract(to.scale(5)).add(0, 1.5, 0) : from.position().add(0, Math.min(1.5, from.getBbHeight() * 0.4), 0);
		toss(level, at, new Vec3(to.x * 0.24, 0.34, to.z * 0.24), owner, gear);
	}

	public static void toss(ServerLevel level, Vec3 at, Vec3 speed, ServerPlayer owner, Gear gear) {
		LootDrop d = new LootDrop(TYPE, level);
		d.owner = owner.getUUID();
		d.gear = gear;
		d.entityData.set(GRADE, gear.grade().ordinal());
		d.snapTo(at.x, at.y, at.z, 0, 0);
		d.setDeltaMovement(speed);
		level.addFreshEntity(d);
	}

	public boolean isFor(ServerPlayer p) {
		return p.getUUID().equals(owner);
	}

	void pocket(ServerPlayer p) {
		discard();
		if (kr.rift.run.Raid.carrying(p)) {
			return;
		}
		Armory.of(p).add(gear);
		p.setAttached(Armory.KIT, Armory.of(p));
	}

	public Grade grade() {
		return Grade.values()[entityData.get(GRADE)];
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		b.define(GRADE, 0);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this);
	}

	@Override
	protected double getDefaultGravity() {
		return 0.04;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			getInterpolation().interpolate();
			return;
		}
		ServerPlayer p = level.getServer().getPlayerList().getPlayer(owner);
		if (p == null) {
			// 접속이 끊긴 사람 것은 잠시 두었다가 사라진다
			if (tickCount > KEEP) {
				discard();
			}
			return;
		}
		Vec3 to = p.position().add(0, 0.8, 0).subtract(position());
		double far = p.level() == level && p.isAlive() ? to.length() : 1000;
		if (tickCount > KEEP || tickCount > REST && far < 1.2) {
			discard();
			Armory.pick(p, gear);
			return;
		}
		if (tickCount > REST && far < 5) {
			noPhysics = true;
			setDeltaMovement(getDeltaMovement().scale(0.6).add(to.normalize().scale(0.22)));
		} else {
			noPhysics = false;
			applyGravity();
			setDeltaMovement(getDeltaMovement().multiply(onGround() ? 0.5 : 0.96, 0.98, onGround() ? 0.5 : 0.96));
		}
		move(MoverType.SELF, getDeltaMovement());
	}

	@Override
	public boolean broadcastToPlayer(ServerPlayer p) {
		return p.getUUID().equals(owner);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
	}
}
