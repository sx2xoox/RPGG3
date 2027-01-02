package kr.rift.week;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 한 주 동안 모두의 기록. 주가 바뀌면 rows 를 비우고, 아직 못 준 보상은 owed 에 남긴다. */
public record Board(long week, Map<String, Row> rows, Map<String, Owed> owed) {
	/** 월요일 06시(한국 시각)에 주가 바뀐다. */
	private static final long FIRST = 3 * 86400 + 21 * 3600, WEEK = 7 * 86400;

	/** best: 가장 빨리 살아 나온 시간(틱). 없으면 0. */
	public record Row(String name, int score, int best, Map<String, Integer> notes, List<String> paid) {
		static final Codec<Row> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("name").forGetter(Row::name), Codec.INT.fieldOf("score").forGetter(Row::score), Codec.INT.fieldOf("best").forGetter(Row::best),
			Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("notes").forGetter(Row::notes), Codec.STRING.listOf().fieldOf("paid").forGetter(Row::paid)).apply(i, Row::new));

		public static Row fresh(String name) {
			return new Row(name, 0, 0, Map.of(), List.of());
		}

		Row note(String key, int points) {
			Map<String, Integer> m = new HashMap<>(notes);
			m.merge(key, 1, Integer::sum);
			return new Row(name, score + points, best, Map.copyOf(m), paid);
		}

		Row time(int took) {
			return new Row(name, score, best == 0 ? took : Math.min(best, took), notes, paid);
		}

		Row pay(List<Bounty> got) {
			List<String> p = new ArrayList<>(paid);
			got.forEach(b -> p.add(b.name()));
			return new Row(name, score, best, notes, List.copyOf(p));
		}

		/** 마쳤지만 보상을 받지 않은 의뢰. */
		public List<Bounty> waiting(long week) {
			return Bounty.of(week).stream().filter(b -> b.done(notes) && !paid.contains(b.name())).toList();
		}
	}

	/** 지난주의 결과. bounties 는 받지 않고 넘긴 의뢰 보상. */
	public record Owed(int rank, int people, int score, List<String> bounties) {
		static final Codec<Owed> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("rank").forGetter(Owed::rank), Codec.INT.fieldOf("people").forGetter(Owed::people), Codec.INT.fieldOf("score").forGetter(Owed::score),
			Codec.STRING.listOf().fieldOf("bounties").forGetter(Owed::bounties)).apply(i, Owed::new));
	}

	public static final Codec<Board> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.LONG.fieldOf("week").forGetter(Board::week), Codec.unboundedMap(Codec.STRING, Row.CODEC).fieldOf("rows").forGetter(Board::rows),
		Codec.unboundedMap(Codec.STRING, Owed.CODEC).fieldOf("owed").forGetter(Board::owed)).apply(i, Board::new));

	public static long weekOf(long seconds) {
		return Math.floorDiv(seconds - FIRST, WEEK);
	}

	/** 이 주가 끝나는 때. */
	public static long end(long week) {
		return (week + 1) * WEEK + FIRST;
	}

	/** 점수가 높은 차례. 같으면 빨리 나온 사람이 앞선다. */
	public List<Map.Entry<String, Row>> ranking() {
		return rows.entrySet().stream().sorted(Comparator.<Map.Entry<String, Row>>comparingInt(e -> -e.getValue().score)
			.thenComparingInt(e -> e.getValue().best == 0 ? Integer.MAX_VALUE : e.getValue().best).thenComparing(e -> e.getValue().name)).toList();
	}

	Board with(String id, Row row) {
		Map<String, Row> m = new HashMap<>(rows);
		m.put(id, row);
		return new Board(week, Map.copyOf(m), owed);
	}

	Board settled(String id) {
		Map<String, Owed> m = new HashMap<>(owed);
		m.remove(id);
		return new Board(week, rows, Map.copyOf(m));
	}

	/** 새 주로 넘긴다. */
	Board roll(long now) {
		if (now == week) {
			return this;
		}
		Map<String, Owed> m = new HashMap<>(owed);
		List<Map.Entry<String, Row>> all = ranking();
		for (int k = 0; k < all.size(); k++) {
			Row r = all.get(k).getValue();
			if (r.score > 0) {
				m.put(all.get(k).getKey(), new Owed(k + 1, all.size(), r.score, r.waiting(week).stream().map(Enum::name).toList()));
			}
		}
		return new Board(now, Map.of(), Map.copyOf(m));
	}
}
