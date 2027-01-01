package kr.rift.fish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class AnglerTest {
	/** 입질까지 기다렸다가 받아친다. */
	private static Angler hook(Random r, Fish want) {
		Angler a = new Angler(r);
		a.cast();
		while (a.state != Angler.State.BITE) {
			a.tick(0);
		}
		assertEquals(Angler.Event.HOOKED, a.press(false));
		a.fish = want;
		a.cm = (want.lo + want.hi) / 2F;
		return a;
	}

	/** 사람처럼: 팽팽하면 놓고 느슨하면 감는다. lag 틱 늦게 알아챈다. */
	private static Angler.Event play(Angler a, int lag, int[] time) {
		boolean[] late = new boolean[lag + 1];
		boolean pull = true;
		for (int t = 0; t < 20 * 120; t++) {
			pull = a.surge > 0 ? a.tension < 45 : pull ? a.tension < 72 : a.tension < 40;
			late[t % (lag + 1)] = pull;
			a.pull = late[(t + 1) % (lag + 1)];
			Angler.Event e = a.tick(0);
			time[0] = t;
			if (e != Angler.Event.NONE) {
				return e;
			}
		}
		return Angler.Event.NONE;
	}

	@Test
	void holdingForeverSnapsAnythingStrong() {
		for (Fish f : new Fish[] {Fish.CARP, Fish.PERCH, Fish.GLOW, Fish.GIANT}) {
			Angler a = hook(new Random(4), f);
			a.pull = true;
			Angler.Event e = Angler.Event.NONE;
			for (int t = 0; t < 400 && e == Angler.Event.NONE; t++) {
				e = a.tick(0);
			}
			assertEquals(Angler.Event.SNAPPED, e, f.ko);
		}
	}

	@Test
	void lettingGoLosesIt() {
		Angler a = hook(new Random(4), Fish.CARP);
		a.pull = false;
		Angler.Event e = Angler.Event.NONE;
		for (int t = 0; t < 400 && e == Angler.Event.NONE; t++) {
			e = a.tick(0);
		}
		assertEquals(Angler.Event.ESCAPED, e);
	}

	@Test
	void attentivePlayerLandsMost() {
		for (Fish f : Fish.values()) {
			int won = 0, sum = 0;
			for (int i = 0; i < 300; i++) {
				int[] time = new int[1];
				if (play(hook(new Random(i), f), 6, time) == Angler.Event.LANDED) {
					won++;
					sum += time[0];
				}
			}
			float sec = sum / 20F / Math.max(1, won);
			System.out.printf("%s 성공 %d%% 평균 %.1f초%n", f.ko, won / 3, sec);
			assertTrue(won > (f.grade.ordinal() >= 3 ? 150 : 240), f.ko + " " + won);
			assertTrue(sec < (f == Fish.GIANT ? 60 : 45), f.ko + " " + sec);
		}
	}

	@Test
	void spareRigSavesTheLine() {
		Angler a = hook(new Random(2), Fish.GIANT);
		a.pull = true;
		Angler.Event e = Angler.Event.NONE;
		while (e == Angler.Event.NONE) {
			e = a.tick(1);
		}
		assertEquals(Angler.Event.SAVED, e);
		assertEquals(Angler.State.FIGHT, a.state);
	}

	/** 낚시는 쉬엄쉬엄 버는 일이다. 거리 정리(한 번에 약 40만 원, 10분쯤)보다 덜 벌어야 한다. 던지고 기다리고 싸우고 놓치는 시간까지 센다. */
	@Test
	void incomeStaysBelowFighting() {
		for (boolean night : new boolean[] {false, true}) {
			Random r = new Random(7);
			double won = 0, ticks = 0;
			int landed = 0;
			for (int i = 0; i < 6000; i++) {
				Angler a = new Angler(r);
				a.cast();
				ticks += 40;          // 건진 것을 보고 다시 던지기까지
				while (a.state != Angler.State.BITE) {
					a.tick(0);
					ticks++;
				}
				ticks += 8;
				a.press(night);
				Fish f = a.fish;
				float cm = a.cm;
				int[] time = new int[1];
				if (play(a, 6, time) == Angler.Event.LANDED) {
					won += f.price(cm);
					landed++;
				}
				ticks += time[0];
			}
			double minute = won / (ticks / 1200);
			System.out.printf("%s 한 마리 %.0f원, 마리당 %.1f초, 1분에 %.0f원%n", night ? "밤" : "낮", won / landed, ticks / 20 / landed, minute);
			assertTrue(minute > 15_000 && minute < 40_000, "분당 " + minute);
		}
	}

	@Test
	void baitKeepsJunkAway() {
		Random r = new Random(1);
		for (int i = 0; i < 5000; i++) {
			assertTrue(!Fish.roll(r, i % 2 == 0, true, false).junk());
		}
	}
}
