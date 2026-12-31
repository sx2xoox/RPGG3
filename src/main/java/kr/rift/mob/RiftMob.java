package kr.rift.mob;

import java.util.List;
import kr.rift.Rift;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.net.Packets;
import kr.rift.quest.Contracts;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 모든 몬스터의 바탕. 바닐라 목표(goal)는 쓰지 않는다.
 * 한 번에 한 행동만 하고, 행동 번호를 클라이언트에 맞춰 보내 같은 시간축으로 움직임을 그린다.
 */
public abstract class RiftMob extends Monster {
	public static final int IDLE = 0, WINDUP = 1, STRIKE = 2, RECOVER = 3;
	private static final ResourceKey<DamageType> STRIKE_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Rift.id("strike"));
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(RiftMob.class, EntityDataSerializers.INT);

	/** 현재 행동이 시작된 뒤 지난 틱. 서버와 클라이언트가 각자 센다. */
	public int actionTime;
	/** 침식 단계. 단계마다 10% 단단하고 아파진다. */
	public int stage = 1;
	protected int rest = 20;
	private int unseen;

	protected RiftMob(EntityType<? extends RiftMob> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		super.defineSynchedData(b);
		b.define(ACTION, 0);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> a) {
		super.onSyncedDataUpdated(a);
		if (a.equals(ACTION)) {
			actionTime = 0;
		}
	}

	public int action() {
		return entityData.get(ACTION) & 0xFF;
	}

	/** 같은 행동을 연달아 해도 새로 시작한 것으로 전해지게 윗자리를 센다. */
	protected void act(int action) {
		entityData.set(ACTION, (entityData.get(ACTION) & ~0xFF) + 0x100 | action);
		actionTime = 0;
	}

	@Override
	public void tick() {
		super.tick();
		actionTime++;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		LivingEntity t = getTarget();
		if (t == null || !t.isAlive() || t.isSpectator() || t instanceof Player p && p.isCreative() || t.distanceTo(this) > sight() * 1.5 || unseen > 200) {
			t = level.getNearestPlayer(getX(), getY(), getZ(), sight(), e -> e instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator() && hasLineOfSight(p));
			setTarget(t);
			unseen = 0;
		}
		rest = Math.max(0, rest - 1);
		if (t == null) {
			getNavigation().stop();
			if (action() != IDLE) {
				act(IDLE);
			}
			return;
		}
		unseen = hasLineOfSight(t) ? 0 : unseen + 1;
		think(level, t, t.distanceTo(this));
	}

	protected abstract void think(ServerLevel level, LivingEntity target, float dist);

	protected double sight() {
		return 32;
	}

	/** 공격자 위치에 따른 피해 배율. 1 초과는 약점, 1 미만은 막힘. */
	public float taken(Vec3 attacker) {
		return 1;
	}

	/** 보스가 아니면 늘 1. */
	public int phase() {
		return 1;
	}

	/** 몸이 길어 엔티티 상자 하나로 덮이지 않는 몬스터의 맞는 자리. 비어 있으면 엔티티 상자만 쓴다. */
	public List<AABB> parts() {
		return List.of();
	}

	/** 겨눈 선에 맞는 것. 보통 상자와 몸통 조각을 함께 보고 가장 가까운 것을 고른다. */
	public static EntityHitResult pick(Entity by, Vec3 from, Vec3 to, java.util.function.Predicate<Entity> ok) {
		EntityHitResult best = ProjectileUtil.getEntityHitResult(by, from, to, new AABB(from, to).inflate(1), ok, from.distanceToSqr(to));
		double d = best == null ? Double.MAX_VALUE : best.getEntity().getBoundingBox().clip(from, to).orElse(from).distanceToSqr(from);
		for (RiftMob m : by.level().getEntitiesOfClass(RiftMob.class, new AABB(from, to).inflate(8), m -> ok.test(m))) {
			for (AABB b : m.parts()) {
				Vec3 at = b.contains(from) ? from : b.clip(from, to).orElse(null);
				if (at != null && at.distanceToSqr(from) < d) {
					d = at.distanceToSqr(from);
					best = new EntityHitResult(m, at);
				}
			}
		}
		return best;
	}

	/** 점에서 몸까지의 거리의 제곱. */
	public static double nearSqr(Entity e, Vec3 c) {
		double d = e.getBoundingBox().distanceToSqr(c);
		if (e instanceof RiftMob m) {
			for (AABB b : m.parts()) {
				d = Math.min(d, b.distanceToSqr(c));
			}
		}
		return d;
	}

	/** 몸 정면과 공격자 사이의 수평 각(0 정면, 180 등 뒤). */
	protected float angleTo(Vec3 p) {
		return MobRules.angle(yBodyRot, p.x - getX(), p.z - getZ());
	}

	/** 한 틱에 정해진 각도까지만 돌아선다. 큰 몬스터의 옆과 뒤를 잡을 수 있는 이유다. */
	protected void turnTo(Vec3 p, float max) {
		float want = (float) (Mth.atan2(p.z - getZ(), p.x - getX()) * Mth.RAD_TO_DEG) - 90;
		float yaw = Mth.approachDegrees(yBodyRot, want, max);
		setYRot(yaw);
		yBodyRot = yaw;
		yHeadRot = yaw;
	}

	protected Vec3 facing() {
		return Vec3.directionFromRotation(0, yBodyRot);
	}

	protected void strike(ServerLevel level, LivingEntity e, float amount, double push, double lift) {
		if (Combat.parry(e, this)) {
			return;
		}
		DamageSource src = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(STRIKE_DAMAGE), this);
		if (e.hurtServer(level, src, amount * Gear.growth(stage) / Combat.HP_SCALE)) {
			Combat.struck(e, this);
			Vec3 d = e.position().subtract(position()).multiply(1, 0, 1).normalize();
			e.setDeltaMovement(d.x * push, lift, d.z * push);
			e.syncVelocity = true;
			fx(Packets.FX_HIT, e.getBoundingBox().getCenter(), e.getBoundingBox().getCenter(), 1);
		}
	}

	/** 앞쪽 부채꼴 안의 사람들을 때린다. */
	protected void sweep(ServerLevel level, double reach, float halfAngle, float amount, double push, double lift) {
		for (Player p : players(level, position(), reach)) {
			if (angleTo(p.position()) <= halfAngle) {
				strike(level, p, amount, push, lift);
			}
		}
	}

	protected List<Player> players(ServerLevel level, Vec3 c, double r) {
		return level.getEntitiesOfClass(Player.class, new AABB(c, c).inflate(r + 1, 8, r + 1), p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && Math.abs(p.getY() - c.y) < 6 && p.position().subtract(c).horizontalDistance() <= r);
	}

	protected void fx(int kind, Vec3 a, Vec3 b, int n) {
		Combat.fx(this, kind, a, b, n);
	}

	@Override
	public void die(DamageSource source) {
		boolean first = !dead && !isRemoved();
		super.die(source);
		if (first && level() instanceof ServerLevel) {
			Armory.loot(this);
			Contracts.killed(this);
		}
	}

	public int deathLength() {
		return 24;
	}

	@Override
	protected void tickDeath() {
		if (deathTime == 1 && level() instanceof ServerLevel) {
			Vec3 c = getBoundingBox().getCenter();
			fx(Packets.FX_SHATTER, c, c, (int) Math.ceil(getBbHeight()));
		}
		if (++deathTime >= deathLength() && !level().isClientSide()) {
			remove(Entity.RemovalReason.KILLED);
		}
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return null;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return null;
	}

	@Override
	public boolean removeWhenFarAway(double d) {
		return false;
	}
}
