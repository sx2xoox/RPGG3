package kr.rift.combat;

import kr.rift.Rift;
import kr.rift.gear.Slot;
import kr.rift.gear.Unique;
import kr.rift.mob.RiftMob;
import kr.rift.net.Packets;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** 어깨 위를 따라다니며 지정한 적을 쏘는 드론. 띄워 둔 채 다른 무기로 바꿔도 계속 싸운다. */
public final class Drone extends Entity {
	private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, Rift.id("drone"));
	public static final EntityType<Drone> TYPE = EntityType.Builder.<Drone>of(Drone::new, MobCategory.MISC).noLootTable().noSave().noSummon().sized(0.7F, 0.4F).clientTrackingRange(6).updateInterval(1).build(KEY);
	public static final int LIFE = 300, INTERVAL = 9;
	private static final double RANGE = 26;

	private ServerPlayer owner;
	private LivingEntity target;
	private int left = LIFE;

	public Drone(EntityType<Drone> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	static void register() {
		Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, TYPE);
	}

	static Drone launch(ServerPlayer p) {
		Drone d = new Drone(TYPE, p.level());
		d.owner = p;
		Vec3 at = d.home();
		d.snapTo(at.x, at.y - 0.8, at.z, p.getYRot(), 0);
		p.level().addFreshEntity(d);
		return d;
	}

	void order(LivingEntity e) {
		target = e;
	}

	private Vec3 home() {
		float yaw = owner.getYRot() * Mth.DEG_TO_RAD;
		return owner.position().add(-Mth.cos(yaw) * 1.9 - Mth.sin(yaw) * 3, 2.6, -Mth.sin(yaw) * 1.9 + Mth.cos(yaw) * 3);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			getInterpolation().interpolate();
			return;
		}
		if (owner == null || owner.isRemoved() || !owner.isAlive() || owner.isSpectator() || owner.level() != level || --left <= 0) {
			discard();
			return;
		}
		Vec3 to = home().subtract(position());
		if (to.length() > 24) {
			setPos(home());
		} else {
			setPos(position().add(to.scale(0.28)));
		}
		if (!sees(target)) {
			target = foes(level).stream().findFirst().orElse(null);
		}
		if (target == null) {
			setYRot(Mth.approachDegrees(getYRot(), owner.getYRot(), 14));
			setXRot(0);
			return;
		}
		Vec3 aim = target.getBoundingBox().getCenter().subtract(position());
		setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(aim.z, aim.x) * Mth.RAD_TO_DEG) - 90, 28));
		setXRot((float) -(Mth.atan2(aim.y, aim.horizontalDistance()) * Mth.RAD_TO_DEG));
		if (left % INTERVAL == 0) {
			fire(target);
			if (Combat.fighter(owner).stats.has(Unique.MAGPIE)) {
				foes(level).stream().filter(e -> e != target).findFirst().ifPresent(this::fire);
			}
		}
	}

	private void fire(LivingEntity e) {
		Fighter f = Combat.fighter(owner);
		Vec3 at = e.getBoundingBox().getCenter();
		int hit = Combat.damage(owner, e, f.outgoing(f.stats.main(Slot.DRONE)), position());
		Combat.mark(owner, e);
		Combat.fx(this, Packets.FX_DRONE, position().add(0, 0.15, 0), at, hit);
	}

	private boolean sees(LivingEntity e) {
		return e != null && e.isAlive() && e.distanceToSqr(this) < RANGE * RANGE && owner.hasLineOfSight(e);
	}

	private List<LivingEntity> foes(ServerLevel level) {
		return level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RANGE), e -> (e instanceof RiftMob || e instanceof TrainingTarget) && sees(e)).stream().sorted(Comparator.comparingDouble(this::distanceToSqr)).toList();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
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
