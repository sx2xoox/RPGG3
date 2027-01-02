package kr.rift.gear;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import kr.rift.combat.Fighter;
import org.junit.jupiter.api.Test;

class GearTest {
	private static final String[] RUN = {"hound", "hound", "hound", "hound", "hound", "sentinel", "bulwark", "sentinel", "hound", "colossus"};

	@Test
	void rolledGearIsAlwaysValid() {
		Random r = new Random(1);
		for (int i = 0; i < 20000; i++) {
			Gear g = Loot.roll(i, 1 + i % 60, Grade.values()[i % 5], r);
			assertEquals(g.grade().affixes(), g.lines().stream().map(Gear.Line::affix).distinct().count());
			assertTrue(g.lines().stream().allMatch(l -> l.affix().fits(g.slot()) && l.value() >= l.affix().lo && l.value() <= l.affix().hi));
			assertEquals(g.grade() == Grade.LEGEND, g.unique() != null);
			assertTrue(g.unique() == null || g.unique().slot == g.slot());
		}
	}

	@Test
	void bossAlwaysGivesRareAndPityGuaranteesLegend() {
		Random r = new Random(2);
		Loadout l = new Loadout();
		int dry = 0, worst = 0, legends = 0;
		for (int i = 0; i < 5000; i++) {
			var d = Loot.drop(l, "colossus", 1, r);
			assertEquals(4, d.size());
			assertTrue(d.getFirst().grade().ordinal() >= Grade.RARE.ordinal());
			boolean got = d.stream().anyMatch(g -> g.grade() == Grade.LEGEND);
			dry = got ? 0 : dry + 1;
			worst = Math.max(worst, dry);
			legends += got ? 1 : 0;
		}
		assertTrue(worst <= Loot.PITY, "연속 " + worst);
		assertTrue(legends > 5000 / 12 && legends < 5000 / 5, "전설 " + legends);
	}

	@Test
	void bagKeepsLockedGearAndTurnsTheWeakestIntoShards() {
		Random r = new Random(3);
		Loadout l = new Loadout();
		Gear poor = Loot.roll(9999, Slot.RIFLE, 1, Grade.COMMON, r);
		l.add(poor);
		assertTrue(l.lock(9999));
		for (int i = 0; i < 200; i++) {
			l.add(Loot.roll(i, 5, Grade.FINE, r));
		}
		assertEquals(Loadout.BAG, l.bag.size());
		assertTrue(l.bag.stream().anyMatch(g -> g.id() == 9999));
		assertFalse(l.salvage(9999));
		assertTrue(l.shards > 0);
	}

	@Test
	void equipSwapsAndNothingIsLostOrCopied() {
		Random r = new Random(4);
		Loadout l = new Loadout();
		l.add(Loot.roll(1, Slot.CORE, 1, Grade.FINE, r));
		l.add(Loot.roll(2, Slot.CORE, 2, Grade.RARE, r));
		assertTrue(l.equip(1));
		assertTrue(l.equip(2));
		assertFalse(l.equip(2));
		assertEquals(2, l.worn.get(Slot.CORE).id());
		assertEquals(1, l.bag.size());
		assertEquals(1, l.bag.getFirst().id());
	}

	@Test
	void upgradeCostsShardsAndSalvageNeverProfits() {
		Random r = new Random(5);
		for (Grade grade : Grade.values()) {
			Loadout l = new Loadout();
			Gear g = Loot.roll(1, Slot.BLADE, 7, grade, r);
			l.add(g);
			assertFalse(l.upgrade(1));
			l.shards = 100000;
			for (int i = 0; i < Gear.MAX_PLUS; i++) {
				assertTrue(l.upgrade(1));
			}
			assertFalse(l.upgrade(1));
			assertEquals(g.main() * 1.3F, l.bag.getFirst().main(), 0.01);
			assertTrue(l.salvage(1));
			assertTrue(l.shards < 100000 + g.salvage());
		}
	}

	@Test
	void statsReachTheFighter() {
		Fighter f = new Fighter();
		Loadout l = new Loadout();
		l.add(new Gear(1, Slot.RIFLE, 1, Grade.LEGEND, 0.5F, java.util.List.of(new Gear.Line(Affix.MAG, 8), new Gear.Line(Affix.RELOAD, 10)), Unique.IDLING, 0, false));
		l.equip(1);
		f.stats = l.stats(new kr.rift.grow.Growth());
		f.startReload();
		for (int i = 0; i < f.stats.reload(); i++) {
			f.tick();
		}
		assertEquals(32, f.mag);
		f.overload = 90;
		f.fire();
		assertEquals(32, f.mag, "과열 중에는 탄약을 쓰지 않는다");
	}

	/**
	 * 균형: 나온 것 중 좋은 걸 끼며 단계를 하나씩 오르는 사람을 흉내 낸다.
	 * 적은 단계마다 10% 단단하고 아파진다. 잡는 시간과 받는 피해가 1단계의 두 배를 넘으면 벽이고, 절반 아래면 싱겁다.
	 */
	@Test
	void difficultyStaysInBandWhileClimbing() {
		Random r = new Random(6);
		int people = 300;
		for (int stage : new int[] {2, 5, 10, 20, 40}) {
			double time = 0, hurt = 0;
			for (int i = 0; i < people; i++) {
				Loadout l = new Loadout();
				for (int s = 1; s < stage; s++) {
					for (String m : RUN) {
						l.shards += Loot.shards(m, s);
						Loot.drop(l, m, s, r).forEach(l::add);
					}
					for (Gear g : java.util.List.copyOf(l.bag)) {
						if (l.better(g)) {
							l.equip(g.id());
						}
					}
				}
				Stats st = l.stats(new kr.rift.grow.Growth());
				float hard = Gear.growth(stage);
				float crit = 1 + st.critChance() * (st.critPower() - 1), base = 1 + 0.05F * 0.5F;
				time += hard / (st.main(Slot.RIFLE) / Slot.RIFLE.base * crit / base);
				hurt += hard * st.taken();
			}
			time /= people;
			hurt /= people;
			System.out.printf("[균형] %d단계: 잡는 시간 %.2f배, 받는 피해 %.2f배%n", stage, time, hurt);
			assertTrue(time > 0.5 && time < 2 && hurt > 0.5 && hurt < 2, stage + "단계 " + time + " " + hurt);
		}
	}

	@Test
	void clearSparesLockedRareAndBetterGear() {
		Loadout l = new Loadout();
		Gear weak = new Gear(1, Slot.VEST, 1, Grade.COMMON, 0, java.util.List.of(), null, 0, false);
		l.worn.put(Slot.VEST, new Gear(9, Slot.VEST, 3, Grade.RARE, 1, java.util.List.of(), null, 0, false));
		l.bag.add(weak);
		l.bag.add(new Gear(2, Slot.VEST, 1, Grade.COMMON, 0, java.util.List.of(), null, 0, true));
		l.bag.add(new Gear(3, Slot.VEST, 1, Grade.RARE, 0, java.util.List.of(), null, 0, false));
		l.bag.add(new Gear(4, Slot.CORE, 5, Grade.COMMON, 0, java.util.List.of(), null, 0, false));
		assertEquals(1, l.clear());
		assertEquals(weak.salvage(), l.shards);
		assertEquals(3, l.bag.size());
	}
}
