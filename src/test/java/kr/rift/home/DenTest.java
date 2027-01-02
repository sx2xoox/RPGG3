package kr.rift.home;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.HashSet;
import java.util.List;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Loadout;
import kr.rift.gear.Slot;
import kr.rift.world.Flats;
import org.junit.jupiter.api.Test;

/** 보관함에서 장비가 사라지거나 늘어나지 않는지, 집이 서로 겹치지 않는지. */
class DenTest {
	private static Gear gear(Loadout l, Slot s) {
		Gear g = new Gear(l.nextId++, s, 1, Grade.COMMON, 0.5F, List.of(), null, 0, false);
		l.bag.add(g);
		return g;
	}

	@Test
	void gearIsKept() {
		Loadout l = new Loadout();
		Den d = new Den();
		for (int i = 0; i < Loadout.BAG; i++) {
			gear(l, Slot.values()[i % 6]);
		}
		var r = new java.util.Random(4);
		for (int i = 0; i < 20000; i++) {
			int id = 1 + r.nextInt(Loadout.BAG + 3);
			switch (r.nextInt(5)) {
				case 0 -> d.store(l, id);
				case 1 -> d.take(l, id);
				case 2 -> d.show(l, id);
				case 3 -> d.hide(l, r.nextInt(8) - 1);
				default -> l.equip(id);
			}
			assertTrue(l.bag.size() <= Loadout.BAG && d.chest.size() <= d.size);
		}
		var ids = new HashSet<Integer>();
		for (var all : List.of(l.bag, d.chest, d.shown.values(), l.worn.values())) {
			all.forEach(g -> assertTrue(ids.add(g.id())));
		}
		assertEquals(Loadout.BAG, ids.size());
	}

	@Test
	void fullMeansNo() {
		Loadout l = new Loadout();
		Den d = new Den();
		for (int i = 0; i < Den.START; i++) {
			assertTrue(d.store(l, gear(l, Slot.VEST).id()));
		}
		Gear more = gear(l, Slot.CORE);
		assertFalse(d.store(l, more.id()));
		assertTrue(l.bag.contains(more));
		assertTrue(d.show(l, more.id()));
		for (int i = 0; i < Loadout.BAG; i++) {
			gear(l, Slot.RIFLE);
		}
		assertFalse(d.hide(l, Slot.CORE.ordinal()));
		assertTrue(d.shown.containsKey(Slot.CORE));
	}

	@Test
	void roundTrip() {
		Loadout l = new Loadout();
		Den d = new Den();
		d.flat = 7;
		d.wake = true;
		d.store(l, gear(l, Slot.DRONE).id());
		d.show(l, gear(l, Slot.BLADE).id());
		Den b = Den.CODEC.parse(JsonOps.INSTANCE, Den.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow()).getOrThrow();
		assertEquals(d.chest, b.chest);
		assertEquals(d.shown, b.shown);
		assertTrue(b.flat == 7 && b.wake && !b.seen && b.size == Den.START);
	}

	@Test
	void flatsApart() {
		List<Flats.Flat> all = Flats.all();
		assertTrue(all.size() >= 240, all.size() + "채");
		for (int i = 0; i < all.size(); i++) {
			assertEquals(i, Flats.at(all.get(i).entry()));
			for (int k = i + 1; k < all.size(); k++) {
				assertFalse(all.get(i).room().inflate(0.5).intersects(all.get(k).room()), all.get(i).name() + " / " + all.get(k).name());
			}
		}
		System.out.println("집 " + all.size() + "채, 첫 집 " + all.getFirst());
	}
}
