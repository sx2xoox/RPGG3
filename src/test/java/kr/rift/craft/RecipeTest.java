package kr.rift.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.Random;
import kr.rift.gear.Affix;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.gear.Unique;
import kr.rift.ride.Purse;
import kr.rift.shop.Market;
import org.junit.jupiter.api.Test;

class RecipeTest {
	@Test
	void 만들어_팔거나_분해해도_이득이_없다() {
		for (Recipe r : Recipe.ALL) {
			for (int level = 1; r.slot != null && level <= 30; level += 3) {
				Gear g = r.forge(1, level, r.choices().getFirst(), new Random(level));
				assertTrue(Market.resale(g) < r.won(level), r.name + " 되팔기 " + Market.resale(g) + " / " + r.won(level));
				assertTrue(g.salvage() < r.shards(level), r.name + " 분해 " + g.salvage() + " / " + r.shards(level));
			}
		}
	}

	@Test
	void 고른_옵션이_꼭_붙고_겹치지_않는다() {
		for (Recipe r : Recipe.ALL) {
			for (Affix a : r.choices()) {
				for (int seed = 0; seed < 20; seed++) {
					Gear g = r.forge(1, 3, a, new Random(seed));
					assertEquals(a, g.lines().getFirst().affix());
					assertTrue(g.lines().getFirst().value() >= (a.lo + a.hi) / 2 && g.lines().getFirst().value() <= a.hi);
					assertEquals(g.lines().size(), g.lines().stream().map(Gear.Line::affix).distinct().count());
					assertEquals(Math.min(r.grade.affixes(), r.choices().size()), g.lines().size());
					assertTrue(g.roll() >= 0.5F);
					assertEquals(r.unique, g.unique());
				}
			}
		}
	}

	@Test
	void 재료를_서로_바꿔도_늘지_않는다() {
		Recipe circuit = Recipe.ALL.stream().filter(r -> r.mat == Mat.CIRCUIT).findFirst().orElseThrow(), alloy = Recipe.ALL.stream().filter(r -> r.mat == Mat.ALLOY).findFirst().orElseThrow();
		assertTrue(circuit.needs.get(Mat.ALLOY) * alloy.needs.get(Mat.CIRCUIT) > circuit.makes * alloy.makes);
	}

	@Test
	void 단계와_설계도와_재료를_지킨다() {
		Bench b = new Bench();
		Loadout l = new Loadout();
		Purse p = new Purse();
		Recipe rare = Recipe.ALL.stream().filter(r -> r.grade.name().equals("RARE") && r.slot != null).findFirst().orElseThrow(), wire = Recipe.ALL.stream().filter(r -> r.unique == Unique.WIRE).findFirst().orElseThrow();
		assertFalse(b.open(rare, 1));
		assertTrue(b.open(rare, 2));
		assertFalse(b.open(wire, 20));
		b.known.add(Unique.WIRE);
		assertTrue(b.open(wire, 1));
		assertEquals(0, b.room(rare, l, p));
		l.shards = 1000;
		p.money = 10_000_000;
		rare.needs.forEach((m, n) -> b.add(m, n));
		assertEquals(1, b.room(rare, l, p));
		b.spend(rare, l, p);
		assertEquals(0, b.room(rare, l, p));
		assertTrue(b.mats.values().stream().allMatch(n -> n == 0));
	}

	@Test
	void 저장했다_읽으면_그대로다() {
		Bench b = new Bench();
		b.add(Mat.ALLOY, 7);
		b.known.add(Unique.COOKER);
		b.made = 3;
		Bench c = Bench.CODEC.parse(JsonOps.INSTANCE, Bench.CODEC.encodeStart(JsonOps.INSTANCE, b).getOrThrow()).getOrThrow();
		assertEquals(b.mats, c.mats);
		assertEquals(b.known, c.known);
		assertEquals(3, c.made);
	}
}
