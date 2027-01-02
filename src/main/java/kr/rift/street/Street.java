package kr.rift.street;

import static kr.rift.world.Roads.DX;
import static kr.rift.world.Roads.DZ;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kr.rift.Rift;
import kr.rift.block.PropBlock;
import kr.rift.block.RiftBlocks;
import kr.rift.mob.RiftMob;
import kr.rift.ride.Vehicle;
import kr.rift.world.CityGenerator;
import kr.rift.world.Roads;
import kr.rift.world.Zones;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 거리의 움직임 전부: 사람 둘레에만 차와 시민을 내보내고, 신호를 바꾸고, 멀어지면 거둔다. */
public final class Street {
	public static final EntityType<Car> CAR = type("car", EntityType.Builder.<Car>of(Car::new, MobCategory.MISC).sized(2, 1.5F), 1);
	public static final EntityType<Person> PERSON = type("person", EntityType.Builder.<Person>of(Person::new, MobCategory.MISC).sized(0.6F, 1.8F).eyeHeight(1.62F), 2);
	/** 거리를 비워 둘 때 끈다. */
	public static boolean on = true;
	/** 도시 침식 경보가 울리는 중이면 아무도 나오지 않고, 나와 있던 사람은 뛴다. */
	public static boolean alarm;

	private static final int NEAR = 44, FAR = 104, GONE = 122, MOST = 120;
	private static final List<Car> cars = new ArrayList<>();
	private static final List<Person> folk = new ArrayList<>();
	private static final Map<Cast, Person> cast = new EnumMap<>(Cast.class);
	private static final Map<Cast, Vec3> spots = new EnumMap<>(Cast.class);
	private static final Map<Long, Boolean> lanes = new HashMap<>();
	private static final Map<Long, Double> walks = new HashMap<>();
	private static ServerLevel level;
	/** 방금 앞을 막고 있던 것. */
	Entity blocker;
	private static final Street ME = new Street();

	private Street() {
	}

	private static <T extends Entity> EntityType<T> type(String name, EntityType.Builder<T> b, int every) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Rift.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, b.noLootTable().noSummon().noSave().clientTrackingRange(8).updateInterval(every).build(key));
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(s -> tick(s.overworld()));
		ServerLifecycleEvents.SERVER_STARTED.register(s -> forget());
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> forget());
		CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(Commands.literal("rift").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.then(Commands.literal("street").then(Commands.literal("on").executes(c -> turn(true))).then(Commands.literal("off").executes(c -> turn(false))))));
	}

	private static int turn(boolean to) {
		on = to;
		return 1;
	}

	private static void forget() {
		cars.clear();
		folk.clear();
		cast.clear();
		spots.clear();
		lanes.clear();
		walks.clear();
		alarm = false;
	}

	public static boolean night(Level l) {
		long t = Math.floorMod(l.getOverworldClockTime(), 24000L);
		return t > 13500 && t < 23000;
	}

	private static void tick(ServerLevel l) {
		if (!(l.getChunkSource().getGenerator() instanceof CityGenerator)) {
			return;
		}
		level = l;
		cars.removeIf(Entity::isRemoved);
		folk.removeIf(Entity::isRemoved);
		cast.values().removeIf(Entity::isRemoved);
		List<ServerPlayer> all = l.getPlayers(p -> p.getY() > Roads.Y - 8);
		long now = l.getGameTime();
		if (now % 10 == 0) {
			signals(all, now);
		}
		if (!on) {
			cars.forEach(Entity::discard);
			folk.forEach(Entity::discard);
			cast.values().forEach(Entity::discard);
			return;
		}
		if (now % 20 == 5) {
			cars.forEach(c -> keep(c, all));
			folk.forEach(c -> keep(c, all));
			stand(all);
		}
		cars.forEach(c -> c.drive(ME));
		for (Person p : folk) {
			if (now % 8 == p.getId() % 8) {
				Entity mob = l.getEntitiesOfClass(RiftMob.class, p.getBoundingBox().inflate(15, 6, 15), RiftMob::isAlive).stream().findFirst().orElse(null);
				if (mob != null || alarm) {
					p.fright(mob != null ? mob.position() : p.position());
				}
			}
			p.live(ME);
		}
		cast.values().forEach(p -> p.live(ME));
		if (now % 4 == 0 && !alarm) {
			for (ServerPlayer p : all) {
				if (!p.isSpectator()) {
					fill(p);
				}
			}
		}
	}

	private static void keep(Entity e, List<ServerPlayer> all) {
		if (!level.isPositionEntityTicking(e.blockPosition()) || all.stream().noneMatch(p -> p.position().subtract(e.position()).horizontalDistance() < GONE)) {
			e.discard();
		}
	}

	// ---------------------------------------------------------------- 내보내기

	/** 동네와 시간마다 한 사람 둘레에 있을 차와 시민의 수. */
	private static int[] crowd(ServerPlayer p) {
		int[] n = switch (Zones.at(p.getX(), p.getZ())) {
			case DOWNTOWN -> new int[] {16, 30};
			case OLDTOWN -> new int[] {9, 26};
			case APT -> new int[] {9, 16};
			case INDUSTRY -> new int[] {8, 3};
			case RIVER -> new int[] {5, 3};
			default -> new int[] {2, 0};
		};
		return night(p.level()) ? new int[] {(n[0] + 1) / 2, n[1] / 3} : n;
	}

	private static void fill(ServerPlayer p) {
		int[] want = crowd(p);
		if (cars.size() < MOST && cars.stream().filter(c -> c.distanceToSqr(p) < FAR * FAR).count() < want[0]) {
			car(p, p.getRandom());
		}
		if (folk.size() < MOST && folk.stream().filter(c -> c.distanceToSqr(p) < FAR * FAR).count() < want[1]) {
			walker(p, p.getRandom());
		}
	}

	/** 이 자리에서 나타나도 눈에 띄지 않는가. */
	private static boolean unseen(Vec3 at) {
		return level.isPositionEntityTicking(BlockPos.containing(at)) && level.players().stream().allMatch(p -> {
			Vec3 to = at.subtract(p.position());
			double d = to.horizontalDistance();
			return d > FAR || d > NEAR && (d > 84 || to.normalize().dot(p.getViewVector(1)) < 0.35);
		});
	}

	private static int[] edge(ServerPlayer p, RandomSource r) {
		int i = Roads.near(p.getX(), true) + r.nextInt(5) - 2, j = Roads.near(p.getZ(), false) + r.nextInt(5) - 2, d = r.nextInt(4);
		return Roads.open(i, j, d) ? new int[] {i, j, d} : null;
	}

	private static void car(ServerPlayer p, RandomSource r) {
		int[] e = edge(p, r);
		if (e == null) {
			return;
		}
		double at = 16 + r.nextDouble() * (Roads.length(e[2]) - 40);
		Vec3 spot = Car.lane(e[0], e[1], e[2], at);
		if (!unseen(spot) || !lane(e[0], e[1], e[2]) || cars.stream().anyMatch(c -> c.distanceToSqr(spot) < 15 * 15)) {
			return;
		}
		Car c = new Car(CAR, level);
		c.model(pick(Roads.zone(e[0], e[1], e[2]), r));
		c.place(e[0], e[1], e[2], at);
		c.speed = c.model().cruise * 0.7;
		if (!level.getEntities(c, c.getBoundingBox().inflate(1.5), x -> x instanceof Vehicle || x instanceof ServerPlayer || x instanceof RiftMob).isEmpty()) {
			return;
		}
		level.addFreshEntity(c);
		cars.add(c);
	}

	private static Model pick(Zones.Zone z, RandomSource r) {
		int k = r.nextInt(100);
		int bus = z == Zones.Zone.INDUSTRY ? 5 : 15, taxi = bus + (z == Zones.Zone.DOWNTOWN ? 24 : z == Zones.Zone.INDUSTRY ? 4 : 14), truck = taxi + (z == Zones.Zone.INDUSTRY ? 50 : z == Zones.Zone.OLDTOWN ? 26 : 11);
		return k < bus ? r.nextInt(3) < 2 ? Model.BUS : Model.BUS_GREEN : k < taxi ? Model.TAXI : k < truck ? r.nextInt(4) > 0 ? Model.TRUCK : Model.TRUCK_BLUE
			: new Model[] {Model.DARK, Model.DARK, Model.WHITE, Model.WHITE, Model.WHITE, Model.NAVY, Model.SILVER, Model.SILVER}[r.nextInt(8)];
	}

	private static void walker(ServerPlayer p, RandomSource r) {
		int[] e = edge(p, r);
		if (e == null) {
			return;
		}
		int side = (e[2] + (r.nextBoolean() ? 1 : 3)) % 4;
		double lane = ME.sidewalk(e[0], e[1], e[2], side), at = 14 + r.nextDouble() * (Roads.length(e[2]) - 28);
		if (lane <= 0) {
			return;
		}
		Person w = new Person(PERSON, level);
		w.look(who(Roads.zone(e[0], e[1], e[2]), r), r.nextInt(3));
		if (w.kind() == 8 && w.outfit() == 0) {
			w.look(8, 1 + r.nextInt(2));      // 박순자 회장과 같은 차림은 한 사람뿐이다
		}
		w.place(e[0], e[1], e[2], side, at, lane);
		if (unseen(w.position()) && folk.stream().noneMatch(f -> f.distanceToSqr(w) < 9)) {
			level.addFreshEntity(w);
			folk.add(w);
		}
	}

	private static int who(Zones.Zone z, RandomSource r) {
		// 직장인 남, 여, 학생, 상인, 배달, 주민의 비중
		int[] w = switch (z) {
			case DOWNTOWN -> new int[] {30, 30, 12, 2, 14, 12};
			case OLDTOWN -> new int[] {8, 12, 14, 24, 14, 28};
			case INDUSTRY -> new int[] {40, 10, 0, 0, 40, 10};
			default -> new int[] {12, 16, 26, 4, 16, 26};
		};
		int k = r.nextInt(100);
		for (int i = 0; i < w.length; i++) {
			if ((k -= w[i]) < 0) {
				return Person.CITIZEN + i;
			}
		}
		return Person.CITIZEN;
	}

	/** 메신저 속 사람들을 제자리에 세운다. */
	private static void stand(List<ServerPlayer> all) {
		for (Cast c : Cast.values()) {
			boolean near = !alarm && all.stream().anyMatch(p -> Math.hypot(p.getX() - c.x, p.getZ() - c.z) < 90);
			Person is = cast.get(c);
			if (!near) {
				if (is != null) {
					is.discard();
				}
				continue;
			}
			if (is != null || !level.isPositionEntityTicking(BlockPos.containing(c.x, Roads.Y, c.z))) {
				continue;
			}
			Vec3 at = spots.computeIfAbsent(c, k -> spot(c.x, c.z));
			Person p = new Person(PERSON, level);
			p.look(c.kind, 0);
			p.cast = c;
			p.face = c.face();
			p.snapTo(at.x, at.y, at.z, p.face, 0);
			level.addFreshEntity(p);
			cast.put(c, p);
		}
	}

	/** (x, z) 에서 가장 가까운, 사람이 설 수 있는 자리. */
	private static Vec3 spot(double x, double z) {
		for (int k = 0; k < 160; k++) {
			double a = k * 2.4, r = Math.sqrt(k) * 0.5, px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r;
			for (double y = Roads.Y; y > Roads.Y - 5; y -= 0.5) {
				AABB box = new AABB(px - 0.4, y + 0.05, pz - 0.4, px + 0.4, y + 1.9, pz + 0.4);
				if (level.noCollision(box) && !level.noCollision(box.move(0, -0.2, 0).setMaxY(y))) {
					return new Vec3(px, y, pz);
				}
			}
		}
		return new Vec3(x, Roads.Y, z);
	}

	public static Person find(Cast c) {
		return cast.get(c);
	}

	public static List<Car> cars() {
		return cars;
	}

	public static List<Person> folk() {
		return folk;
	}

	/** 신호와 상관없이 서 있는 차. 거두는 일은 부른 쪽이 한다. */
	public static Car park(ServerLevel l, Model m, Vec3 at, float yaw) {
		Car c = new Car(CAR, l);
		c.model(m);
		c.snapTo(at.x, at.y, at.z, yaw, 0);
		l.addFreshEntity(c);
		return c;
	}

	/** 이 둘레의 차를 없앤다. */
	public static void sweep(Vec3 c, double r) {
		cars.stream().filter(x -> x.position().subtract(c).horizontalDistance() < r).forEach(Entity::discard);
	}

	/** 시험용: 정한 자리에 차 한 대를 내보낸다. */
	public static Car put(ServerLevel l, Model m, int i, int j, int d, double at) {
		level = l;
		Car c = new Car(CAR, l);
		c.model(m);
		c.place(i, j, d, at);
		l.addFreshEntity(c);
		cars.add(c);
		return c;
	}

	// ---------------------------------------------------------------- 길 살피기

	private static long key(int i, int j, int d) {
		return ((long) i << 32 ^ (j & 0xFFFFFFFFL) << 4) ^ d;
	}

	private static boolean loaded(Vec3 a, Vec3 b) {
		return level.hasChunksAt(BlockPos.containing(Math.min(a.x, b.x), 64, Math.min(a.z, b.z)), BlockPos.containing(Math.max(a.x, b.x), 64, Math.max(a.z, b.z)));
	}

	private static boolean free(double x, double z, double wide, double high) {
		AABB b = new AABB(x - wide, Roads.Y + 0.12, z - wide, x + wide, Roads.Y + high, z + wide);
		return level.noCollision(b) && !level.noCollision(new AABB(x - 0.1, Roads.Y - 0.3, z - 0.1, x + 0.1, Roads.Y - 0.1, z + 0.1));
	}

	/** 차가 지나갈 수 있는 구간인가. 아직 불러오지 않은 곳은 우선 지나갈 수 있다고 본다. */
	static boolean lane(int i, int j, int d) {
		if (!Roads.open(i, j, d)) {
			return false;
		}
		Boolean known = lanes.get(key(i, j, d));
		if (known != null) {
			return known;
		}
		int len = Roads.length(d);
		if (!loaded(Car.lane(i, j, d, 0), Car.lane(i, j, d, len))) {
			return true;
		}
		boolean ok = true;
		for (double a = 5; a < len - 4 && ok; a += 1.5) {
			Vec3 p = Car.lane(i, j, d, a);
			ok = free(p.x, p.z, 0.85, 1.6);
		}
		lanes.put(key(i, j, d), ok);
		return ok;
	}

	/** 이 보도에서 걸을 줄(길 가운데에서의 거리). 막혀 있으면 0. */
	double sidewalk(int i, int j, int d, int side) {
		if (!Roads.open(i, j, d)) {
			return 0;
		}
		if (d == 0 || d == 3) {      // 같은 보도는 어느 쪽에서 봐도 같은 값
			return sidewalk(i + DX[d], j + DZ[d], (d + 2) % 4, side);
		}
		long key = key(i, j, d * 4 + side) ^ 1L << 62;
		Double known = walks.get(key);
		if (known != null) {
			return known;
		}
		int len = Roads.length(d);
		double x = Roads.x(i), z = Roads.z(j);
		if (!loaded(new Vec3(x + DX[side] * 8, 64, z + DZ[side] * 8), new Vec3(x + DX[d] * len + DX[side] * 8, 64, z + DZ[d] * len + DZ[side] * 8))) {
			return Roads.WALK;
		}
		double best = 0;
		for (double lane : new double[] {7.8, 8.2, 7.4, 7}) {
			boolean ok = true;
			for (double a = Roads.WALK; a < len - Roads.WALK && ok; a += 0.5) {
				ok = free(x + DX[d] * a + DX[side] * lane, z + DZ[d] * a + DZ[side] * lane, 0.27, 1.8);
			}
			if (ok) {
				best = lane;
				break;
			}
		}
		walks.put(key, best);
		return best;
	}

	/** 교차로 (ni, nj) 에서 이 차가 돌 방향. */
	int choose(Car c, int ni, int nj) {
		RandomSource r = level.getRandom();
		int[] way = {0, 1, 3}, weight = c.model().bus() ? new int[] {10, 2, 1} : new int[] {6, 3, 2};
		int sum = 0;
		for (int k = 0; k < 3; k++) {
			if (!lane(ni, nj, (c.d + way[k]) % 4)) {
				weight[k] = 0;
			}
			sum += weight[k];
		}
		if (sum == 0) {
			return (c.d + 2) % 4;
		}
		int pick = r.nextInt(sum);
		for (int k = 0; k < 3; k++) {
			if ((pick -= weight[k]) < 0) {
				return (c.d + way[k]) % 4;
			}
		}
		return c.d;
	}

	/** 앞이 비어 있는 거리. */
	double gap(Car c) {
		blocker = null;
		Vec3 f = c.ahead();
		double look = 15, best = 99;
		Model m = c.model();
		AABB box = c.getBoundingBox().expandTowards(f.scale(look)).inflate(0.4, 0.5, 0.4);
		for (Entity e : level.getEntities(c, box, e -> e instanceof Car || e instanceof Person || e instanceof Vehicle || e instanceof RiftMob || e instanceof ServerPlayer p && !p.isSpectator() && !p.isPassenger())) {
			AABB b = e.getBoundingBox();
			double hx = b.getXsize() / 2, hz = b.getZsize() / 2, ax = Math.abs(f.x), az = Math.abs(f.z);
			Vec3 to = b.getCenter().subtract(c.position());
			double ahead = to.x * f.x + to.z * f.z, off = Math.abs(to.x * f.z - to.z * f.x), side = hx * az + hz * ax;
			boolean car = e instanceof Car;
			if (car && (c.impatient() || ((Car) e).ahead().dot(f) < -0.7)) {
				continue;
			}
			if (ahead < 0.3 || off > m.wide + side + (car ? 0.05 : 0.25)) {
				continue;
			}
			double free = ahead - m.half - (hx * ax + hz * az) - Car.gap();
			// 이미 옆구리에 닿은 것은 지나온 것이다
			if (free < -m.half) {
				continue;
			}
			if (free < best) {
				best = free;
				blocker = e;
			}
		}
		return best;
	}

	/** 왼쪽으로 돌려는 차가 맞은편에서 오는 차를 기다려야 하는가. */
	boolean oncoming(Car c, int ni, int nj) {
		int o = (c.d + 2) % 4;
		for (Car e : cars) {
			if (e == c || e.d != o || e.next >= 0 && Math.floorMod(e.next - e.d, 4) == 3) {
				continue;
			}
			if (e.i + DX[o] == ni && e.j + DZ[o] == nj && (e.bend >= 0 || Roads.length(o) - e.at < 30 && e.speed > 0.02)) {
				return true;
			}
		}
		return false;
	}

	/** 걸어가는 사람 바로 앞에 선 사람이 있는가. */
	boolean someone(Person p, double dx, double dz) {
		return level.players().stream().anyMatch(q -> {
			double x = q.getX() - p.getX(), z = q.getZ() - p.getZ(), a = x * dx + z * dz;
			return !q.isSpectator() && Math.abs(q.getY() - p.getY()) < 2 && a > 0 && a < 1.3 && Math.abs(x * dz - z * dx) < 0.6;
		});
	}

	// ---------------------------------------------------------------- 신호등

	private static void signals(List<ServerPlayer> all, long now) {
		Set<Long> done = new HashSet<>();
		for (ServerPlayer p : all) {
			int i = Roads.near(p.getX(), true), j = Roads.near(p.getZ(), false);
			for (int k = 0; k < 9; k++) {
				int a = i + k % 3 - 1, b = j + k / 3 - 1;
				if (done.add(key(a, b, 0))) {
					for (Roads.Head h : Roads.heads(a, b)) {
						light(h, a, b, now);
					}
				}
			}
		}
	}

	private static void light(Roads.Head h, int i, int j, long now) {
		var out = h.face().getClockWise();
		BlockPos at = h.walk() ? new BlockPos(h.x(), h.y(), h.z()) : new BlockPos(h.x() + out.getStepX() * 3, h.y(), h.z() + out.getStepZ() * 3);
		if (!level.isLoaded(at)) {
			return;
		}
		String[] names = h.walk() ? new String[] {"signal_walk", "signal_walk", "signal_walk_go"} : new String[] {"signal_arm_red", "signal_arm_amber", "signal_arm_green"};
		BlockState is = level.getBlockState(at);
		// 그 자리에 신호등이 있을 때만 바꾼다
		if (!is.is(RiftBlocks.get(names[0])) && !is.is(RiftBlocks.get(names[1])) && !is.is(RiftBlocks.get(names[2]))) {
			return;
		}
		BlockState want = RiftBlocks.get(names[h.walk() ? Roads.walk(i, j, h.d(), now) || Roads.light(i, j, h.d(), now) == 2 && now % 20 < 10 ? 2 : 0 : Roads.light(i, j, h.d(), now)]).withPropertiesOf(is);
		if (want != is) {
			level.setBlock(at, want, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}
}
