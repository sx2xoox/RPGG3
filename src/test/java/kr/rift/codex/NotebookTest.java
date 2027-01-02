package kr.rift.codex;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.JsonOps;
import java.util.Arrays;
import java.util.List;
import kr.rift.fish.Fish;
import kr.rift.gear.Edge;
import kr.rift.gear.Gun;
import kr.rift.gear.Unique;
import org.junit.jupiter.api.Test;

class NotebookTest {
	@Test
	void deedsFireOnce() {
		Notebook n = new Notebook();
		assertEquals(List.of(Deed.FIRST), n.add("kill.hound", 1));
		assertEquals(List.of(), n.add("kill.hound", 1));
		assertEquals(List.of(Deed.PACK), n.add("kill.hound", 48));
		assertEquals(List.of(Deed.HUNDRED), n.add("kill.jelly", 50).stream().filter(d -> d != Deed.LANTERN).toList());
	}

	@Test
	void rewardsArePaidOnce() {
		Notebook n = new Notebook();
		assertEquals(0, n.pay(Deed.FIRST));
		n.add("kill.sentinel", 1);
		assertEquals(List.of(Deed.FIRST), n.waiting());
		assertEquals(Deed.FIRST.won, n.pay(Deed.FIRST));
		assertEquals(0, n.pay(Deed.FIRST));
		assertTrue(n.waiting().isEmpty());
	}

	@Test
	void everythingCanBeFinished() {
		Notebook n = new Notebook();
		for (Specimen s : Specimen.values()) {
			n.add("kill." + s.mob(), 1000);
		}
		Arrays.stream(Gun.values()).forEach(g -> n.add("arm." + g.name(), 1));
		Arrays.stream(Edge.values()).forEach(g -> n.add("arm." + g.name(), 1));
		Arrays.stream(Unique.values()).forEach(g -> n.add("unique." + g.name(), 1));
		Arrays.stream(Fish.values()).forEach(g -> n.add("fish." + g.name(), 1));
		for (String site : List.of("ruin", "mall", "tunnel", "park")) {
			n.add("raid." + site, 7);
		}
		n.add("parcel", 20);
		n.add("siege", 3);
		n.add("hunt", 10);
		n.keep("size.CARP", 700);
		n.keep("size.CARP", 650);
		assertEquals(700, n.of("size.CARP"));
		assertEquals(Notebook.total(), n.found());
		assertEquals(Deed.values().length, n.done().size());
		assertTrue(n.rank() > 15, "등급 " + n.rank());
		Notebook back = Notebook.CODEC.parse(JsonOps.INSTANCE, Notebook.CODEC.encodeStart(JsonOps.INSTANCE, n).getOrThrow()).getOrThrow();
		assertEquals(n.found(), back.found());
	}
}
