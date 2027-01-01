package kr.rift.fish;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;

/** 한 사람의 낚시 도구와 기록. */
public final class Creel {
	public static final int BAIT = 3, NET = 3, RIG = 2;
	/** 도구함이 다시 차는 시간. */
	static final long REFILL = 20 * 60 * 1000;
	public static final Codec<Creel> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("bait").forGetter(c -> c.bait), Codec.INT.fieldOf("net").forGetter(c -> c.net), Codec.INT.fieldOf("rig").forGetter(c -> c.rig),
		Codec.LONG.fieldOf("filled").forGetter(c -> c.filled),
		Codec.unboundedMap(Codec.STRING, Codec.FLOAT).fieldOf("best").forGetter(c -> c.best),
		Codec.INT.fieldOf("total").forGetter(c -> c.total)).apply(i, Creel::new));

	public int bait = BAIT, net = NET, rig = RIG, total;
	long filled;
	/** 어종 이름 → 가장 긴 기록(cm). */
	public final Map<String, Float> best = new HashMap<>();

	public Creel() {
	}

	private Creel(int bait, int net, int rig, long filled, Map<String, Float> best, int total) {
		this.bait = bait;
		this.net = net;
		this.rig = rig;
		this.filled = filled;
		this.best.putAll(best);
		this.total = total;
	}

	/** 도구함을 열 때. 시간이 지났으면 다시 채운다. */
	boolean fill(long now) {
		if (now - filled < REFILL) {
			return false;
		}
		filled = now;
		bait = BAIT;
		net = NET;
		rig = RIG;
		return true;
	}

	/** 잡은 것을 적는다. 기록을 깼으면 true. */
	boolean note(Fish f, float cm) {
		total++;
		Float old = best.get(f.name());
		if (old != null && old >= cm) {
			return false;
		}
		best.put(f.name(), cm);
		return true;
	}
}
