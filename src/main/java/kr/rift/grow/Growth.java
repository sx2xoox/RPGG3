package kr.rift.grow;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumMap;
import java.util.Map;

/** 한 사람의 레벨과 익힌 스킬. 월드에 저장된다. */
public final class Growth {
	public static final int TOP = 50;
	/** 되돌릴 때 돌려받는 점수 하나마다 내는 돈. */
	public static final int RESET = 15_000;
	private static final Codec<Perk> PERK = Codec.STRING.comapFlatMap(Growth::parse, Perk::name);

	public static final Codec<Growth> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.LONG.fieldOf("xp").forGetter(g -> g.xp),
		Codec.unboundedMap(PERK, Codec.INT).fieldOf("perks").forGetter(g -> g.ranks)).apply(i, Growth::new));

	public long xp;
	private final Map<Perk, Integer> ranks = new EnumMap<>(Perk.class);

	public Growth() {
	}

	private Growth(long xp, Map<Perk, Integer> ranks) {
		this.xp = xp;
		ranks.forEach((p, n) -> this.ranks.put(p, Math.clamp(n, 0, p.max)));
	}

	private static DataResult<Perk> parse(String name) {
		return java.util.Arrays.stream(Perk.values()).filter(p -> p.name().equals(name)).findFirst().map(DataResult::success).orElseGet(() -> DataResult.error(() -> "없는 스킬: " + name));
	}

	/** 이 레벨에서 다음으로 가는 데 드는 경험치. */
	public static int need(int level) {
		return (int) Math.round((300 + 28 * Math.pow(level, 1.65)) / 10) * 10;
	}

	public int level() {
		int l = 1;
		long left = xp;
		while (l < TOP && left >= need(l)) {
			left -= need(l++);
		}
		return l;
	}

	/** 이번 레벨에서 모은 경험치. */
	public long into() {
		long left = xp;
		for (int l = 1; l < TOP && left >= need(l); l++) {
			left -= need(l);
		}
		return left;
	}

	public int rank(Perk p) {
		return ranks.getOrDefault(p, 0);
	}

	/** 지금 효과의 크기. 퍼센트는 0~100. */
	public float value(Perk p) {
		return p.per * rank(p);
	}

	public int spent(Perk.Tree t) {
		return t.perks().stream().mapToInt(this::rank).sum();
	}

	/** 아직 쓰지 않은 스킬 점수. 레벨이 오를 때마다 하나씩 받는다. */
	public int points() {
		int used = 0;
		for (int n : ranks.values()) {
			used += n;
		}
		return level() - 1 - used;
	}

	/** 앞선 스킬을 익혀 길이 열렸는가. */
	public boolean open(Perk p) {
		return p.parents().isEmpty() || p.parents().stream().anyMatch(a -> p.tier() == 4 ? rank(a) == a.max : rank(a) > 0);
	}

	/** 익힐 수 없으면 그 까닭, 있으면 null. */
	public String barred(Perk p) {
		if (rank(p) >= p.max) {
			return "끝까지 익혔습니다";
		}
		if (!open(p)) {
			String names = String.join(", ", p.parents().stream().map(a -> a.ko).toList());
			return p.tier() == 4 ? "먼저 끝까지 익혀야 합니다: " + names : "먼저 익혀야 합니다: " + names;
		}
		return points() < 1 ? "스킬 점수가 없습니다" : null;
	}

	public boolean learn(Perk p) {
		if (barred(p) != null) {
			return false;
		}
		ranks.merge(p, 1, Integer::sum);
		return true;
	}

	public void forget(Perk.Tree t) {
		t.perks().forEach(ranks::remove);
	}

	/** 한 단계 더 익혔을 때의 모습. 화면에서 견주는 데 쓴다. */
	public Growth with(Perk p) {
		Growth g = new Growth(xp, ranks);
		if (rank(p) < p.max) {
			g.ranks.merge(p, 1, Integer::sum);
		}
		return g;
	}

	/** 경험치를 얻는다. 오른 레벨 수를 돌려준다. */
	public int gain(long n) {
		int was = level();
		xp += Math.max(0, n);
		return level() - was;
	}
}
