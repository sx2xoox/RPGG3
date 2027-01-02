package kr.rift.codex;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kr.rift.fish.Fish;
import kr.rift.gear.Edge;
import kr.rift.gear.Gun;
import kr.rift.gear.Unique;

/** 한 사람의 도감: 무엇을 몇 번 했는지와, 이미 보상을 받은 업적. */
public final class Notebook {
	public static final Codec<Notebook> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("count").forGetter(n -> n.count),
		Codec.STRING.listOf().fieldOf("paid").forGetter(n -> List.copyOf(n.paid))).apply(i, Notebook::new));
	/** 등급 하나에 드는 점수. */
	public static final int STEP = 40;
	private static final String[] TITLES = {"수습 조사원", "현장 조사원", "선임 조사원", "구역 책임", "침식 분석관", "수석 분석관"};

	private final Map<String, Integer> count = new HashMap<>();
	private final Set<String> paid = new HashSet<>();

	public Notebook() {
	}

	private Notebook(Map<String, Integer> count, List<String> paid) {
		this.count.putAll(count);
		this.paid.addAll(paid);
	}

	public int of(String key) {
		return count.getOrDefault(key, 0);
	}

	/** n 만큼 더하고, 이번에 이룬 업적을 돌려준다. */
	public List<Deed> add(String key, int n) {
		List<Deed> before = done();
		count.merge(key, n, Integer::sum);
		List<Deed> now = new ArrayList<>(done());
		now.removeAll(before);
		return now;
	}

	/** 더 큰 값만 남긴다. */
	public void keep(String key, int n) {
		count.merge(key, n, Math::max);
	}

	public int progress(Deed d) {
		int n = 0;
		for (Map.Entry<String, Integer> e : count.entrySet()) {
			if (e.getKey().startsWith(d.key)) {
				n += d.kinds ? 1 : e.getValue();
			}
		}
		return Math.min(n, d.goal);
	}

	public boolean done(Deed d) {
		return progress(d) >= d.goal;
	}

	public List<Deed> done() {
		List<Deed> out = new ArrayList<>();
		for (Deed d : Deed.values()) {
			if (done(d)) {
				out.add(d);
			}
		}
		return out;
	}

	public boolean paid(Deed d) {
		return paid.contains(d.name());
	}

	/** 이뤘지만 아직 받지 않은 보상. */
	public List<Deed> waiting() {
		return done().stream().filter(d -> !paid(d)).toList();
	}

	/** 보상을 받는다. 받을 것이 아니면 0. */
	public int pay(Deed d) {
		return done(d) && paid.add(d.name()) ? d.won : 0;
	}

	public int specimens() {
		int n = 0;
		for (Specimen s : Specimen.values()) {
			n += of("kill." + s.mob()) > 0 ? 1 : 0;
		}
		return n;
	}

	public int gear() {
		return kinds("arm.") + kinds("unique.");
	}

	public int fish() {
		return kinds("fish.");
	}

	private int kinds(String key) {
		return (int) count.keySet().stream().filter(k -> k.startsWith(key)).count();
	}

	public static int gearTotal() {
		return Gun.values().length + Edge.values().length + Unique.values().length;
	}

	public int found() {
		return specimens() + gear() + fish() + done().size();
	}

	public static int total() {
		return Specimen.values().length + gearTotal() + Fish.values().length + Deed.values().length;
	}

	private int score() {
		return specimens() * 12 + gear() * 6 + fish() * 6 + done().size() * 10;
	}

	public int rank() {
		return 1 + score() / STEP;
	}

	public float toNext() {
		return score() % STEP / (float) STEP;
	}

	public String title() {
		return TITLES[Math.min((rank() - 1) / 3, TITLES.length - 1)];
	}
}
