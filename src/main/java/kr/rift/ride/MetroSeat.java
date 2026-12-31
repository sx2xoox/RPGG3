package kr.rift.ride;

import kr.rift.Rift;
import kr.rift.world.Metro;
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
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** 전동차의 자리 하나. 열차와 같은 시간표로 스스로 움직이므로 위치를 주고받지 않는다. */
public final class MetroSeat extends Entity {
	private static final EntityDataAccessor<Integer> LINE = SynchedEntityData.defineId(MetroSeat.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DIR = SynchedEntityData.defineId(MetroSeat.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> TRAIN = SynchedEntityData.defineId(MetroSeat.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> SEAT = SynchedEntityData.defineId(MetroSeat.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> WANT = SynchedEntityData.defineId(MetroSeat.class, EntityDataSerializers.BOOLEAN);
	/** 한 칸 안의 자리: 문 사이 긴 의자 둘에 두 명씩, 양쪽. */
	private static final double[] ALONG = {-3.3, -1.7, 1.7, 3.3};
	public static final int SEATS = Metro.CARS * ALONG.length * 2;
	public static EntityType<MetroSeat> TYPE;
	/** 화면에서 쓰는 부드러운 시각(클라이언트가 틱마다 맞춘다). */
	public static double clock;
	private boolean sneaked = true;

	public MetroSeat(EntityType<MetroSeat> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	public static void register() {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Rift.id("metro_seat"));
		TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<MetroSeat>of(MetroSeat::new, MobCategory.MISC).noLootTable().noSummon().sized(0.1F, 0.1F).clientTrackingRange(8).updateInterval(Integer.MAX_VALUE).build(key));
	}

	static MetroSeat create(ServerLevel level, Metro.Line l, int dir, long train, int seat) {
		MetroSeat m = new MetroSeat(TYPE, level);
		m.entityData.set(LINE, l.index);
		m.entityData.set(DIR, dir);
		m.entityData.set(TRAIN, (int) train);
		m.entityData.set(SEAT, seat);
		m.setPos(m.where(m.train()));
		return m;
	}

	public Metro.Line line() {
		return Metro.LINES.get(entityData.get(LINE));
	}

	public int dir() {
		return entityData.get(DIR);
	}

	/** 다음 문이 열리면 내리려는가. */
	public boolean want() {
		return entityData.get(WANT);
	}

	public Metro.Train train() {
		return dir() == 0 ? null : Metro.train(line(), dir(), entityData.get(TRAIN), level().isClientSide() ? clock : level().getGameTime());
	}

	boolean is(Metro.Line l, int dir, long train, int seat) {
		return line() == l && dir() == dir && entityData.get(TRAIN) == train && entityData.get(SEAT) == seat;
	}

	/** 자리가 열차 가운데에서 앞뒤로 떨어진 거리. */
	static double along(int seat) {
		return (seat / 8 - (Metro.CARS - 1) / 2.0) * Metro.CAR + ALONG[seat % 4];
	}

	private Vec3 where(Metro.Train t) {
		Metro.Line l = line();
		int seat = entityData.get(SEAT);
		double a = t.at() + along(seat), s = l.side(dir()) * Metro.TRACK + (seat % 8 < 4 ? 1.35 : -1.35);
		return new Vec3(l.x(a, s), l.floor + 1.52, l.z(a, s));
	}

	/** 자리에 앉으면 바라보는 쪽(열차 안쪽). */
	float inward() {
		boolean plus = entityData.get(SEAT) % 8 < 4;
		return line().ew ? plus ? 180 : 0 : plus ? 90 : -90;
	}

	@Override
	public void tick() {
		super.tick();
		Metro.Train t = train();
		if (level() instanceof ServerLevel) {
			if (!(getFirstPassenger() instanceof ServerPlayer p)) {
				discard();
				return;
			}
			if (t == null) {
				p.stopRiding();
				return;
			}
			boolean sneak = p.isShiftKeyDown();
			if (sneak && !sneaked) {
				entityData.set(WANT, !want());
			}
			sneaked = sneak;
			boolean last = t.stop() == (dir() > 0 ? line().stops.size() - 1 : 0);
			if (t.open() && (want() || last)) {
				p.stopRiding();
				return;
			}
		}
		if (t != null) {
			setPos(where(t));
		}
	}

	/** 내리면 가까운 문 앞 승강장에 선다. */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity e) {
		Metro.Line l = line();
		double a = l.along(getX(), getZ()), at = l.stops.get(l.nearest(a)).at(), door = at;
		for (int d : Metro.DOORS) {
			if (Math.abs(at + d - a) < Math.abs(door - a)) {
				door = at + d;
			}
		}
		double s = l.side(dir()) * 3.6;
		return new Vec3(l.x(door, s), l.floor + 1, l.z(door, s));
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) {
		return Vec3.ZERO;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		b.define(LINE, 0).define(DIR, 0).define(TRAIN, 0).define(SEAT, 0).define(WANT, false);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
	}
}
