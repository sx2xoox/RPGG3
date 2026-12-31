package kr.rift.shop;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Loadout;
import kr.rift.gear.Loot;
import kr.rift.gear.Slot;
import kr.rift.ride.Purse;
import kr.rift.ride.Ride;
import org.junit.jupiter.api.Test;

class MarketTest {
	private static final Random R = new Random(7);

	private static Purse rich(long money) {
		Purse p = new Purse();
		p.money = money;
		p.shelf.addAll(Market.stock(3, R));
		return p;
	}

	@Test
	void shelvesHoldEveryKindAndNeverLegends() {
		for (int t = 0; t < 300; t++) {
			List<Gear> s = Market.stock(1 + t % 20, R);
			assertEquals(Market.SHELF * 2, s.size());
			assertTrue(s.stream().noneMatch(g -> g.grade() == Grade.LEGEND));
			for (int i = 0; i < s.size(); i++) assertEquals(i >= Market.SHELF, s.get(i).slot() == Slot.VEST || s.get(i).slot() == Slot.CORE);
			for (Slot k : Slot.values()) assertTrue(s.stream().filter(g -> g.slot() == k).count() >= 2, k.ko);
		}
	}

	/** 사서 되팔거나, 사서 분해해 돈을 불릴 수 없다. */
	@Test
	void noMoneyOrShardLoop() {
		int cheapest = Market.Good.SHARD_L.price / Market.Good.SHARD_L.pack;
		for (int level = 1; level < 40; level++) {
			for (Grade g : Grade.values()) {
				for (int t = 0; t < 20; t++) {
					Gear x = Loot.roll(1, level, g, R);
					assertTrue(Market.resale(x) * 4 < Market.price(x));
					// 장비를 사서 분해하는 쪽이 파편을 그냥 사는 것보다 싸지 않다
					assertTrue(Market.price(x) >= x.salvage() * cheapest, g + " " + level + " " + Market.price(x) + " " + x.salvage());
				}
			}
		}
	}

	@Test
	void buyingChecksMoneyStockAndBagRoom() {
		Purse p = rich(100_000_000);
		Loadout l = new Loadout();
		Gear g = p.buy(0, l);
		assertNotNull(g);
		assertEquals(100_000_000 - Market.price(g), p.money);
		assertNull(p.buy(0, l), "팔린 것은 다시 살 수 없다");
		assertNull(p.buy(-1, l));
		assertNull(p.buy(99, l));
		assertNotEquals(g.id(), p.buy(1, l).id());
		for (int i = 0; i < Loadout.BAG; i++) l.bag.add(Loot.roll(l.nextId++, 1, Grade.COMMON, R));
		assertNull(p.buy(2, l), "가방이 가득 차면 살 수 없다");
		assertNull(rich(100).buy(0, new Loadout()));
	}

	@Test
	void goodsStopAtTheirLimitAndCannotBeBoughtInReverse() {
		Purse p = rich(100_000_000);
		Loadout l = new Loadout();
		assertFalse(p.buy(Market.Good.KIT, 0, l));
		assertFalse(p.buy(Market.Good.KIT, -5, l));
		assertFalse(p.buy(Market.Good.KIT, 11, l));
		assertTrue(p.buy(Market.Good.KIT, 10, l));
		assertFalse(p.buy(Market.Good.KIT, 1, l));
		assertFalse(p.buy(Market.Good.SHARD_S, Integer.MAX_VALUE, l));
		assertTrue(p.buy(Market.Good.SHARD_M, 2, l));
		assertEquals(100, l.shards);
		assertEquals(100_000_000L - 180_000 - 1_520_000, p.money);
	}

	@Test
	void lockedAndWornGearIsNotForSale() {
		Purse p = new Purse();
		Loadout l = new Loadout();
		Gear a = Loot.roll(1, 1, Grade.RARE, R), b = Loot.roll(2, 1, Grade.RARE, R).with(0, true), c = Loot.roll(3, 1, Grade.EPIC, R);
		l.bag.addAll(List.of(a, b, c));
		l.equip(3);
		assertFalse(p.sell(2, l));
		assertFalse(p.sell(3, l));
		assertTrue(p.sell(1, l));
		assertFalse(p.sell(1, l));
		assertEquals(Market.resale(a), p.money);
	}

	@Test
	void ridesAreBoughtOnce() {
		Purse p = rich(4_000_000);
		assertFalse(p.buy(Ride.SUV));
		assertTrue(p.buy(Ride.SEDAN));
		assertFalse(p.buy(Ride.SEDAN));
		assertEquals(400_000, p.money);
		assertEquals(Ride.SEDAN, p.last);
	}
}
