package kr.rift.ride;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.shop.Market;

/** 한 사람의 돈, 탈것, 지닌 소모품, 그리고 이 사람에게 열린 보급소 진열대. */
public final class Purse {
	public static final Codec<Purse> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.LONG.fieldOf("money").forGetter(p -> p.money),
		Codec.STRING.listOf().fieldOf("rides").forGetter(p -> p.rides.stream().map(Enum::name).toList()),
		Codec.STRING.optionalFieldOf("last", "").forGetter(p -> p.last == null ? "" : p.last.name()),
		Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("goods", Map.of()).forGetter(p -> {
			Map<String, Integer> m = new HashMap<>();
			p.goods.forEach((g, n) -> m.put(g.name(), n));
			return m;
		}),
		Gear.CODEC.listOf().optionalFieldOf("shelf", List.of()).forGetter(p -> List.copyOf(p.shelf)),
		Codec.INT.optionalFieldOf("sold", 0).forGetter(p -> p.sold),
		Codec.LONG.optionalFieldOf("restock", 0L).forGetter(p -> p.restock),
		Note.CODEC.listOf().optionalFieldOf("notes", List.of()).forGetter(p -> List.copyOf(p.notes))).apply(i, Purse::new));

	/** 거래 기록 한 줄. when 은 밀리초. */
	public record Note(long when, String with, String gave, String got) {
		static final Codec<Note> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("when").forGetter(Note::when), Codec.STRING.fieldOf("with").forGetter(Note::with),
			Codec.STRING.fieldOf("gave").forGetter(Note::gave), Codec.STRING.fieldOf("got").forGetter(Note::got)).apply(i, Note::new));
	}

	public static final int NOTES = 30;
	/** 거래 기록. 새것이 앞에 온다. */
	public final List<Note> notes = new ArrayList<>();
	public long money;
	public final Set<Ride> rides = EnumSet.noneOf(Ride.class);
	/** 부르면 오는 탈것. */
	public Ride last;
	public final Map<Market.Good, Integer> goods = new EnumMap<>(Market.Good.class);
	/** 진열된 장비, 팔린 자리(비트), 다음에 새로 들어오는 때(게임 시간). */
	public final List<Gear> shelf = new ArrayList<>();
	public int sold;
	public long restock;

	public Purse() {
	}

	private Purse(long money, List<String> rides, String last, Map<String, Integer> goods, List<Gear> shelf, int sold, long restock, List<Note> notes) {
		this.notes.addAll(notes);
		this.money = money;
		rides.forEach(n -> Arrays.stream(Ride.values()).filter(r -> r.name().equals(n)).forEach(this.rides::add));
		this.last = Arrays.stream(Ride.values()).filter(r -> r.name().equals(last)).findFirst().orElse(null);
		goods.forEach((n, c) -> Arrays.stream(Market.Good.values()).filter(g -> g.name().equals(n)).forEach(g -> this.goods.put(g, c)));
		this.shelf.addAll(shelf);
		this.sold = sold;
		this.restock = restock;
	}

	public void note(Note n) {
		notes.addFirst(n);
		while (notes.size() > NOTES) {
			notes.removeLast();
		}
	}

	public void own(Ride r) {
		rides.add(r);
		last = r;
	}

	public int count(Market.Good g) {
		return goods.getOrDefault(g, 0);
	}

	public boolean sold(int i) {
		return (sold & 1 << i) != 0;
	}

	/** 이 물건을 지금 몇 개까지 살 수 있는가. */
	public int room(Market.Good g) {
		long can = money / g.price;
		return (int) Math.min(g.carried() ? g.most - count(g) : 20, can);
	}

	/** 진열된 장비를 산다. 못 사면 null. */
	public Gear buy(int i, Loadout to) {
		if (i < 0 || i >= shelf.size() || sold(i) || to.bag.size() >= Loadout.BAG) {
			return null;
		}
		Gear g = shelf.get(i);
		if (money < Market.price(g)) {
			return null;
		}
		money -= Market.price(g);
		sold |= 1 << i;
		return new Gear(to.nextId++, g.slot(), g.gun(), g.level(), g.grade(), g.roll(), g.lines(), g.unique(), 0, false);
	}

	public boolean buy(Market.Good g, int n, Loadout to) {
		if (n < 1 || n > room(g)) {
			return false;
		}
		money -= (long) g.price * n;
		if (g.carried()) {
			goods.merge(g, n, Integer::sum);
		} else {
			to.shards += g.pack * n;
		}
		return true;
	}

	public boolean buy(Ride r) {
		if (rides.contains(r) || money < Market.price(r)) {
			return false;
		}
		money -= Market.price(r);
		own(r);
		return true;
	}

	/** 가방의 장비를 판다. 잠근 것과 낀 것은 팔리지 않는다. */
	public boolean sell(int id, Loadout from) {
		Gear g = from.bag.stream().filter(x -> x.id() == id && !x.locked()).findFirst().orElse(null);
		if (g == null) {
			return false;
		}
		from.bag.remove(g);
		money += Market.resale(g);
		return true;
	}
}
