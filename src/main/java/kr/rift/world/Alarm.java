package kr.rift.world;

import com.mojang.brigadier.Command;
import net.minecraft.commands.arguments.IntegerArgument;
import java.util.ArrayList;
import java.util.List;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.mob.RiftMob;
import kr.rift.mob.RiftMobs;
import kr.rift.mob.Titan;
import kr.rift.net.Packets;
import kr.rift.quest.Contracts;
import kr.rift.run.Raid;
import kr.rift.street.Car;
import kr.rift.street.Model;
import kr.rift.street.Street;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * 도시 침식 경보. 이따금 도심의 사거리 하나가 하늘과 함께 갈라진다. 온 도시에서 보이고, 누구나 달려가 막을 수 있다.
 * 예고 → 세 무리 → 바위거인 → 닫힘. 아무도 오지 않으면 얼마 뒤 저절로 닫힌다.
 */
public final class Alarm {
	public static final int NONE = 0, WARN = 1, FIGHT = 2, GIANT = 3, CLOSED = 4;
	public static final int LEAD = 600;
	/** 거인이 사거리에서 떨어져 선 거리. */
	public static final int FAR = 44;
	private static final int OPEN = 30, BREAK = 90, ABANDON = 7200, LINGER = 300, MEND = 3600;
	private static final double ENTER = 46, LEAVE = 84;
	private static final String[][] WAVES = {{"hound", "hound", "jelly"}, {"jelly", "hound", "jelly", "hound"}, {"bulwark", "jelly", "hound", "jelly"}};
	/** 나오는 자리(북쪽으로 그린 좌표). 균열 가장자리의 차도와 보도. */
	private static final double[][] SPOTS = {{-7.5, -3.5}, {7, -5}, {-6, 7}, {8, 6.5}, {-13, -2.5}, {13, -2}, {-3.5, -13}, {-2, 13}};

	private static int state, i, j, arm, timer, wave, size, empty, spot, scarred;
	private static int next;
	private static Scar scar;
	private static Titan titan;
	private static final List<RiftMob> alive = new ArrayList<>();
	private static final List<String> queue = new ArrayList<>();
	private static final Car[] parked = new Car[3];

	private Alarm() {
	}

	public static void register() {
		Scar.touch();
		ServerTickEvents.END_SERVER_TICK.register(s -> tick(s.overworld()));
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			forget();
			state = NONE;
			next = wait(s.overworld());
			if (Scar.any(s.overworld())) {
				Scar.mend(s.overworld());
			}
		});
		CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(Commands.literal("rift").requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.then(Commands.literal("alarm").executes(c -> start(c.getSource().getLevel(), c.getSource().getPosition(), LEAD) ? Command.SINGLE_SUCCESS : 0)
				.then(Commands.argument("ticks", IntegerArgument.integer(1, 2400)).executes(c -> start(c.getSource().getLevel(), c.getSource().getPosition(), IntegerArgument.getInteger(c, "ticks")) ? Command.SINGLE_SUCCESS : 0))
				.then(Commands.literal("stop").executes(c -> {
					end(c.getSource().getServer().overworld());
					return Command.SINGLE_SUCCESS;
				})))));
	}

	private static int wait(ServerLevel level) {
		return 36000 + level.getRandom().nextInt(24000);
	}

	// ---------------------------------------------------------------- 자리

	/** 사방이 도심이고 네 길이 다 트인 사거리인가. */
	static boolean fits(int i, int j) {
		if (Integer.bitCount(Zones.arms(i, j)) != 4 || Math.hypot(Roads.x(i) - Nest.CENTER.x, Roads.z(j) - Nest.CENTER.z) < 110) {
			return false;
		}
		for (int k = 0; k < 4; k++) {
			Zones.Lot l = Zones.lot(i - k % 2, j - k / 2);
			if (l.zone() != Zones.Zone.DOWNTOWN || Mall.isLot(i - k % 2, j - k / 2)) {
				return false;
			}
		}
		return Site.all().stream().noneMatch(s -> Math.hypot(s.mouth().x - Roads.x(i), s.mouth().z - Roads.z(j)) < 60);
	}

	static int[] near(double x, double z) {
		int[] best = null;
		double d = Double.MAX_VALUE;
		for (int a = -8; a <= 8; a++) {
			for (int b = -7; b <= 7; b++) {
				double far = Math.hypot(Roads.x(a) - x, Roads.z(b) - z);
				if (far < d && fits(a, b)) {
					d = far;
					best = new int[] {a, b};
				}
			}
		}
		return best;
	}

	/** 거인이 설 쪽. 다음 교차로까지 길이 곧게 이어지고 침식 거리와 겹치지 않아야 한다. */
	private static int side(int i, int j) {
		for (int d : new int[] {0, 2, 1, 3}) {
			if (Roads.open(i, j, d) && Math.hypot(Roads.x(i) + Roads.DX[d] * FAR - Nest.CENTER.x, Roads.z(j) + Roads.DZ[d] * FAR - Nest.CENTER.z) > 70) {
				return d;
			}
		}
		return 0;
	}

	public static Vec3 center() {
		return new Vec3(Roads.x(i), Roads.Y, Roads.z(j));
	}

	private static double away(Entity p) {
		return p.position().subtract(center()).horizontalDistance();
	}

	private static boolean fights(ServerPlayer p) {
		return p.isAlive() && !p.isCreative() && !p.isSpectator() && !Raid.carrying(p);
	}

	// ---------------------------------------------------------------- 진행

	public static boolean start(ServerLevel level, Vec3 by, int lead) {
		if (!(level.getChunkSource().getGenerator() instanceof CityGenerator) || state != NONE) {
			return false;
		}
		int[] at = near(by.x, by.z);
		if (at == null) {
			return false;
		}
		if (Scar.any(level)) {
			mend(level);
		}
		i = at[0];
		j = at[1];
		arm = side(i, j);
		state = WARN;
		timer = lead;
		wave = -1;
		Street.alarm = true;
		tell(level, Places.junction(i, j).name() + "에 " + Math.max(1, lead / 20) + "초 뒤 균열이 열립니다.");
		sync(level);
		return true;
	}

	private static void tell(ServerLevel level, String text) {
		level.players().forEach(p -> Contracts.notice(p, text));
	}

	private static void tick(ServerLevel level) {
		if (!(level.getChunkSource().getGenerator() instanceof CityGenerator)) {
			return;
		}
		if (state == NONE) {
			idle(level);
			return;
		}
		if (level.getGameTime() % 20 == 0) {
			sync(level);
			if (state == FIGHT || state == GIANT) {
				park(level);
			}
		}
		timer--;
		switch (state) {
			case WARN -> {
				if (timer <= 0) {
					crack(level);
				}
			}
			case FIGHT, GIANT -> fight(level);
			default -> {
				if (timer <= 0) {
					end(level);
				}
			}
		}
	}

	private static void idle(ServerLevel level) {
		if (scarred > 0) {
			scarred--;
			// 둘러보는 사람이 없으면 곧바로 메운다
			if (scarred == 0 || scarred % 40 == 0 && level.players().stream().noneMatch(p -> away(p) < 130)) {
				mend(level);
			}
		}
		List<ServerPlayer> ready = level.getPlayers(p -> fights(p) && Armory.of(p).stage >= 2);
		if (!ready.isEmpty() && --next <= 0) {
			next = wait(level);
			start(level, ready.get(level.getRandom().nextInt(ready.size())).position(), LEAD);
		}
	}

	/** 땅과 하늘이 갈라진다. */
	private static void crack(ServerLevel level) {
		Roads.shut = new int[] {i, j};
		scar = new Scar(level, i, j, arm);
		Street.sweep(center(), 24);
		state = FIGHT;
		timer = BREAK;
		empty = 0;
		ServerPlayer near = level.players().stream().filter(p -> away(p) < 90).findFirst().orElse(null);
		if (near != null) {
			Combat.fx(near, Packets.FX_TEAR, center(), center().add(0, 60, 0), 1);
		}
		tell(level, "균열이 열렸습니다. 사거리로 와 주세요.");
		sync(level);
	}

	private static void fight(ServerLevel level) {
		int age = BREAK - timer;
		if (wave < 0 && scar != null && age <= OPEN + 1) {
			scar.open(age >= OPEN ? 99 : 2 + age * 0.9);
			return;
		}
		List<ServerPlayer> in = level.getPlayers(p -> fights(p) && away(p) < (wave < 0 ? ENTER : LEAVE));
		empty = in.isEmpty() ? empty + 1 : 0;
		if (empty > ABANDON) {
			tell(level, "균열이 저절로 잦아들었습니다.");
			close(level, true);
			return;
		}
		alive.removeIf(m -> !m.isAlive());
		if (state == GIANT && titan != null && !titan.isAlive() && titan.deathTime >= titan.deathLength() - 10) {
			tell(level, "균열이 닫혔습니다. 수고하셨어요.");
			in.forEach(p -> kr.rift.codex.Codex.note(p, "siege"));
			close(level, false);
			return;
		}
		if (state == GIANT && titan != null && titan.isRemoved() && titan.deathTime == 0) {
			titan = null;      // 모두 떠난 사이 구역이 내려갔다. 돌아오면 다시 일어선다
			wave = WAVES.length - 1;
			state = FIGHT;
		}
		if (timer > 0 || in.isEmpty()) {
			return;
		}
		if (wave < 0) {
			in.forEach(Combat::armIfEmpty);
			next(0, in.size());
		} else if (!queue.isEmpty()) {
			spawn(level, queue.removeFirst(), in);
			timer = 9;
		} else if (state == GIANT) {
			// 거인이 절반을 잃으면 사냥개가 거든다
			if (titan != null && titan.isAlive() && titan.phase() == 2 && alive.isEmpty()) {
				queue.addAll(java.util.Collections.nCopies(Nest.scaled(2, in.size()), "hound"));
				timer = 260;
			}
		} else if (alive.isEmpty()) {
			if (wave + 1 < WAVES.length) {
				next(wave + 1, in.size());
			} else {
				giant(level, in);
			}
		}
	}

	private static void next(int n, int players) {
		wave = n;
		timer = n == 0 ? 20 : 70;
		size = Nest.scaled(WAVES[n].length, players);
		for (int k = 0; k < size; k++) {
			queue.add(WAVES[n][k % WAVES[n].length]);
		}
	}

	private static int stage(List<ServerPlayer> in) {
		return in.stream().mapToInt(p -> Armory.of(p).stage).min().orElse(1);
	}

	private static void spawn(ServerLevel level, String name, List<ServerPlayer> in) {
		Vec3 at = center();
		for (int k = 0; k < SPOTS.length; k++) {
			double[] s = SPOTS[spot++ % SPOTS.length];
			Vec3 c = at = scar.spot(s[0], Roads.Y, s[1]);
			if (in.stream().allMatch(p -> p.position().distanceTo(c) > 7)) {
				break;
			}
		}
		RiftMob m = RiftMobs.create(name, level);
		Vec3 near = in.getFirst().position();
		float yaw = (float) Math.toDegrees(Math.atan2(near.z - at.z, near.x - at.x)) - 90;
		m.snapTo(at.x, at.y + (name.equals("jelly") ? 5 : 0), at.z, yaw, 0);
		m.setYBodyRot(yaw);
		m.setYHeadRot(yaw);
		m.stage = stage(in);
		m.setPersistenceRequired();
		level.addFreshEntity(m);
		alive.add(m);
		Vec3 c = m.getBoundingBox().getCenter();
		Combat.fx(m, Packets.FX_SHATTER, c, c, 3);
	}

	private static void giant(ServerLevel level, List<ServerPlayer> in) {
		state = GIANT;
		size = 1;
		timer = 20;
		Vec3 at = center().add(Roads.DX[arm] * FAR, 0, Roads.DZ[arm] * FAR);
		scar.clear(at, 9);
		Street.sweep(at, 12);
		titan = (Titan) RiftMobs.create("titan", level);
		float yaw = arm * 90;      // 사거리를 본다
		titan.snapTo(at.x, at.y, at.z, yaw, 0);
		titan.setYBodyRot(yaw);
		titan.setYHeadRot(yaw);
		var hp = titan.getAttribute(Attributes.MAX_HEALTH);
		hp.setBaseValue(hp.getBaseValue() * (1 + 0.6 * (in.size() - 1)));
		titan.setHealth(titan.getMaxHealth());
		titan.stage = stage(in);
		titan.setPersistenceRequired();
		level.addFreshEntity(titan);
		titan.rise();
		tell(level, "바위거인입니다. 핵이 열릴 때 쏘세요.");
		sync(level);
	}

	/** 지원 나온 차들. 구역이 내려가 사라졌으면 다시 세운다. */
	private static void park(ServerLevel level) {
		if (scar == null) {
			return;
		}
		Model[] what = {Model.POLICE, Model.RESCUE, Model.SCOOTER};
		double[][] where = {{-25.5, 1.4, -74}, {1.8, -26.5, 16}, {-6.6, -19, 150}};
		for (int k = 0; k < 3; k++) {
			Vec3 at = scar.spot(where[k][0], k == 2 ? Roads.Y + 0.06 : Roads.Y, where[k][1]);
			if ((parked[k] == null || parked[k].isRemoved()) && level.isPositionEntityTicking(BlockPos.containing(at))) {
				parked[k] = Street.park(level, what[k], at, (float) where[k][2] + arm * 90);
			}
		}
	}

	private static void close(ServerLevel level, boolean quiet) {
		alive.forEach(Entity::discard);
		alive.clear();
		queue.clear();
		if (quiet && titan != null) {
			titan.discard();
		}
		state = CLOSED;
		timer = LINGER;
		sync(level);
	}

	private static void end(ServerLevel level) {
		boolean open = scar != null;
		int[] shut = Roads.shut;
		forget();
		state = NONE;
		if (open) {
			scarred = MEND;
			Roads.shut = shut;
		}
		sync(level);
	}

	private static void forget() {
		alive.forEach(Entity::discard);
		alive.clear();
		queue.clear();
		for (int k = 0; k < 3; k++) {
			if (parked[k] != null) {
				parked[k].discard();
				parked[k] = null;
			}
		}
		if (titan != null && titan.isAlive()) {
			titan.discard();
		}
		titan = null;
		scar = null;
		scarred = 0;
		Roads.shut = null;
		Street.alarm = false;
	}

	/** 상처를 메운다. 그때까지 그 길은 막혀 있다. */
	public static void mend(ServerLevel level) {
		Scar.mend(level);
		scarred = 0;
		Roads.shut = null;
	}

	private static void sync(ServerLevel level) {
		Packets.Alarm a = now();
		for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
			if (ServerPlayNetworking.canSend(p, Packets.Alarm.TYPE)) {
				ServerPlayNetworking.send(p, a);
			}
		}
	}

	private static Packets.Alarm now() {
		if (state == NONE) {
			return Packets.Alarm.NONE;
		}
		int down = state == GIANT ? 0 : size - queue.size() - alive.size();
		return new Packets.Alarm(state, i, j, arm, state == WARN ? Math.max(0, timer) : 0, wave + 1, WAVES.length, Math.max(0, down), size);
	}

	// ---------------------------------------------------------------- 시험용

	public static int state() {
		return state;
	}

	public static Titan titan() {
		return titan;
	}

	public static List<RiftMob> alive() {
		return alive;
	}

	/** 다 나온 무리의 번호. 아직 나오는 중이면 -1. */
	public static int wave() {
		return queue.isEmpty() && timer < 20 ? wave : -1;
	}
}
