package kr.rift.world;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 시간 안에 챙겨 나오는 곳 하나. 마지막 출구는 그곳에서 할 일을 마쳐야 열린다:
 * boss 가 있으면 쓰러뜨리고, 없으면 breakers 를 모두 켠다.
 */
public record Site(String id, String ko, AABB inside, Vec3 door, Vec3 start, float startYaw, Vec3 mouth, float mouthYaw, String boss, Vec3 arena, List<Exit> exits, List<Box> boxes, List<Lair> lairs, List<Breaker> breakers) {
	/** 나가는 곳. at 은 서 있어야 하는 자리, out 은 길 위에서 나타나는 자리와 보는 방향, seal 은 막아 두는 블록 자리. */
	public record Exit(String name, AABB zone, Vec3 at, Vec3 out, float yaw, BlockPos seal, String shut, String open, Direction facing) {
	}

	/** 뒤질 수 있는 상자. tier 가 높을수록 좋은 것이 나온다. */
	public record Box(BlockPos pos, String kind, Direction facing, int tier) {
	}

	/** 몬스터가 숨어 있는 자리. 사람이 다가오면 나온다. */
	public record Lair(Vec3 at, String... mobs) {
	}

	/** 켜야 하는 배전반. 켜면 소리를 듣고 mobs 가 from 에서 나온다. */
	public record Breaker(BlockPos pos, Direction facing, Vec3 from, String... mobs) {
	}

	/** 서로를 부르는 초기화가 엇갈리지 않게 처음 쓸 때 모은다. */
	private static final class All {
		static final List<Site> LIST = List.of(Ruin.SITE, Mall.SITE, Tunnel.SITE, Sky.SITE, Park.SITE);
	}

	public static List<Site> all() {
		return All.LIST;
	}

	/** 이 자리를 품은 곳. 밖이면 null. */
	public static Site at(Vec3 p) {
		for (Site s : all()) {
			if (s.holds(p)) {
				return s;
			}
		}
		return null;
	}

	/** 안에 있는가. 백화점 행사장은 지붕보다 높이 솟아 있다. */
	public boolean holds(Vec3 p) {
		return inside.contains(p) || this == Mall.SITE && Mall.HALL.contains(p);
	}

	/** 아직 들어간 것으로 치지 않는 안쪽: 폐역 셔터 바깥 계단. */
	public boolean porch(Vec3 p) {
		return this == Ruin.SITE && p.x < 322.5 && p.y > 57;
	}

	/** 배전반을 모두 올렸을 때 불이 들어오는 곳과, 그곳에서 마지막 출구를 여는 까닭. */
	public String hall() {
		return this == Mall.SITE ? "4층 행사장" : "관람차 앞 광장";
	}

	public String why() {
		return this == Mall.SITE ? "화물 승강기 열쇠를 가진 것이 거기 있습니다" : "직원 통로를 막고 있는 것이 거기 있습니다";
	}

	public int index() {
		return all().indexOf(this);
	}
}
