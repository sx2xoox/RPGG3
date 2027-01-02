package kr.rift.world;

import static kr.rift.world.CityPlan.GROUND;
import static kr.rift.world.CityPlan.PX;
import static kr.rift.world.CityPlan.PZ;
import static kr.rift.world.CityPlan.hash;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/** 의뢰가 가리키는 장소. 모두 길 위라서 언제나 걸어 들어갈 수 있다. */
public final class Places {
	public record Place(String name, int x, int y, int z) {
	}

	public enum Kind {
		/** 도심과 주택가, 아파트 사이. */
		CITY,
		/** 시장 둘레의 오래된 동네. */
		ALLEY,
		/** 강변도로. */
		RIVERSIDE,
		/** 공단. */
		PLANT
	}

	private static final String[] TOWNS = {"화양동", "송정동", "자양동", "구의동", "능동", "군자동", "중곡동", "행당동", "마장동", "사근동", "용답동", "답십리동", "장안동", "전농동", "휘경동", "이문동", "회기동", "청량리동", "제기동",
		"용두동", "신설동", "숭인동", "창신동", "이화동", "혜화동", "명륜동", "동소문동", "삼선동", "보문동", "안암동", "종암동", "월곡동", "길음동", "정릉동", "돈암동", "성북동", "금호동", "옥수동", "응봉동", "신당동", "약수동", "장충동", "필동", "충무로", "인현동", "예관동", "묵정동", "쌍림동", "광희동"};

	/** 교차로 (i, j) 의 이름. 같은 이름은 한 동네 안에서만 되풀이된다. */
	private static String name(int i, int j) {
		int a = Math.clamp((i - Zones.I0) / 11, 0, 6), b = Math.clamp((j - Zones.J0) / 12, 0, 6);
		return TOWNS[(a + b * 7) * 24 % 49] + " " + (Integer.bitCount(Zones.arms(i, j)) == 4 ? "네거리" : "삼거리");
	}

	public static Place junction(int i, int j) {
		return new Place(name(i, j), i * PX, GROUND + 1, j * PZ);
	}

	private static boolean fits(int i, int j, Kind k) {
		if (!Zones.junction(i, j)) {
			return false;
		}
		// 침식 거리는 따로 정리하는 곳이라 비켜 간다
		if (Math.hypot(i * PX - Nest.CENTER.x, j * PZ - Nest.CENTER.z) < 90) {
			return false;
		}
		Zones.Zone z = Zones.lot(i, j).zone(), y = Zones.lot(i - 1, j - 1).zone();
		return switch (k) {
			case CITY -> z == Zones.Zone.DOWNTOWN || z == Zones.Zone.APT || z == Zones.Zone.OLDTOWN;
			case ALLEY -> z == Zones.Zone.OLDTOWN && y == Zones.Zone.OLDTOWN;
			case RIVERSIDE -> j == Zones.RIVER_J0 || j == Zones.RIVER_J1 + 1;
			case PLANT -> z == Zones.Zone.INDUSTRY && y == Zones.Zone.INDUSTRY;
		};
	}

	/** (x, z) 에서 걸어갈 만한 거리의 교차로 하나. 조건에 맞는 곳이 없으면 점점 멀리서 찾는다. */
	public static Place near(double x, double z, Kind k, RandomGenerator r) {
		for (int far = 520; ; far += 400) {
			List<int[]> found = new ArrayList<>();
			for (int i = Zones.I0; i <= Zones.I1; i++) {
				for (int j = Zones.J0; j <= Zones.J1; j++) {
					double d = Math.hypot(i * PX - x, j * PZ - z);
					if (d > 150 && d < far && fits(i, j, k)) {
						found.add(new int[] {i, j});
					}
				}
			}
			if (!found.isEmpty()) {
				int[] at = found.get(r.nextInt(found.size()));
				return junction(at[0], at[1]);
			}
			if (far > 2 * Zones.LIMIT * 2) {
				return junction(0, -2);
			}
		}
	}

	/** (x, z) 에서 길을 따라 lo~hi 미터인 교차로 하나. 없으면 null. */
	public static Place between(double x, double z, int lo, int hi, RandomGenerator r) {
		List<int[]> found = new ArrayList<>();
		for (int i = Zones.I0; i <= Zones.I1; i++) {
			for (int j = Zones.J0; j <= Zones.J1; j++) {
				double d = Math.abs(i * PX - x) + Math.abs(j * PZ - z);
				if (d >= lo && d <= hi && (fits(i, j, Kind.CITY) || fits(i, j, Kind.PLANT))) {
					found.add(new int[] {i, j});
				}
			}
		}
		if (found.isEmpty()) {
			return null;
		}
		int[] at = found.get(r.nextInt(found.size()));
		return junction(at[0], at[1]);
	}

	/** 교차로에서 뻗은 길을 따라 n 자리. 길 가운데라서 차나 가로수에 막히지 않는다. */
	public static List<double[]> along(int x, int z, int n) {
		int i = Math.floorDiv(x + PX / 2, PX), j = Math.floorDiv(z + PZ / 2, PZ), arms = Zones.arms(i, j);
		List<double[]> out = new ArrayList<>();
		int[][] ways = {{1, 0, -1}, {8, 1, 0}, {2, 0, 1}, {4, -1, 0}};
		for (int k = 0; out.size() < n && k < 12; k++) {
			int[] w = ways[(k + hash(i, j, 201)) % 4];
			if ((arms & w[0]) != 0) {
				int d = 15 + k / 4 * 7 + hash(i, j + k, 202) % 5;
				out.add(new double[] {x + w[1] * d + 0.5, z + w[2] * d + 0.5});
			}
		}
		return out;
	}

	private Places() {
	}
}
