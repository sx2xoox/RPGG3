package kr.rift.grow;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.JsonOps;
import java.util.Map;
import kr.rift.combat.Fighter;
import kr.rift.combat.Skill;
import kr.rift.gear.Gear;
import kr.rift.gear.Slot;
import kr.rift.gear.Stats;
import kr.rift.shop.Market;
import org.junit.jupiter.api.Test;

class GrowthTest {
	private static Growth at(int level) {
		Growth g = new Growth();
		for (int l = 1; l < level; l++) g.xp += Growth.need(l);
		return g;
	}

	/** 갈래 하나를 앞에서부터 되는 대로 모두 익힌다. */
	private static Growth full(Perk.Tree... trees) {
		Growth g = at(Growth.TOP);
		for (Perk.Tree t : trees) {
			for (Perk p : t.perks()) while (g.learn(p)) { }
		}
		return g;
	}

	@Test
	void levelsAndPointsFollowExperience() {
		Growth g = new Growth();
		assertEquals(1, g.level());
		assertEquals(0, g.points());
		assertEquals(0, g.gain(Growth.need(1) - 1));
		assertEquals(1, g.gain(1));
		assertEquals(1, g.points());
		assertEquals(0, g.into());
		assertEquals(0, g.gain(-500));
		assertEquals(Growth.TOP, at(Growth.TOP).level());
		g.gain(1L << 40);
		assertEquals(Growth.TOP, g.level());
		assertEquals(Growth.TOP - 1, g.points());
	}

	@Test
	void treeOpensOnlyAlongItsBranches() {
		Growth g = at(20);
		assertFalse(g.learn(Perk.FENCING), "뿌리 먼저");
		assertTrue(g.learn(Perk.SHOOTING));
		assertTrue(g.learn(Perk.FENCING));
		assertFalse(g.learn(Perk.GUARD));
		assertTrue(g.learn(Perk.SWIFT));
		assertFalse(g.learn(Perk.EXECUTE), "마지막 줄은 하나를 끝까지");
		assertTrue(g.learn(Perk.SWIFT));
		assertFalse(g.learn(Perk.SWIFT), "끝까지 익혔다");
		assertTrue(g.learn(Perk.EXECUTE));
		assertEquals(5, g.spent(Perk.Tree.FIGHT));
		assertEquals(14, g.points());
		g.forget(Perk.Tree.FIGHT);
		assertEquals(19, g.points());
	}

	@Test
	void everyPerkIsReachableAndChoicesRemain() {
		int all = 0;
		for (Perk.Tree t : Perk.Tree.values()) {
			Growth g = full(t);
			for (Perk p : t.perks()) {
				assertEquals(p.max, g.rank(p), p.ko);
				all += p.max;
			}
		}
		// 끝까지 키워도 절반 남짓만 익힐 수 있어야 사람마다 다르게 고른다
		double part = (Growth.TOP - 1) / (double) all;
		assertTrue(part > 0.45 && part < 0.65, "익힐 수 있는 몫 " + part);
	}

	@Test
	void savedGrowthComesBack() {
		Growth g = full(Perk.Tree.MOVE);
		var json = Growth.CODEC.encodeStart(JsonOps.INSTANCE, g).getOrThrow();
		Growth b = Growth.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
		assertEquals(g.xp, b.xp);
		for (Perk p : Perk.values()) assertEquals(g.rank(p), b.rank(p));
	}

	@Test
	void perksReachTheFighter() {
		Fighter f = new Fighter();
		f.stats = new Stats(Map.of(), full(Perk.Tree.FIGHT));
		f.use(Skill.WARD);
		for (int i = 0; i < Fighter.GUARD_TIME + 4; i++) f.tick();
		assertTrue(f.guard > 0, "받아치는 시간이 길어졌다");
		f.overload = 90;
		f.releaseOverload();
		assertEquals(30, f.overload, 1e-3);
		f.overload = 10;
		f.releaseOverload();
		assertEquals(10, f.overload, 1e-3, "없던 과부하가 생기지는 않는다");
		f.stats = new Stats(Map.of(), full(Perk.Tree.MOVE));
		f.mana = 100;
		assertTrue(f.use(Skill.DASH));
		assertFalse(f.ready(Skill.DASH));
		assertEquals(0, f.incoming(50));
		assertTrue(f.ready(Skill.DASH), "흘리면 질주가 돌아온다");
		f = new Fighter();
		f.stats = new Stats(Map.of(), full(Perk.Tree.AID));
		f.reserve = 0;
		f.addAmmo(999);
		assertEquals(Fighter.RESERVE + 72, f.reserve);
		f.together = true;
		for (int i = 0; i < 20; i++) f.tick();
		assertEquals(90, f.incoming(100), 1e-3);
	}

	/** 균형: 같은 장비로 전투 갈래를 다 익힌 사람과 아무것도 안 익힌 사람의 초당 피해 차이. 체감은 되되 장비보다 앞서지 않는다. */
	@Test
	void fightTreeHelpsButGearStillMatters() {
		Stats none = new Stats(Map.of(), new Growth()), all = new Stats(Map.of(), full(Perk.Tree.FIGHT));
		double rifle = dps(all, Slot.RIFLE, kr.rift.gear.Gun.RIFLE.interval) / dps(none, Slot.RIFLE, kr.rift.gear.Gun.RIFLE.interval);
		double blade = dps(all, Slot.BLADE, all.swing()) / dps(none, Slot.BLADE, none.swing());
		System.out.printf("[균형] 전투 갈래: 소총 %.2f배, 블레이드 %.2f배%n", rifle, blade);
		assertTrue(rifle > 1.15 && rifle < 1.6 && blade > 1.3 && blade < 1.9, rifle + " " + blade);
		// 열 단계 높은 장비가 주는 차이보다는 작다
		assertTrue(blade < Gear.growth(11), "장비 " + Gear.growth(11));
	}

	private static double dps(Stats s, Slot w, int every) {
		double hit = s.main(w) * (1 + s.critChance() * (s.critPower() - 1)) * (0.7 + 0.3 * s.hotPower()) * (0.75 + 0.25 * s.perk(Perk.EXECUTE));
		return hit / every;
	}

	/** 균형: 한 시간에 사냥, 의뢰, 배달을 섞어 하는 사람이 끝 레벨까지 걸리는 시간. */
	@Test
	void topLevelTakesDozensOfHours() {
		Growth g = new Growth();
		double hours = 0;
		Map<Integer, Double> when = new java.util.TreeMap<>();
		while (g.level() < Growth.TOP && hours < 500) {
			int stage = 1 + (int) (hours / 4);
			long an = 0;
			an += 60L * (Market.bounty("hound", stage) / 400) + 14L * (Market.bounty("sentinel", stage) / 400) + 5L * (Market.bounty("bulwark", stage) / 400) + Market.bounty("colossus", stage) / 400;
			an += 3L * (Market.fee(30 + 6 * stage) / 400) + 3 * (70_000 / 600);
			g.gain(an / 4);
			hours += 0.25;
			when.putIfAbsent(g.level() / 10 * 10, hours);
		}
		System.out.println("[균형] 레벨별 걸린 시간 " + when);
		assertTrue(when.get(10) > 1 && when.get(10) < 6, "레벨 10: " + when.get(10));
		assertTrue(hours > 30 && hours < 90, "끝 레벨: " + hours);
	}
}
