package kr.rift.run;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import kr.rift.shop.Market;
import kr.rift.world.Ruin;
import org.junit.jupiter.api.Test;

class HaulTest {
	@Test
	void keepsTheBest() {
		Haul h = new Haul();
		for (int i = 0; i < Haul.MAX; i++) {
			assertNull(h.add(Find.of(Relic.WIRE, 1)));
		}
		assertEquals(Relic.WIRE, h.add(Find.of(Relic.HEART, 1)).relic());
		assertEquals(Haul.MAX, h.items.size());
		assertEquals(Relic.HEART, h.sorted().getFirst().relic());
		assertEquals(Relic.WIRE.value * 19L + Relic.HEART.value, h.value());
	}

	/** 상자를 다 뒤진 한 사람의 몫이 거리 한 바퀴보다 낫되, 살 것이 없어질 만큼은 아니어야 한다. */
	@Test
	void economy() {
		Random r = new Random(7);
		long all = 0, half = 0, runs = 2000;
		for (int n = 0; n < runs; n++) {
			Haul h = new Haul(), few = new Haul();
			for (int i = 0; i < Ruin.BOXES.size(); i++) {
				int tier = Ruin.BOXES.get(i).tier();
				for (int k = 0; k < tier; k++) {
					if (r.nextInt(5) > 0) {
						Find f = Find.of(Relic.roll(tier, r), 1);
						h.add(f);
						if (i < 13) {
							few.add(f);
						}
					}
				}
			}
			all += h.value();
			half += few.value();
		}
		long street = 6 * Market.bounty("hound", 1) + 3 * Market.bounty("sentinel", 1) + Market.bounty("bulwark", 1) + Market.bounty("colossus", 1);
		System.out.println("폐역 평균 " + all / runs + ", 위층만 " + half / runs + ", 거리 " + street);
		assertTrue(all / runs > street * 1.5 && all / runs < street * 4, "다 뒤졌을 때 " + all / runs);
		assertTrue(half / runs < street, "얕은 곳만 돌았을 때 " + half / runs);
	}

	@Test
	void everyTierRolls() {
		Random r = new Random(1);
		for (int tier = 1; tier <= 3; tier++) {
			for (int i = 0; i < 500; i++) {
				assertNotNull(Relic.roll(tier, r));
			}
		}
		assertEquals(List.of(1, 2, 3), Ruin.BOXES.stream().map(kr.rift.world.Site.Box::tier).distinct().sorted().toList());
	}
}
