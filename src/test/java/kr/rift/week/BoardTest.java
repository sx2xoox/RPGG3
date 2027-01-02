package kr.rift.week;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BoardTest {
	private static Board.Row row(String name, int score, int best) {
		return new Board.Row(name, score, best, Map.of(), List.of());
	}

	@Test
	void weekTurnsOnMondayMorning() {
		for (long w : new long[] {0, 2900, 2975, 3100}) {
			var t = Instant.ofEpochSecond(Board.end(w)).atZone(ZoneId.of("Asia/Seoul"));
			assertEquals(DayOfWeek.MONDAY, t.getDayOfWeek());
			assertEquals(6, t.getHour());
			assertEquals(w, Board.weekOf(Board.end(w) - 1));
			assertEquals(w + 1, Board.weekOf(Board.end(w)));
		}
	}

	@Test
	void everyWeekHasOneOfEachKindAndNeverRepeats() {
		for (long w = -3; w < 60; w++) {
			List<Bounty> now = Bounty.of(w), next = Bounty.of(w + 1);
			assertEquals(4, now.stream().map(b -> b.group).distinct().count());
			for (int k = 0; k < 4; k++) {
				assertNotEquals(now.get(k), next.get(k));
			}
		}
	}

	@Test
	void countsByPrefixAndByKind() {
		Map<String, Integer> n = Map.of("raid.ruin", 4, "raid.mall", 1, "kill.hound", 7, "kill.hound_elite", 1, "kill.dozer", 2, "kill.bulwark", 3);
		assertEquals(5, Bounty.LATE.progress(n));
		assertEquals(2, Bounty.EXITS.progress(n));
		assertEquals(8, Bounty.STRAYS.progress(n));
		assertEquals(5, Bounty.HEAVY.progress(n));
		assertEquals(13, Bounty.SWEEP.progress(n));
	}

	@Test
	void ranksByScoreThenTime() {
		Board b = new Board(1, Map.of("a", row("가", 500, 0), "b", row("나", 900, 9000), "c", row("다", 900, 8000), "d", row("라", 500, 7000)), Map.of());
		assertEquals(List.of("c", "b", "d", "a"), b.ranking().stream().map(Map.Entry::getKey).toList());
	}

	@Test
	void rollKeepsWhatIsOwed() {
		long w = 10;
		Bounty first = Bounty.of(w).getFirst();
		Board.Row done = Board.Row.fresh("가");
		for (int k = 0; k < first.goal; k++) {
			done = done.note(first == Bounty.BIG ? "boss" : first == Bounty.ALLEY ? "hunt" : "siege", 300);
		}
		Board b = new Board(w, Map.of("a", done, "b", row("나", 0, 0)), Map.of("z", new Board.Owed(2, 5, 4000, List.of())));
		assertSame(b, b.roll(w));
		Board next = b.roll(w + 1);
		assertTrue(next.rows().isEmpty());
		assertEquals(List.of(first.name()), next.owed().get("a").bounties());
		assertEquals(4000, next.owed().get("z").score(), "먼저 밀린 몫도 남는다");
		assertEquals(2, next.owed().size(), "아무것도 하지 않은 사람은 받을 것이 없다");
		assertEquals(1, next.settled("a").owed().size());
		assertTrue(done.pay(List.of(first)).waiting(w).isEmpty());
		var json = Board.CODEC.encodeStart(JsonOps.INSTANCE, next).getOrThrow();
		assertEquals(next, Board.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
	}

	@Test
	void tiersRise() {
		assertEquals(Tier.ENTRY, Tier.of(2999));
		assertEquals(Tier.BRONZE, Tier.of(3000));
		assertEquals(Tier.GOLD, Tier.of(99999));
		assertEquals(0, Tier.podium(1, 1), "혼자일 때는 순위 보상이 없다");
		assertEquals(Tier.PODIUM[0], Tier.podium(1, 2));
		assertEquals(0, Tier.podium(4, 9));
	}
}
