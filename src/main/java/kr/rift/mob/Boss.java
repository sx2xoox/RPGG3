package kr.rift.mob;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** 보스 공통: 체력이 절반이 되면 BREAK 동안 무적이 되었다가 2페이즈로 넘어간다. */
public abstract class Boss extends RiftMob {
	public static final int BREAK = 9;
	private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.INT);

	protected Boss(EntityType<? extends Boss> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		super.defineSynchedData(b);
		b.define(PHASE, 1);
	}

	@Override
	public int phase() {
		return entityData.get(PHASE);
	}

	protected void second() {
		entityData.set(PHASE, 2);
		act(BREAK);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return action() != BREAK && super.hurtServer(level, source, amount);
	}

	protected void finish(int at, int wait) {
		if (actionTime >= at) {
			rest = wait;
			act(IDLE);
		}
	}

	protected void turnUntil(LivingEntity t, int until, float speed) {
		if (actionTime < until) {
			turnTo(t.position(), speed);
		}
	}

	@Override
	protected double sight() {
		return 44;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public int deathLength() {
		return 70;
	}
}
