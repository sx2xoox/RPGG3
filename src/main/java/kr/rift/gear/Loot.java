package kr.rift.gear;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

/** 무엇이 떨어질지 정한다. */
public final class Loot {
	/** 등급별 무게. 보스는 희귀부터 나온다. */
	private static final int[] MOB = {500, 320, 130, 42, 8}, ELITE = {0, 420, 420, 135, 25}, BOSS = {0, 0, 640, 290, 70};
	/** 전설 없이 보스를 이만큼 잡으면 다음 보스는 반드시 전설을 준다. */
	public static final int PITY = 11;

	/** 몬스터별 장비가 나올 확률과 파편. */
	public static float chance(String mob) {
		return switch (mob) {
			case "hound" -> 0.2F;
			case "sentinel", "jelly" -> 0.3F;
			case "bulwark" -> 0.6F;
			case "crawler", "dynamo" -> 0.4F;
			case "dozer" -> 0.7F;
			case "hound_elite", "sentinel_elite", "bulwark_elite" -> 1;
			default -> 0;
		};
	}

	public static int shards(String mob, int level) {
		return switch (mob) {
			case "hound" -> 1;
			case "sentinel", "jelly" -> 2;
			case "bulwark" -> 5;
			case "crawler", "dynamo" -> 3;
			case "dozer" -> 7;
			case "hound_elite", "sentinel_elite" -> 14;
			case "bulwark_elite" -> 18;
			case "colossus" -> 25;
			case "lasttrain", "manager" -> 32;
			case "wreck", "titan", "teller" -> 40;
			case "archon" -> 70;
			default -> 0;
		} * (4 + level) / 5;
	}

	/** 한 사람 몫. 장비는 사람마다 따로 굴려 서로 다툴 일이 없다. */
	public static List<Gear> drop(Loadout to, String mob, int level, RandomGenerator r) {
		List<Gear> out = new ArrayList<>();
		if (mob.equals("colossus") || mob.equals("lasttrain") || mob.equals("wreck") || mob.equals("titan") || mob.equals("manager") || mob.equals("teller") || mob.equals("archon")) {
			boolean sure = to.dry >= PITY;
			for (int i = 0; i < 4; i++) {
				out.add(roll(to.nextId++, level, sure && i == 0 ? Grade.LEGEND : i == 0 ? grade(BOSS, r) : grade(MOB, r), r));
			}
			to.dry = out.stream().anyMatch(g -> g.grade() == Grade.LEGEND) ? 0 : to.dry + 1;
		} else if (r.nextFloat() < chance(mob)) {
			out.add(roll(to.nextId++, level, grade(mob.endsWith("_elite") ? ELITE : MOB, r), r));
		}
		return out;
	}

	static Grade grade(int[] weights, RandomGenerator r) {
		int n = r.nextInt(Arrays.stream(weights).sum()), i = 0;
		while (n >= weights[i]) {
			n -= weights[i++];
		}
		return Grade.values()[i];
	}

	public static Gear roll(int id, int level, Grade grade, RandomGenerator r) {
		return roll(id, Slot.values()[r.nextInt(Slot.values().length)], level, grade, r);
	}

	public static Gear roll(int id, Slot slot, int level, Grade grade, RandomGenerator r) {
		return roll(id, slot, kind(slot, r), level, grade, r);
	}

	/** 지급품과 같은 종류가 절반, 나머지가 절반. */
	private static Arm kind(Slot slot, RandomGenerator r) {
		Arm[] all = Arm.of(slot);
		return all.length == 0 ? null : all[Math.max(0, r.nextInt(all.length + 1) - 1)];
	}

	public static Gear roll(int id, Slot slot, Arm arm, int level, Grade grade, RandomGenerator r) {
		List<Affix> pool = new ArrayList<>(Arrays.stream(Affix.values()).filter(a -> a.fits(slot, arm)).toList());
		List<Gear.Line> lines = new ArrayList<>();
		for (int i = 0; i < grade.affixes(); i++) {
			Collections.swap(pool, i, i + r.nextInt(pool.size() - i));
			Affix a = pool.get(i);
			lines.add(new Gear.Line(a, a.lo + r.nextInt(a.hi - a.lo + 1)));
		}
		List<Unique> u = Arrays.stream(Unique.values()).filter(x -> x.slot == slot && (x.arm == null || x.arm == arm)).toList();
		return new Gear(id, slot, arm, level, grade, r.nextFloat(), List.copyOf(lines), grade == Grade.LEGEND ? u.get(r.nextInt(u.size())) : null, 0, false);
	}

	private Loot() {
	}
}
