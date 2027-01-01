package kr.rift.gear;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import kr.rift.grow.Growth;

/** 한 사람의 장비, 가방, 파편, 침식 단계. 월드에 저장된다. */
public final class Loadout {
	public static final int BAG = 40;

	public final Map<Slot, Gear> worn = new EnumMap<>(Slot.class);
	public final List<Gear> bag = new ArrayList<>();
	/** stage: 도전할 수 있는 가장 높은 침식 단계. dry: 전설 없이 잡은 보스 수. */
	public int shards, stage = 1, dry, nextId = 1;

	public Loadout() {
	}

	public Loadout(Collection<Gear> worn, Collection<Gear> bag, int shards, int stage, int dry, int nextId) {
		worn.forEach(g -> this.worn.put(g.slot(), g));
		this.bag.addAll(bag);
		this.shards = shards;
		this.stage = stage;
		this.dry = dry;
		this.nextId = nextId;
	}

	private int find(int id) {
		for (int i = 0; i < bag.size(); i++) {
			if (bag.get(i).id() == id) {
				return i;
			}
		}
		return -1;
	}

	/** 가방에 넣는다. 가득 찼으면 잠그지 않은 것 중 가장 약한 하나를 파편으로 바꾸고 그것을 돌려준다. */
	public Gear add(Gear g) {
		bag.add(g);
		if (bag.size() <= BAG) {
			return null;
		}
		Gear weak = bag.stream().filter(x -> !x.locked()).min(Comparator.comparingDouble(Gear::score)).orElse(g);
		bag.remove(weak);
		shards += weak.salvage();
		return weak;
	}

	/** 가방의 장비를 끼고, 끼고 있던 것은 그 자리로 보낸다. */
	public boolean equip(int id) {
		int i = find(id);
		if (i < 0) {
			return false;
		}
		Gear g = bag.get(i), old = worn.put(g.slot(), g);
		if (old == null) {
			bag.remove(i);
		} else {
			bag.set(i, old);
		}
		return true;
	}

	public boolean salvage(int id) {
		int i = find(id);
		if (i < 0 || bag.get(i).locked()) {
			return false;
		}
		shards += bag.remove(i).salvage();
		return true;
	}

	/** 한꺼번에 분해할 것: 잠그지 않은 일반·고급 가운데 지금 낀 것보다 나을 게 없는 장비. */
	public List<Gear> junk() {
		return bag.stream().filter(g -> !g.locked() && g.grade().ordinal() <= Grade.FINE.ordinal() && !better(g)).toList();
	}

	public int clear() {
		List<Gear> junk = junk();
		junk.forEach(g -> salvage(g.id()));
		return junk.size();
	}

	public boolean lock(int id) {
		return change(id, g -> g.with(g.plus(), !g.locked()));
	}

	public boolean upgrade(int id) {
		return change(id, g -> {
			if (g.plus() >= Gear.MAX_PLUS || shards < g.upgradeCost()) {
				return null;
			}
			shards -= g.upgradeCost();
			return g.with(g.plus() + 1, g.locked());
		});
	}

	private boolean change(int id, java.util.function.UnaryOperator<Gear> f) {
		int i = find(id);
		Gear old = i >= 0 ? bag.get(i) : worn.values().stream().filter(g -> g.id() == id).findFirst().orElse(null);
		Gear now = old == null ? null : f.apply(old);
		if (now == null) {
			return false;
		}
		if (i >= 0) {
			bag.set(i, now);
		} else {
			worn.put(now.slot(), now);
		}
		return true;
	}

	/** 지금 낀 것보다 나은가. */
	public boolean better(Gear g) {
		Gear on = worn.get(g.slot());
		return g.score() > (on == null ? 1 : on.score());
	}

	public Stats stats(Growth grown) {
		return new Stats(worn, grown);
	}
}
