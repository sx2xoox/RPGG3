package kr.rift.social;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.ride.Purse;
import kr.rift.shop.Market;

/** 거래에서 한 사람이 내놓은 것. 잠그기 전에는 가방에 그대로 있고, 성사될 때 한꺼번에 옮긴다. */
public final class Side {
	public static final int SLOTS = 6;
	public static final long MOST = 1_000_000_000L;

	public final List<Integer> gear = new ArrayList<>();
	public final Map<Market.Good, Integer> goods = new EnumMap<>(Market.Good.class);
	public int shards;
	public long won;
	public boolean locked, sure;

	/** 차지한 칸 수. */
	public int used() {
		return gear.size() + goods.size() + (shards > 0 ? 1 : 0);
	}

	public boolean empty() {
		return used() == 0 && won == 0;
	}

	private static Gear find(Loadout l, int id) {
		return l.bag.stream().filter(g -> g.id() == id && !g.locked()).findFirst().orElse(null);
	}

	public List<Gear> list(Loadout l) {
		return gear.stream().map(id -> find(l, id)).filter(java.util.Objects::nonNull).toList();
	}

	/** 장비를 올리거나, 이미 올린 것이면 내린다. */
	public boolean toggle(int id, Loadout l) {
		if (gear.remove((Integer) id)) {
			return true;
		}
		return used() < SLOTS && find(l, id) != null && gear.add(id);
	}

	public boolean put(Market.Good g, int n, Purse p) {
		n = Math.clamp(n, 0, p.count(g));
		if (!g.carried() || n == goods.getOrDefault(g, 0) || !goods.containsKey(g) && used() >= SLOTS) {
			return false;
		}
		if (n == 0) {
			goods.remove(g);
		} else {
			goods.put(g, n);
		}
		return true;
	}

	public boolean shards(int n, Loadout l) {
		n = Math.clamp(n, 0, l.shards);
		if (n == shards || shards == 0 && used() >= SLOTS) {
			return false;
		}
		shards = n;
		return true;
	}

	public boolean won(long n, Purse p) {
		n = Math.clamp(n, 0, Math.min(MOST, p.money));
		if (n == won) {
			return false;
		}
		won = n;
		return true;
	}

	/** 내놓은 것을 아직 다 가지고 있는가. */
	private boolean holds(Loadout l, Purse p) {
		return used() <= SLOTS && new HashSet<>(gear).size() == gear.size() && gear.stream().allMatch(id -> find(l, id) != null) && shards >= 0 && shards <= l.shards && won >= 0 && won <= p.money
			&& goods.entrySet().stream().allMatch(e -> e.getValue() > 0 && e.getValue() <= p.count(e.getKey()));
	}

	/** 받는 쪽에 들어갈 자리가 있는가. */
	private static boolean fits(Side give, Side take, Loadout l, Purse p) {
		return l.bag.size() - give.gear.size() + take.gear.size() <= Loadout.BAG
			&& take.goods.entrySet().stream().allMatch(e -> p.count(e.getKey()) - give.goods.getOrDefault(e.getKey(), 0) + e.getValue() <= e.getKey().most);
	}

	private List<Gear> take(Loadout l, Purse p) {
		List<Gear> out = list(l);
		l.bag.removeAll(out);
		l.shards -= shards;
		p.money -= won;
		goods.forEach((g, n) -> p.goods.merge(g, -n, Integer::sum));
		return out;
	}

	private void give(List<Gear> moved, Loadout l, Purse p) {
		moved.forEach(g -> l.bag.add(g.as(l.nextId++)));
		l.shards += shards;
		p.money += won;
		goods.forEach((g, n) -> p.goods.merge(g, n, Integer::sum));
	}

	/** 서로 바꾼다. 하나라도 맞지 않으면 아무것도 옮기지 않고 까닭을 돌려준다. 성사되면 null. */
	public static String swap(Side a, Loadout la, Purse pa, Side b, Loadout lb, Purse pb) {
		if (a.empty() && b.empty()) {
			return "올린 물건이 없습니다";
		}
		if (!a.holds(la, pa) || !b.holds(lb, pb)) {
			return "내놓은 물건이 바뀌어 거래를 멈췄습니다";
		}
		if (!fits(a, b, la, pa) || !fits(b, a, lb, pb)) {
			return "받을 자리가 모자랍니다";
		}
		List<Gear> fromA = a.take(la, pa), fromB = b.take(lb, pb);
		a.give(fromA, lb, pb);
		b.give(fromB, la, pa);
		return null;
	}
}
