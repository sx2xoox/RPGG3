package kr.rift.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Loadout;
import kr.rift.gear.Loot;
import kr.rift.gear.Slot;
import kr.rift.ride.Purse;
import kr.rift.shop.Market;
import org.junit.jupiter.api.Test;

class SideTest {
	private static Loadout kit(int n, long seed) {
		Loadout l = new Loadout();
		Random r = new Random(seed);
		for (int i = 0; i < n; i++) {
			l.bag.add(Loot.roll(l.nextId++, Slot.values()[i % 6], 3, Grade.RARE, r));
		}
		l.shards = 500;
		return l;
	}

	private static Purse purse(long won) {
		Purse p = new Purse();
		p.money = won;
		p.goods.put(Market.Good.KIT, 5);
		return p;
	}

	/** 번호를 뺀 내용. 번호는 사람마다 새로 매기므로 견줄 때 뺀다. */
	private static String body(Gear g) {
		return g.as(0).toString();
	}

	@Test
	void everythingMovesOnceAndNothingIsMadeOrLost() {
		Loadout a = kit(4, 1), b = kit(3, 2);
		Purse pa = purse(1000), pb = purse(300);
		var before = java.util.stream.Stream.concat(a.bag.stream(), b.bag.stream()).map(SideTest::body).sorted().toList();
		Side sa = new Side(), sb = new Side();
		assertTrue(sa.toggle(1, a) && sa.toggle(3, a) && sa.won(700, pa) && sa.put(Market.Good.KIT, 2, pa));
		assertTrue(sb.toggle(1, b) && sb.shards(120, b));
		assertNull(Side.swap(sa, a, pa, sb, b, pb));
		assertEquals(before, java.util.stream.Stream.concat(a.bag.stream(), b.bag.stream()).map(SideTest::body).sorted().toList());
		assertEquals(3, a.bag.size());
		assertEquals(4, b.bag.size());
		assertEquals(300, pa.money);
		assertEquals(1000, pb.money);
		assertEquals(620, a.shards);
		assertEquals(380, b.shards);
		assertEquals(3, pa.count(Market.Good.KIT));
		assertEquals(7, pb.count(Market.Good.KIT));
		for (Loadout l : new Loadout[] {a, b}) {
			var ids = l.bag.stream().map(Gear::id).collect(Collectors.toSet());
			assertEquals(l.bag.size(), ids.size());
			assertTrue(ids.stream().allMatch(i -> i < l.nextId));
		}
	}

	@Test
	void nothingMovesWhenSomethingWasSpentMeanwhile() {
		Loadout a = kit(2, 1), b = kit(2, 2);
		Purse pa = purse(1000), pb = purse(0);
		Side sa = new Side(), sb = new Side();
		sa.toggle(1, a);
		sa.won(1000, pa);
		pa.money = 999;
		assertNotNull(Side.swap(sa, a, pa, sb, b, pb));
		pa.money = 1000;
		a.salvage(1);
		assertNotNull(Side.swap(sa, a, pa, sb, b, pb));
		assertEquals(2, b.bag.size());
		assertEquals(0, pb.money);
		sa = new Side();
		sa.toggle(2, a);
		a.lock(2);
		assertNotNull(Side.swap(sa, a, pa, sb, b, pb));
	}

	@Test
	void fullBagsMayStillTradeOneForOne() {
		Loadout a = kit(Loadout.BAG, 1), b = kit(Loadout.BAG, 2);
		Purse pa = purse(0), pb = purse(0);
		Side sa = new Side(), sb = new Side();
		sa.toggle(1, a);
		assertNotNull(Side.swap(sa, a, pa, sb, b, pb));
		sb.toggle(1, b);
		assertNull(Side.swap(sa, a, pa, sb, b, pb));
		assertEquals(Loadout.BAG, a.bag.size());
		assertEquals(Loadout.BAG, b.bag.size());
	}

	@Test
	void offersAreHeldToWhatOneHas() {
		Loadout a = kit(8, 1);
		Purse p = purse(50);
		Side s = new Side();
		s.won(Long.MAX_VALUE, p);
		assertEquals(50, s.won);
		s.won(-5, p);
		assertEquals(0, s.won);
		s.shards(9999, a);
		assertEquals(500, s.shards);
		s.put(Market.Good.KIT, 99, p);
		assertEquals(5, s.goods.get(Market.Good.KIT));
		assertFalse(s.put(Market.Good.SHARD_L, 3, p));
		for (int i = 1; i <= 8; i++) {
			s.toggle(i, a);
		}
		assertEquals(Side.SLOTS, s.used());
		assertFalse(s.toggle(77, a));
		assertEquals(new HashSet<>(s.gear).size(), s.gear.size());
	}

	@Test
	void bazaarPaysTheSellerLessTheFee() {
		Bazaar b = new Bazaar();
		UUID seller = UUID.randomUUID(), buyer = UUID.randomUUID();
		Loadout s = kit(Bazaar.MOST + 2, 1), l = kit(1, 2);
		Purse p = purse(100_000_000);
		long price = Market.price(s.bag.getFirst());
		assertNotNull(b.put(seller, "가", s, 1, 1));
		for (int i = 1; i <= Bazaar.MOST; i++) {
			assertNull(b.put(seller, "가", s, i, price));
		}
		assertNotNull(b.put(seller, "가", s, Bazaar.MOST + 1, price));
		assertEquals(2, s.bag.size());
		int id = b.stalls.getFirst().id();
		assertNull(b.take(buyer, l, p, id));
		assertNotNull(b.take(buyer, l, p, id));
		assertEquals(100_000_000 - price, p.money);
		assertEquals(price * 95 / 100, b.due.get(seller), 1);
		assertEquals(2, l.bag.size());
		// 내건 사람이 거두면 돈이 오가지 않는다
		assertNull(b.take(seller, s, purse(0), b.stalls.getFirst().id()));
		assertEquals(3, s.bag.size());
	}

	@Test
	void crewsHoldFourAndPassTheLead() {
		UUID[] u = java.util.stream.Stream.generate(UUID::randomUUID).limit(5).toArray(UUID[]::new);
		Crew c = new Crew(u[0]);
		assertTrue(c.join(u[1]) && c.join(u[2]) && c.join(u[3]));
		assertFalse(c.join(u[4]) || c.join(u[1]));
		assertTrue(c.kick(u[0], u[2]));
		assertFalse(c.kick(u[1], u[2]) || c.kick(u[0], u[0]) || c.kick(u[0], u[4]));
		assertFalse(c.leave(u[0]));
		assertEquals(u[1], c.leader());
		assertFalse(c.leave(u[2]));
		assertTrue(c.leave(u[3]));
	}
}
