package kr.rift.mob;

/** 몬스터 판정 규칙. 마인크래프트에 의존하지 않아 그대로 단위 시험한다. */
public final class MobRules {
	/** 몸이 yaw 를 볼 때 (dx, dz) 방향과의 각. 0~180. */
	public static float angle(float yaw, double dx, double dz) {
		double want = Math.toDegrees(Math.atan2(dz, dx)) - 90, d = Math.abs(want - yaw) % 360;
		return (float) (d > 180 ? 360 - d : d);
	}

	/** 방벽 거인: 방패를 든 정면은 거의 막히고, 등의 핵은 두 배로 아프다. */
	public static float bulwark(float angle, boolean guarding) {
		return angle > 120 ? 2 : angle < 75 && guarding ? 0.25F : 1;
	}

	/** 교차로의 거인: 2페이즈에는 드러난 가슴 핵이 약점이다. */
	public static float colossus(float angle, int phase) {
		return phase == 2 && angle < 60 ? 1.35F : 1;
	}

	/** 퍼지는 고리가 이번 틱에 지나간 거리인가. */
	public static boolean ringHits(double dist, double before, double now) {
		return dist > before && dist <= now;
	}

	/** 점 p 와 선분 a-b 사이 거리의 제곱. */
	public static double lineDistanceSqr(double px, double py, double pz, double ax, double ay, double az, double bx, double by, double bz) {
		double dx = bx - ax, dy = by - ay, dz = bz - az, len = dx * dx + dy * dy + dz * dz;
		double t = len == 0 ? 0 : Math.clamp(((px - ax) * dx + (py - ay) * dy + (pz - az) * dz) / len, 0, 1);
		double x = ax + dx * t - px, y = ay + dy * t - py, z = az + dz * t - pz;
		return x * x + y * y + z * z;
	}

	private MobRules() {
	}
}
