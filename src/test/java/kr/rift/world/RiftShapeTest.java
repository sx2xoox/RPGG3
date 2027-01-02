package kr.rift.world;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RiftShapeTest {
	/** 균열에 떨어져도 한 칸씩 올라 어디서든 나올 수 있어야 한다. */
	@Test
	void everyPitCellHasAWayOut() {
		ArrayDeque<int[]> todo = new ArrayDeque<>();
		Set<Long> seen = new HashSet<>();
		int cells = 0;
		for (int x = 50; x < 112; x++) {
			for (int z = 55; z < 80; z++) {
				if (RiftShape.ground(x, z).dug() == 0) {
					todo.add(new int[] {x, z});
					seen.add((long) x << 32 | z);
				} else {
					cells++;
				}
			}
		}
		while (!todo.isEmpty()) {
			int[] c = todo.poll();
			int here = RiftShape.ground(c[0], c[1]).dug();
			for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int x = c[0] + d[0], z = c[1] + d[1];
				// 거꾸로 훑는다: 한 칸 깊은 이웃까지는 올라올 수 있다
				if (x >= 50 && x < 112 && z >= 55 && z < 80 && RiftShape.ground(x, z).dug() - here <= 1 && seen.add((long) x << 32 | z)) {
					todo.add(new int[] {x, z});
				}
			}
		}
		assertTrue(cells > 60, "균열이 너무 작다 " + cells);
		assertEquals(62 * 25, seen.size());
	}

	@Test
	void wallRiftOpensTowardTheRoofAndStaysInsideTheFacade() {
		assertTrue(RiftShape.wall(84)[1] > RiftShape.wall(68)[1] * 2);
		for (int y = 65; y < 87; y++) {
			double[] r = RiftShape.wall(y);
			assertTrue(r[0] - r[1] > 2 && r[0] + r[1] < 17, "y=" + y);
		}
	}

	@Test
	void packsGrowWithPlayers() {
		assertEquals(3, Nest.scaled(3, 1));
		assertEquals(4, Nest.scaled(3, 2));
		assertEquals(7, Nest.scaled(3, 4));
	}
}
