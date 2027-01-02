package kr.rift.world;

import java.util.ArrayList;
import java.util.List;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.gear.Loadout;
import kr.rift.mob.RiftMob;
import kr.rift.mob.RiftMobs;
import kr.rift.net.Packets;
import kr.rift.quest.Contracts;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** 침식 거리의 균열. 사람이 들어오면 침식체가 무리 지어 나오고, 마지막에 거인이 나온다. */
public final class Nest {
	public static final Vec3 CENTER = new Vec3(96.5, 65, 64.5);
	/** 목표 종류. 0~2 는 훈련과 소환 명령이 쓴다. */
	public static final int KILL = 1, BOSS = 2, CLEARED = 3, GO = 4;
	private static final double ENTER = 34, LEAVE = 58;
	private static final int BREAK = 70, REST = 3600, SHOW_CLEARED = 300, ABANDON = 400;
	private static final String[][] WAVES = {{"hound", "hound", "hound"}, {"hound", "hound", "sentinel"}, {"bulwark", "sentinel", "hound"}, {"colossus"}};
	/** 나오는 자리. 균열을 피해 길 위에 둔다. */
	private static final Vec3[] SPOTS = {new Vec3(108.5, 65, 62.5), new Vec3(101.5, 65, 60.5), new Vec3(116.5, 65, 66.5), new Vec3(81.5, 65, 70.5), new Vec3(76.5, 65, 59.5), new Vec3(124.5, 65, 62.5), new Vec3(92.5, 65, 70.5)};

	private static final List<RiftMob> alive = new ArrayList<>();
	private static final List<String> queue = new ArrayList<>();
	private static int wave = -1, stage = 1, size, timer, rest, empty, spot;

	private Nest() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(s -> tick(s.overworld()));
		ServerLifecycleEvents.SERVER_STARTED.register(s -> reset(0));
		ServerLifecycleEvents.SERVER_STARTED.register(s -> s.overworld().getWorldBorder().setSize(Zones.LIMIT * 2));
	}

	/** 사람 수에 따라 무리를 키운다. 한 명 늘 때마다 절반씩. */
	public static int scaled(int base, int players) {
		return base + base * (Math.max(1, players) - 1) / 2;
	}

	private static boolean here(ServerLevel level) {
		return level.getChunkSource().getGenerator() instanceof CityGenerator;
	}

	private static boolean fights(ServerPlayer p) {
		return p.isAlive() && !p.isCreative() && !p.isSpectator();
	}

	private static double away(ServerPlayer p) {
		return p.position().subtract(CENTER).horizontalDistance();
	}

	private static void tick(ServerLevel level) {
		if (!here(level)) {
			return;
		}
		rest = Math.max(0, rest - 1);
		List<ServerPlayer> in = level.getPlayers(p -> fights(p) && away(p) < (wave < 0 ? ENTER : LEAVE));
		if (wave < 0) {
			if (rest == 0 && !in.isEmpty()) {
				in.forEach(Combat::armIfEmpty);
				// 함께 온 사람 중 가장 낮은 단계에 맞춘다. 처음 온 친구도 같이 싸울 수 있다
				stage = in.stream().mapToInt(p -> Armory.of(p).stage).min().orElse(1);
				start(0, in.size());
			}
			return;
		}
		empty = in.isEmpty() ? empty + 1 : 0;
		if (empty > ABANDON) {
			reset(0);
			return;
		}
		alive.removeIf(m -> !m.isAlive());
		timer--;
		if (timer > 0 || in.isEmpty()) {
			return;
		}
		if (!queue.isEmpty()) {
			spawn(level, queue.removeFirst(), in);
			timer = 8;
		} else if (alive.isEmpty()) {
			if (wave + 1 == WAVES.length) {
				for (ServerPlayer p : in) {
					Loadout l = Armory.of(p);
					if (l.stage == stage) {
						l.stage++;
						Armory.refresh(p);
					}
				}
				Contracts.cleared(in);
				reset(REST);
			} else {
				start(wave + 1, in.size());
			}
		}
	}

	private static void start(int n, int players) {
		wave = n;
		timer = BREAK;
		empty = 0;
		queue.clear();
		String[] w = WAVES[n];
		size = n == WAVES.length - 1 ? 1 : scaled(w.length, players) + Math.min(2, stage / 5);
		for (int i = 0; i < size; i++) {
			queue.add(w[i % w.length]);
		}
	}

	private static void reset(int wait) {
		alive.forEach(Entity::discard);
		alive.clear();
		queue.clear();
		wave = -1;
		empty = 0;
		rest = wait;
	}

	private static void spawn(ServerLevel level, String name, List<ServerPlayer> in) {
		boolean boss = name.equals("colossus");
		// 코앞에서 튀어나오지 않게 떨어진 자리를 고른다
		Vec3 at = SPOTS[0];
		for (int i = 0; i < SPOTS.length; i++) {
			Vec3 c = SPOTS[(boss ? 0 : spot++) % SPOTS.length];
			at = c;
			if (boss || in.stream().allMatch(p -> p.position().distanceTo(c) > 8)) {
				break;
			}
		}
		RiftMob m = RiftMobs.create(name, level);
		ServerPlayer near = in.getFirst();
		float yaw = (float) Math.toDegrees(Math.atan2(near.getZ() - at.z, near.getX() - at.x)) - 90;
		m.snapTo(at.x, at.y + (name.equals("sentinel") ? 2.5 : 0), at.z, yaw, 0);
		m.setYBodyRot(yaw);
		if (boss) {
			var hp = m.getAttribute(Attributes.MAX_HEALTH);
			hp.setBaseValue(hp.getBaseValue() * (1 + 0.6 * (in.size() - 1)));
			m.setHealth(m.getMaxHealth());
		}
		m.stage = stage;
		m.setPersistenceRequired();
		level.addFreshEntity(m);
		alive.add(m);
		Vec3 c = m.getBoundingBox().getCenter();
		Combat.fx(m, Packets.FX_SHATTER, c, c, boss ? 9 : 3);
		Combat.fx(m, Packets.FX_SLAM, at, at, boss ? 8 : 2);
	}

	/** 이 사람에게 보일 목표 {지금, 전체, 종류}. 없으면 null. */
	public static int[] goal(ServerPlayer p) {
		if (!here(p.level()) || !fights(p) || kr.rift.run.Raid.carrying(p)) {
			return null;
		}
		double d = away(p);
		if (wave >= 0 && d < LEAVE) {
			int left = queue.size() + alive.size();
			return new int[] {size - left, size, wave == WAVES.length - 1 ? BOSS : KILL};
		}
		if (rest > REST - SHOW_CLEARED && d < LEAVE) {
			return new int[] {1, 1, CLEARED};
		}
		return rest > 0 ? null : new int[] {(int) d, (int) d + 1, GO};
	}

	/** 지금 싸우는 단계. 쉬는 중이면 이 사람이 다음에 할 단계. */
	public static int stage(ServerPlayer p) {
		return wave >= 0 && away(p) < LEAVE ? stage : Armory.of(p).stage;
	}

	public static int wave() {
		return wave;
	}

	/** 시험과 관리용: 지금 무리의 침식체. */
	public static List<RiftMob> alive() {
		return alive;
	}
}
