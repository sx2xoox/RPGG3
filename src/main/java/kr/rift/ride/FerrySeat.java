package kr.rift.ride;

import java.util.List;
import kr.rift.Rift;
import kr.rift.world.CityGenerator;
import kr.rift.world.Ferry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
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

/** 유람선 위층 갑판의 자리 하나. 배와 같은 시간표로 스스로 움직인다. 배다리에 올라서면 뱃삯을 내고 앉는다. */
public final class FerrySeat extends Entity {
	private static final EntityDataAccessor<Integer> BOAT = SynchedEntityData.defineId(FerrySeat.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> SEAT = SynchedEntityData.defineId(FerrySeat.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> WANT = SynchedEntityData.defineId(FerrySeat.class, EntityDataSerializers.BOOLEAN);
	/** 긴 의자 열 개에 두 사람씩: 오른쪽, 뒤쪽으로의 거리. */
	private static final double[] ACROSS = {-2.15, -1.1, 1.1, 2.15}, BACK = {0.9, 2.75, 4.6, 6.5, 8.4};
	public static final int SEATS = ACROSS.length * BACK.length;
	private static final double HIGH = 5.4;
	public static EntityType<FerrySeat> TYPE;
	private boolean sneaked = true;
	private int from = -1;

	public FerrySeat(EntityType<FerrySeat> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	public static void register() {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Rift.id("ferry_seat"));
		TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<FerrySeat>of(FerrySeat::new, MobCategory.MISC).noLootTable().noSummon().sized(0.1F, 0.1F).clientTrackingRange(8).updateInterval(Integer.MAX_VALUE).build(key));
		ServerTickEvents.END_SERVER_TICK.register(FerrySeat::board);
	}

	private static void board(MinecraftServer server) {
		ServerLevel level = server.overworld();
		if (!(level.getChunkSource().getGenerator() instanceof CityGenerator)) {
			return;
		}
		for (ServerPlayer p : List.copyOf(level.players())) {
			if (p.isSpectator() || !p.isAlive() || p.isPassenger()) {
				continue;
			}
			int k = Ferry.near(p.getX(), p.getY(), p.getZ());
			if (k < 0 || Math.abs(p.getX() - Ferry.PIERS.get(k).gangway().x) > 1.5 || p.getZ() < Ferry.PIERS.get(k).edge() + 1 || p.getY() < Ferry.PIERS.get(k).gangway().y - 0.3) {
				continue;
			}
			int i = Ferry.docked(k, level.getGameTime());
			if (i < 0) {
				continue;
			}
			if (Garage.of(p).money < Ferry.FARE) {
				if (p.tickCount % 40 == 0) {
					Garage.tip(p, "뱃삯 " + String.format("%,d원", Ferry.FARE) + "이 모자랍니다");
				}
				continue;
			}
			int seat = 0;
			while (seat < SEATS && taken(level, i, seat)) {
				seat++;
			}
			if (seat == SEATS) {
				if (p.tickCount % 40 == 0) {
					Garage.tip(p, "자리가 없습니다. 다음 배를 기다려 주세요");
				}
				continue;
			}
			FerrySeat s = new FerrySeat(TYPE, level);
			s.entityData.set(BOAT, i);
			s.entityData.set(SEAT, seat);
			s.from = k;
			s.follow();
			level.addFreshEntity(s);
			p.snapTo(s.getX(), s.getY(), s.getZ(), s.getYRot(), 0);
			p.connection.teleport(s.getX(), s.getY(), s.getZ(), s.getYRot(), 0);
			if (p.startRiding(s, true, true)) {
				Garage.of(p).money -= Ferry.FARE;
				Garage.sync(p);
				Garage.tip(p, "뱃삯 " + String.format("%,d원", Ferry.FARE) + "을 냈습니다");
			}
		}
	}

	private static boolean taken(ServerLevel level, int boat, int seat) {
		return level.players().stream().anyMatch(o -> o.getVehicle() instanceof FerrySeat f && f.entityData.get(BOAT) == boat && f.entityData.get(SEAT) == seat);
	}

	public int boat() {
		return entityData.get(BOAT);
	}

	/** 다음 선착장에서 내리려는가. */
	public boolean want() {
		return entityData.get(WANT);
	}

	public Ferry.Boat now() {
		return Ferry.boat(boat(), level().isClientSide() ? MetroSeat.clock : level().getGameTime());
	}

	private void follow() {
		Ferry.Boat b = now();
		int s = entityData.get(SEAT);
		Vec3 o = new Vec3(-ACROSS[s % 4], HIGH, -BACK[s / 4]).yRot(-b.yaw() * Mth.DEG_TO_RAD);
		setPos(b.at().add(o));
		setYRot(b.yaw());
	}

	@Override
	public void tick() {
		super.tick();
		yRotO = getYRot();
		if (level() instanceof ServerLevel) {
			if (!(getFirstPassenger() instanceof ServerPlayer p)) {
				discard();
				return;
			}
			boolean sneak = p.isShiftKeyDown();
			if (sneak && !sneaked) {
				entityData.set(WANT, !want());
			}
			sneaked = sneak;
			Ferry.Boat b = now();
			int pier = Ferry.STOPS.get(b.stop());
			if (b.since() < 0) {
				from = -1;
			}
			if (b.open() && want() && pier != from) {
				p.stopRiding();
				return;
			}
		}
		follow();
	}

	@Override
	protected void positionRider(Entity e, Entity.MoveFunction move) {
		super.positionRider(e, move);
		if (e.isLocalInstanceAuthoritative()) {
			float d = Mth.wrapDegrees(getYRot() - yRotO);
			e.setYRot(e.getYRot() + d);
			e.setYHeadRot(e.getYHeadRot() + d);
		}
		e.setYBodyRot(getYRot());
	}

	/** 내리면 부두에 선다. */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity e) {
		Ferry.Boat b = now();
		if (b.since() >= 0) {
			return Ferry.PIERS.get(Ferry.STOPS.get(b.stop())).quay();
		}
		// 접속이 끊기는 등 물 위에서 내리게 되면 가까운 부두로 옮긴다
		return Ferry.PIERS.stream().min(java.util.Comparator.comparingDouble(p -> Math.abs(p.x() - getX()))).orElseThrow().quay();
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) {
		return Vec3.ZERO;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		b.define(BOAT, 0).define(SEAT, 0).define(WANT, false);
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
