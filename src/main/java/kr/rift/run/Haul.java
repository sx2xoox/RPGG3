package kr.rift.run;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** 한 사람이 폐역에서 들고 있는 전리품. inside 는 아직 안에 있는지. 접속이 끊겨도 남도록 저장한다. */
public final class Haul {
	/** 들 수 있는 수와, 못 나와도 잃지 않는 수. */
	public static final int MAX = 20, SAFE = 2;
	private static final Comparator<Find> RICH = Comparator.comparingLong(Find::value).reversed();
	public static final Codec<Haul> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.BOOL.fieldOf("inside").forGetter(h -> h.inside),
		Find.CODEC.listOf().fieldOf("items").forGetter(h -> List.copyOf(h.items))).apply(i, Haul::new));

	public final List<Find> items = new ArrayList<>();
	public boolean inside;

	public Haul() {
	}

	public Haul(boolean inside, Collection<Find> items) {
		this.inside = inside;
		this.items.addAll(items);
	}

	/** 챙긴다. 자리가 없으면 가장 값싼 하나를 두고 가고, 그것을 돌려준다. */
	public Find add(Find f) {
		items.add(f);
		if (items.size() <= MAX) {
			return null;
		}
		Find least = items.stream().min(Comparator.comparingLong(Find::value)).orElse(f);
		items.remove(least);
		return least;
	}

	public long value() {
		return items.stream().mapToLong(Find::value).sum();
	}

	/** 비싼 것부터. 앞의 SAFE 개가 안전 칸에 든 것이다. */
	public List<Find> sorted() {
		return items.stream().sorted(RICH).toList();
	}
}
