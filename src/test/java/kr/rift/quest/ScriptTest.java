package kr.rift.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import kr.rift.world.Places;
import org.junit.jupiter.api.Test;

class ScriptTest {
	/** 이야기는 앞 이야기를 차례로 끝내면 하나도 빠짐없이 열린다. */
	@Test
	void everyStoryOpens() {
		Set<String> done = new HashSet<>();
		boolean more = true;
		while (more) {
			more = false;
			for (Chapter c : Script.all()) {
				if (!c.errand() && !done.contains(c.id()) && done.containsAll(c.after())) {
					more = done.add(c.id());
				}
			}
		}
		assertEquals(Script.all().stream().filter(c -> !c.errand()).count(), done.size());
		for (Contact c : Contact.values()) {
			long errands = Script.all().stream().filter(s -> s.from() == c && s.errand()).count();
			assertTrue(c == Contact.UNKNOWN || errands >= 2, c + " 의 부탁이 번갈아 올 만큼 있다");
		}
	}

	/** 처음 시작한 사람에게는 상황실의 첫 순찰만 온다. */
	@Test
	void newcomersHearFromHeadquartersOnly() {
		assertEquals(List.of("hq1"), Script.all().stream().filter(c -> !c.errand() && c.after().isEmpty()).map(Chapter::id).toList());
	}

	/** 되풀이되는 부탁은 어디서 받아도 갈 곳이 나오고, 살필 자리가 모자라지 않는다. */
	@Test
	void errandsFindRealPlaces() {
		Random r = new Random(3);
		for (Chapter c : Script.all()) {
			for (int n = 0; n < 60; n++) {
				double x = r.nextInt(3600) - 1800, z = r.nextInt(3600) - 1800;
				Places.Place p = c.fixed() != null ? c.fixed() : Places.near(x, z, c.kind(), r);
				Mission m = c.mission(p);
				assertFalse(m.title().contains("{"), m.title());
				assertEquals(Goal.Type.TALK, m.goals().getLast().type(), c.id());
				for (Goal g : m.goals()) {
					if (g.type() == Goal.Type.SCAN) {
						assertEquals(g.count(), g.points().size(), c.id() + " " + p);
						assertTrue(g.points().stream().distinct().count() == g.count());
					}
				}
			}
		}
	}

	/** 화면 글꼴에 있는 글자만 쓰고, 한 문장이 말풍선에서 너무 길어지지 않는다. */
	@Test
	void textFitsTheScreen() {
		var euc = Charset.forName("EUC-KR").newEncoder();
		for (Chapter c : Script.all()) {
			List<String> all = new ArrayList<>(c.lines());
			all.addAll(c.accepted());
			all.addAll(c.thanks());
			all.add(c.accept());
			for (List<Chapter.Talk> t : List.of(c.questions(), c.reports())) {
				t.forEach(k -> {
					all.add(k.me());
					all.addAll(k.them());
				});
			}
			for (String s : all) {
				assertTrue(euc.canEncode(s), s);
				assertTrue(s.length() <= 90, s);
			}
			assertTrue(c.questions().size() <= 2 && c.reports().size() <= 3, c.id() + " 의 답장이 세 줄을 넘는다");
			assertFalse(c.errand() && c.questions().size() > 1, c.id());
			assertFalse(c.reports().isEmpty(), c.id());
		}
	}

	@Test
	void particles() {
		assertTrue(Script.endsClosed("시장 입구 앞"));
		assertFalse(Script.endsClosed("시장 뒷길"));
		assertFalse(Script.endsClosed("화양동 네거리"));
	}
}
