package kr.rift.world;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MetroTest {
	/** 역마다 양쪽 보도가 있고, 단지 진입로나 시장 어귀를 막지 않는다. */
	@Test
	void everyGateIsWhereTheEntranceIsBuilt() {
		assertEquals(Metro.LINES.stream().mapToInt(l -> l.stops.size() * 2).sum(), Subway.gates().size());
		for (Subway.Gate g : Subway.gates()) {
			assertTrue(Subway.entrance((int) Math.floor(g.x()), (int) Math.floor(g.z())), g.toString());
		}
	}

	@Test
	void everyExitStandsOnASidewalk() {
		for (Metro.Line l : Metro.LINES) {
			for (int k = 0; k < l.stops.size(); k++) {
				Metro.Stop s = l.stops.get(k);
				assertTrue(l.ew ? Zones.ew(s.cell(), 0) : Zones.ns(0, s.cell()), s + " 위에 길이 없다");
				for (int side = -1; side <= 1; side += 2) {
					int e = Subway.end(l, k, side), n = 0;
					for (int t = 9; t <= 17; t++) {
						int a = (int) s.at() + (e < 0 ? -t - 1 : t), x = (int) l.x(a, side > 0 ? 5 : -6), z = (int) l.z(a, side > 0 ? 5 : -6);
						assertTrue(Subway.entrance(x, z), s + " " + side + " " + t);
						if (l.ew) {
							assertFalse(Apartments.gateNear(x, s.cell(), 0), s + " 단지 진입로를 막는다");
						} else {
							int in = Math.floorMod(z, CityPlan.PZ);
							assertFalse(in >= 24 && in <= 39 && (Oldtown.isMarket(-1, s.cell()) && side < 0 || Oldtown.isMarket(0, s.cell()) && side > 0), s + " 시장 어귀를 막는다");
						}
						n++;
					}
					assertEquals(9, n);
				}
			}
		}
	}

	/** 열차는 끊기거나 튀지 않고, 모든 역에 서며, 같은 선로의 앞차와 부딪히지 않는다. */
	@Test
	void trainsRunSmoothlyAndStopEverywhere() {
		for (Metro.Line l : Metro.LINES) {
			for (int dir = -1; dir <= 1; dir += 2) {
				long base = 1_000_000;
				long n = Metro.range(l, dir, base)[1] + 1;
				Set<Integer> seen = new HashSet<>();
				Metro.Train last = null;
				for (double t = base; t < base + 20000; t += 0.5) {
					Metro.Train now = Metro.train(l, dir, n, t), ahead = Metro.train(l, dir, n - 1, t);
					if (now == null) {
						if (last != null) {
							break;
						}
						continue;
					}
					if (last != null) {
						double step = (now.at() - last.at()) * dir;
						assertTrue(step >= -1e-9 && step <= Metro.TOP / 2 + 0.02, "튐 " + step);
						assertTrue(Math.abs(now.speed() - last.speed()) < 0.05, "급정거");
					}
					if (ahead != null) {
						assertTrue((ahead.at() - now.at()) * dir > Metro.CAR * Metro.CARS + 5, "앞차와 겹침");
					}
					if (now.open()) {
						seen.add(now.stop());
						assertEquals(l.stops.get(now.stop()).at(), now.at(), 1e-9);
						assertEquals(n, Metro.standing(l, dir, now.stop(), t));
						assertTrue(Metro.open(l.x(now.at(), l.side(dir) * 4.5), l.z(now.at(), l.side(dir) * 4.5), l.floor + 2, t) > 0.6);
					}
					last = now;
				}
				assertEquals(l.stops.size(), seen.size());
			}
		}
	}

	@Test
	void waitCountsDownToTheNextTrain() {
		for (Metro.Line l : Metro.LINES) {
			for (int k = 0; k < l.stops.size(); k++) {
				for (int t = 50_000; t < 50_000 + Metro.HEADWAY; t += 7) {
					double w = Metro.wait(l, 1, k, t);
					assertTrue(w >= 0 && w <= Metro.HEADWAY);
					if (w > 0) {
						assertEquals(0, Metro.since(l, 1, k, t + w) % Metro.HEADWAY, 1e-6);
					}
				}
			}
		}
	}

	/** 두 노선의 터널과 역은 서로 뚫지 않는다. */
	@Test
	void linesPassAtDifferentDepths() {
		Metro.Line a = Metro.LINES.get(0), b = Metro.LINES.get(1);
		assertTrue(a.floor - 2 > b.floor + 6);
		assertNull(Metro.line(36, 65, 0));
		assertEquals(a, Metro.line(36, 51, 7));
	}
}
