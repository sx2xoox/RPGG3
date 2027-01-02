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

	/** 선로지네: 머리 장갑은 절반만 들어가고, 물려고 몸을 세우면 드러난 배가 약하다. */
	public static float crawler(float angle, boolean reared) {
		return angle < 50 ? reared ? 1.7F : 0.5F : 1;
	}

	/** 떠돌이 변전기: 고리가 돌 때는 덜 들어가고, 방전한 뒤에는 심이 드러난다. */
	public static float dynamo(boolean open) {
		return open ? 1.7F : 0.7F;
	}

	/** 장갑 굴착기: 삽날은 거의 막고 배기관은 두 배. 벽에 박아 멈추면 어디든 잘 들어간다. */
	public static float dozer(float angle, boolean stunned) {
		return angle > 120 ? 2 : stunned ? 1.4F : angle < 60 ? 0.2F : 0.85F;
	}

	/** 막차: 등의 배기구와 등뼈, 불을 뿜는 입, 벽에 박고 비틀거릴 때. */
	public static float lastTrain(float angle, boolean mouth, boolean stagger) {
		return angle < 45 && mouth ? 1.8F : angle > 120 ? 1.5F : stagger ? 1.4F : 1;
	}

	/** 좌초선: 등의 결정은 늘 약하고, 화로가 열린 동안에는 가슴이 가장 약하다. */
	public static float wreck(float angle, boolean core, boolean stagger) {
		return angle < 60 && core ? 1.8F : angle > 125 ? 1.45F : stagger ? 1.4F : 1;
	}

	/** 바위거인: 바위는 덜 들어가고, 가슴의 핵이 열린 동안에는 크게 들어간다. */
	public static float titan(boolean open) {
		return open ? 1.7F : 0.75F;
	}

	/** 지배인: 팔을 든 동안 드러난 가슴의 화로와, 늘 달아올라 있는 등뼈. */
	public static float manager(float angle, boolean open, boolean stagger) {
		return angle < 75 && open ? 1.8F : stagger ? 1.5F : angle > 130 ? 1.4F : 1;
	}

	/** 군주: 갑주가 열 가운데 넷을 막는다. 태양이 열린 동안 앞에서 쏘면 크게 들어간다. */
	public static float archon(float angle, boolean open, boolean stagger) {
		return angle < 80 && open ? 1.8F : stagger ? 1.5F : 0.6F;
	}

	/** 정예 사냥개: 덮친 뒤 벌어진 가슴 화로. */
	public static float alpha(float angle, boolean open) {
		return open && angle < 100 ? 1.7F : 0.85F;
	}

	/** 정예 가로등: 등롱이 켜진 동안. */
	public static float lamppost(boolean open) {
		return open ? 1.6F : 0.8F;
	}

	/** 정예 거인: 벌어진 가슴의 금과, 늘 달아올라 있는 등. */
	public static float golem(float angle, boolean open) {
		return open && angle < 80 ? 1.7F : angle > 130 ? 1.35F : 0.7F;
	}

	/** 매표원: 가슴의 창살 안 화로와, 관람차가 도는 동안의 등. */
	public static float teller(float angle, boolean open, boolean spin, boolean stagger) {
		return angle < 75 && open ? 1.8F : angle > 120 && spin ? 1.7F : stagger ? 1.5F : 0.9F;
	}

	/** before 에서 now 로 도는 사슬이 이번 틱에 지나간 각인가. 어느 쪽으로 돌아도 된다. */
	public static boolean swept(float angle, float before, float now) {
		return now > before ? angle > before && angle <= now : angle < before && angle >= now;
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
