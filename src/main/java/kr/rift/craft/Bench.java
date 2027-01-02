package kr.rift.craft;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kr.rift.gear.Loadout;
import kr.rift.gear.Unique;
import kr.rift.ride.Purse;

/** 한 사람의 재료와 알아낸 설계도. */
public final class Bench {
	public static final Codec<Bench> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("mats").forGetter(b -> {
			Map<String, Integer> m = new HashMap<>();
			b.mats.forEach((k, n) -> m.put(k.name(), n));
			return m;
		}),
		Codec.STRING.listOf().fieldOf("known").forGetter(b -> b.known.stream().map(Enum::name).toList()),
		Codec.INT.optionalFieldOf("made", 0).forGetter(b -> b.made)).apply(i, Bench::new));

	public final Map<Mat, Integer> mats = new EnumMap<>(Mat.class);
	public final Set<Unique> known = EnumSet.noneOf(Unique.class);
	public int made;

	public Bench() {
	}

	private Bench(Map<String, Integer> mats, List<String> known, int made) {
		mats.forEach((n, c) -> Arrays.stream(Mat.values()).filter(m -> m.name().equals(n)).forEach(m -> this.mats.put(m, c)));
		known.forEach(n -> Arrays.stream(Unique.values()).filter(u -> u.name().equals(n)).forEach(this.known::add));
		this.made = made;
	}

	public int count(Mat m) {
		return mats.getOrDefault(m, 0);
	}

	public void add(Mat m, int n) {
		mats.merge(m, n, Integer::sum);
	}

	/** 이 조리법을 쓸 수 있는가. 희귀와 영웅은 침식 단계, 전설은 설계도가 있어야 한다. */
	public boolean open(Recipe r, int stage) {
		return r.unique != null ? known.contains(r.unique) : stage >= r.stage();
	}

	/** 몇 번 만들 수 있는가. */
	public int room(Recipe r, Loadout l, Purse p) {
		int n = r.shards(l.stage) == 0 ? 99 : l.shards / r.shards(l.stage);
		if (r.won(l.stage) > 0) {
			n = (int) Math.min(n, p.money / r.won(l.stage));
		}
		for (var e : r.needs.entrySet()) {
			n = Math.min(n, count(e.getKey()) / e.getValue());
		}
		if (r.slot != null) {
			n = Math.min(n, Math.min(1, Loadout.BAG - l.bag.size()));
		}
		if (r.good != null) {
			n = Math.min(n, (r.good.most - p.count(r.good)) / r.makes);
		}
		return Math.max(0, n);
	}

	/** 값을 치른다. room 을 먼저 확인해야 한다. */
	void spend(Recipe r, Loadout l, Purse p) {
		l.shards -= r.shards(l.stage);
		p.money -= r.won(l.stage);
		r.needs.forEach((m, n) -> add(m, -n));
		made++;
	}
}
