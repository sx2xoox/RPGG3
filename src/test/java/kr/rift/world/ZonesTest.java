package kr.rift.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ZonesTest {
	/** 땅을 밟는 모든 필지는 시작 지점에서 길로 이어진다. */
	@Test
	void everyLotIsReachableByRoad() {
		Set<Long> seen = new HashSet<>();
		ArrayDeque<int[]> open = new ArrayDeque<>();
		open.add(new int[] {0, 0});
		while (!open.isEmpty()) {
			int[] n = open.poll();
			int i = n[0], j = n[1];
			if (!seen.add((long) i << 32 | j & 0xffffffffL)) {
				continue;
			}
			int a = Zones.arms(i, j);
			if ((a & 1) != 0) {
				open.add(new int[] {i, j - 1 == Zones.RIVER_J1 ? Zones.RIVER_J0 : j - 1});
			}
			if ((a & 2) != 0) {
				open.add(new int[] {i, j == Zones.RIVER_J0 ? Zones.RIVER_J1 + 1 : j + 1});
			}
			if ((a & 4) != 0) {
				open.add(new int[] {i - 1, j});
			}
			if ((a & 8) != 0) {
				open.add(new int[] {i + 1, j});
			}
		}
		StringBuilder cut = new StringBuilder();
		for (int i = Zones.I0; i <= Zones.I1; i++) {
			for (int j = Zones.J0; j <= Zones.J1; j++) {
				if (!Zones.cell(i, j).open() && Zones.cell(i, j) != Zones.Zone.PORT && !seen.contains((long) Zones.lot(i, j).i() << 32 | Zones.lot(i, j).j() & 0xffffffffL)) {
					cut.append(i).append(',').append(j).append(' ');
				}
			}
		}
		assertEquals("", cut.toString(), "길이 끊긴 필지");
	}

	@Test
	void everyDistrictHasRoom() {
		Map<Zones.Zone, Integer> n = new EnumMap<>(Zones.Zone.class);
		StringBuilder map = new StringBuilder("\n");
		for (int j = Zones.J0; j <= Zones.J1; j++) {
			for (int i = Zones.I0; i <= Zones.I1; i++) {
				Zones.Zone z = Zones.lot(i, j).zone();
				n.merge(z, 1, Integer::sum);
				map.append("DoAIP~^ *".charAt(z.ordinal()));
			}
			map.append('\n');
		}
		System.out.println(map + "" + n);
		for (Zones.Zone z : Zones.Zone.values()) {
			assertTrue(n.getOrDefault(z, 0) > (z == Zones.Zone.PARK ? 5 : 80), z + " " + n);
		}
	}
}
