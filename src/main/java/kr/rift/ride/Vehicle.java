package kr.rift.ride;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import kr.rift.Rift;
import kr.rift.combat.Combat;
import kr.rift.grow.Perk;
import kr.rift.grow.Training;
import kr.rift.mob.RiftMob;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 타고 다니는 바이크와 차. 운전하는 사람의 화면에서 움직임을 계산하고 서버가 확인한다. */
public final class Vehicle extends Entity {
	private static final Map<Ride, EntityType<Vehicle>> TYPES = new EnumMap<>(Ride.class);
	private static final EntityDataAccessor<Boolean> BOOST = SynchedEntityData.defineId(Vehicle.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> LOAD = SynchedEntityData.defineId(Vehicle.class, EntityDataSerializers.INT);
	private static final Identifier CAMERA = Rift.id("ride");
	public static final int BOOST_TIME = 34;
	/** 운전하는 사람이 제동 키를 누르고 있는가(클라이언트). */
	public static boolean brake;

	public final Ride ride;
	/** 앞으로 나아가는 속도. 운전하는 쪽에서만 정확하다. */
	public float speed;
	/** 그리기용: 굴러간 거리, 기울기, 핸들, 앞뒤 숙임과 각각의 직전 값. */
	public float rolled, rolledO, lean, leanO, steer, steerO, pitch, pitchO;
	/** 벽에 부딪힌 세기(클라이언트가 소리를 내고 지운다). */
	public float bump;
	private float turned;
	private int boost, sunk;
	private Vec3 last;
	private final Map<Integer, Integer> hit = new HashMap<>();

	private Vehicle(EntityType<Vehicle> type, Level level, Ride ride) {
		super(type, level);
		this.ride = ride;
		blocksBuilding = true;
	}

	public static void register() {
		for (Ride r : Ride.values()) {
			ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Rift.id(r.id()));
			TYPES.put(r, Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<Vehicle>of((t, l) -> new Vehicle(t, l, r), MobCategory.MISC)
				.noLootTable().noSummon().sized(r.width, r.height).clientTrackingRange(10).updateInterval(1).build(key)));
		}
	}

	public static EntityType<Vehicle> type(Ride r) {
		return TYPES.get(r);
	}

	public static Vehicle create(Ride r, Level level) {
		return new Vehicle(type(r), level, r);
	}

	/** 이 사람이 운전하고 있는 탈것. 아니면 null. */
	public static Vehicle driven(Entity p) {
		return p != null && p.getVehicle() instanceof Vehicle v && v.getControllingPassenger() == p ? v : null;
	}

	public boolean boosting() {
		return entityData.get(BOOST);
	}

	/** 실은 짐: 0 없음, 1 짐, 2 무거운 짐. */
	public int load() {
		return entityData.get(LOAD);
	}

	public void load(int kind) {
		entityData.set(LOAD, kind);
	}

	/** 지금 태울 수 있는 사람 수. 바이크는 짐칸이 뒷자리를 차지한다. */
	private int room() {
		return ride == Ride.BIKE && load() > 0 ? 1 : ride.seats.length;
	}

	public void boost() {
		boost = BOOST_TIME;
		entityData.set(BOOST, true);
	}

	private Vec3 ahead(float yaw) {
		return new Vec3(-Mth.sin(yaw * Mth.DEG_TO_RAD), 0, Mth.cos(yaw * Mth.DEG_TO_RAD));
	}

	@Override
	public void tick() {
		rolledO = rolled;
		leanO = lean;
		steerO = steer;
		pitchO = pitch;
		super.tick();
		Vec3 from = position();
		if (isLocalInstanceAuthoritative()) {
			if (level().isClientSide() && getControllingPassenger() instanceof LivingEntity driver) {
				drive(driver.zza, driver.xxa, brake);
			} else {
				speed = 0;
				coast();
			}
		} else {
			setDeltaMovement(Vec3.ZERO);
		}
		if (level() instanceof ServerLevel level) {
			serve(level);
		} else {
			look(isLocalInstanceAuthoritative() ? position().subtract(from) : position().subtract(xo, yo, zo));
		}
	}

	private void coast() {
		Vec3 v = getDeltaMovement();
		setDeltaMovement(v.x * 0.6, onGround() ? -0.08 : v.y - 0.08, v.z * 0.6);
		move(MoverType.SELF, getDeltaMovement());
	}

	private void drive(float gas, float side, boolean stop) {
		boolean ground = onGround();
		if (ground) {
			speed = ride.push(speed, gas, stop, boosting(), getControllingPassenger() instanceof Player p ? 1 + Training.of(p).value(Perk.DRIVING) / 100 : 1);
			if (load() == 2) {
				speed = Math.min(speed, ride.top * (boosting() ? 1.1F : 0.82F));
			}
		}
		if (isInWater()) {
			speed *= 0.86F;
		}
		float turn = -Math.signum(side) * ride.turn(speed, stop) * (ground ? 1 : 0.35F);
		turned += (turn - turned) * 0.35F;
		if (Math.abs(turned) > 0.02F && !(blocked(position(), getYRot() + turned) && !blocked(position(), getYRot()))) {
			setYRot(getYRot() + turned);
		}
		// 바퀴 방향으로는 속도대로, 옆으로는 조금씩만 미끄러진다
		Vec3 f = ahead(getYRot()), r = new Vec3(-f.z, 0, f.x), v = getDeltaMovement();
		double drift = v.dot(r) * (ground ? stop ? 0.94 : ride.slide : 1), fwd = ground ? speed : v.dot(f);
		Vec3 go = f.scale(fwd).add(r.scale(drift));
		double fall = ground ? Math.min(v.y, 0) - 0.08 : v.y - 0.08;
		if (!blocked(position(), getYRot()) && blocked(position().add(go), getYRot())) {
			crash(go);
			go = Vec3.ZERO;
		}
		setDeltaMovement(go.x, Math.max(-2.5, fall), go.z);
		Vec3 was = position();
		move(MoverType.SELF, getDeltaMovement());
		Vec3 did = position().subtract(was);
		double want = go.horizontalDistance(), got = did.horizontalDistance();
		if (horizontalCollision && want > 0.12 && got < want * 0.55) {
			crash(go);
		} else {
			setDeltaMovement(go.x, onGround() ? 0 : getDeltaMovement().y, go.z);
		}
	}

	private void crash(Vec3 go) {
		bump = (float) go.horizontalDistance();
		speed *= -0.18F;
		setDeltaMovement(go.scale(-0.15));
	}

	/** 앞뒤 범퍼가 벽에 닿는가. 오를 수 있는 턱은 넘긴다. */
	private boolean blocked(Vec3 at, float yaw) {
		Vec3 f = ahead(yaw);
		double w = Math.min(ride.width, 1.7) * 0.42;
		for (int s = -1; s <= 1; s += 2) {
			Vec3 c = at.add(f.scale(s * ride.reach));
			if (!level().noCollision(this, new AABB(c.x - w, c.y + ride.step + 0.02, c.z - w, c.x + w, c.y + Math.max(ride.height, ride.step + 0.3), c.z + w))) {
				return true;
			}
		}
		return false;
	}

	/** 이 자리에 세울 수 있는가. */
	boolean fits(Vec3 at, float yaw) {
		Vec3 f = ahead(yaw);
		double w = ride.width * 0.48;
		for (int s = -1; s <= 1; s++) {
			Vec3 c = at.add(f.scale(s * ride.reach));
			if (!level().noCollision(this, new AABB(c.x - w, c.y + 0.12, c.z - w, c.x + w, c.y + ride.height, c.z + w))) {
				return false;
			}
		}
		return true;
	}

	private void look(Vec3 moved) {
		Vec3 f = ahead(getYRot());
		float go = (float) moved.dot(f), yaw = Mth.wrapDegrees(getYRot() - yRotO);
		if (!isLocalInstanceAuthoritative()) {
			speed += (go - speed) * 0.4F;
		}
		rolled += go;
		float hard = ride == Ride.BIKE ? 7.5F : -1.1F;      // 바이크는 안쪽으로, 차는 바깥쪽으로 기운다
		lean += (Math.clamp(yaw * go * hard, -34, 34) - lean) * 0.25F;
		steer += (Math.clamp(yaw * (Math.abs(go) < 0.05F ? 0 : 7), -28, 28) - steer) * 0.35F;
		float slope = moved.horizontalDistance() > 0.05 ? (float) (Math.atan2(moved.y, moved.horizontalDistance()) * Mth.RAD_TO_DEG) * Math.signum(go) : 0;
		pitch += (Math.clamp(slope, -28, 28) - pitch) * 0.18F;
	}

	private void serve(ServerLevel level) {
		if (boost > 0 && --boost == 0) {
			entityData.set(BOOST, false);
		}
		sunk = isUnderWater() ? sunk + 1 : 0;
		if (sunk > 30) {
			ejectPassengers();
			discard();
			return;
		}
		Vec3 v = last == null ? Vec3.ZERO : position().subtract(last);
		last = position();
		double fast = v.horizontalDistance();
		if (!(getControllingPassenger() instanceof ServerPlayer p) || fast < 0.25 || fast > 6) {
			return;
		}
		Vec3 dir = v.multiply(1, 0, 1).normalize();
		AABB front = getBoundingBox().inflate(0.35, 0, 0.35).expandTowards(dir.scale(ride.reach));
		for (RiftMob m : level.getEntitiesOfClass(RiftMob.class, front, LivingEntity::isAlive)) {
			if (hit.getOrDefault(m.getId(), 0) <= tickCount && m.position().subtract(position()).dot(dir) > -0.4) {
				hit.put(m.getId(), tickCount + 12);
				Combat.ram(p, m, (float) Math.min(1.4, fast / ride.top) * ride.ram, dir, 0.7 + fast * 0.6);
			}
		}
	}

	@Override
	public LivingEntity getControllingPassenger() {
		return getFirstPassenger() instanceof Player p ? p : null;
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
		if (player.isSecondaryUseActive() || getPassengers().size() >= room()) {
			return InteractionResult.PASS;
		}
		return level().isClientSide() || player.startRiding(this) ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	@Override
	protected boolean canAddPassenger(Entity e) {
		return e instanceof Player && getPassengers().size() < room();
	}

	@Override
	protected void addPassenger(Entity e) {
		super.addPassenger(e);
		if (e instanceof ServerPlayer p) {
			p.getAttribute(Attributes.CAMERA_DISTANCE).addOrUpdateTransientModifier(new AttributeModifier(CAMERA, ride.back, AttributeModifier.Operation.ADD_VALUE));
		}
	}

	@Override
	protected void removePassenger(Entity e) {
		super.removePassenger(e);
		if (e instanceof ServerPlayer p) {
			p.getAttribute(Attributes.CAMERA_DISTANCE).removeModifier(CAMERA);
		}
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) {
		Vec3 s = ride.seats[Math.clamp(getPassengers().indexOf(e), 0, ride.seats.length - 1)];
		// 자리의 x 는 오른쪽, 바닐라 좌표에서 앞을 볼 때 왼쪽이 +x 다
		return new Vec3(-s.x, s.y, s.z).yRot(-getYRot() * Mth.DEG_TO_RAD);
	}

	@Override
	protected void positionRider(Entity e, Entity.MoveFunction move) {
		super.positionRider(e, move);
		// 핸들을 꺾은 만큼 시선도 함께 돈다
		if (e.isLocalInstanceAuthoritative() && getControllingPassenger() == e) {
			float d = Mth.wrapDegrees(getYRot() - yRotO);
			e.setYRot(e.getYRot() + d);
			e.setYHeadRot(e.getYHeadRot() + d);
		}
		e.setYBodyRot(getYRot());
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity e) {
		Vec3 f = ahead(getYRot()), left = new Vec3(f.z, 0, -f.x);
		double side = ride.width / 2 + 0.55, end = ride.reach + ride.width / 2 + 0.6;
		for (Vec3 o : new Vec3[] {left.scale(side), left.scale(-side), f.scale(-end), f.scale(end)}) {
			for (double y : new double[] {0, 1, -1}) {
				Vec3 at = position().add(o).add(0, y, 0);
				AABB box = e.getDimensions(Pose.STANDING).makeBoundingBox(at);
				if (level().noCollision(e, box) && !level().noCollision(e, box.move(0, -1.1, 0))) {
					e.setPose(Pose.STANDING);
					return at;
				}
			}
		}
		return super.getDismountLocationForPassenger(e);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	/** 월드에는 남기지 않는다. 다시 들어오면 새로 부른다. */
	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public float maxUpStep() {
		return ride.step;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean canBeCollidedWith(Entity other) {
		return getPassengers().isEmpty() && !(other instanceof RiftMob);
	}

	@Override
	protected Entity.MovementEmission getMovementEmission() {
		return Entity.MovementEmission.NONE;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		b.define(BOOST, false);
		b.define(LOAD, 0);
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
