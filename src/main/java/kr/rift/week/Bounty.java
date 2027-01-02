package kr.rift.week;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import kr.rift.craft.Mat;

/** 한 주짜리 의뢰. keys 로 시작하는 기록을 더한 값이 goal 에 닿으면 마친다. kinds 면 종류를 센다. */
public enum Bounty {
	BIG(Group.HEAVY, "큰 것부터", "보스를 3마리 쓰러뜨린다", 4, false, 3, 1_200_000, Mat.CRYSTAL, 4, "boss"),
	ALLEY(Group.HEAVY, "골목의 정예", "정예 변이를 4마리 쓰러뜨린다", 4, false, 4, 1_000_000, Mat.CRYSTAL, 3, "hunt"),
	ONCALL(Group.HEAVY, "경보 당번", "도시 침식 경보를 2번 막아 낸다", 4, false, 2, 1_100_000, Mat.CRYSTAL, 3, "siege"),
	SWEEP(Group.SWEEP, "구역 청소", "침식체를 120마리 쓰러뜨린다", 3, false, 120, 600_000, null, 120, "kill."),
	STRAYS(Group.SWEEP, "들개 신고", "결정 사냥개를 50마리 쓰러뜨린다", 2, false, 50, 450_000, null, 80, "kill.hound"),
	LAMPS(Group.SWEEP, "가로등 점검", "떠도는 가로등을 25개 끈다", 3, false, 25, 500_000, null, 90, "kill.sentinel"),
	HEAVY(Group.SWEEP, "중장비 반납", "방벽 거인과 장갑 굴착기를 합쳐 14대 멈춘다", 3, false, 14, 600_000, null, 110, "kill.bulwark", "kill.dozer"),
	LATE(Group.DEEP, "막차 전에", "던전에서 5번 살아 나온다", 5, false, 5, 1_500_000, Mat.CIRCUIT, 6, "raid."),
	EXITS(Group.DEEP, "서로 다른 출구", "서로 다른 던전 3곳에서 살아 나온다", 5, true, 3, 1_500_000, Mat.CIRCUIT, 6, "raid."),
	PROMPT(Group.DEEP, "시간 엄수", "3분 넘게 남기고 던전에서 3번 나온다", 5, false, 3, 1_600_000, Mat.CRYSTAL, 3, "early"),
	DOORSTEP(Group.DAILY, "문 앞 배송", "배달을 10번 마친다", 1, false, 10, 500_000, Mat.ALLOY, 8, "parcel"),
	RIVERSIDE(Group.DAILY, "강변의 주말", "한강에서 12번 낚는다", 1, false, 12, 400_000, Mat.ALLOY, 6, "fish."),
	BENCH(Group.DAILY, "공방 출근", "공방에서 6번 만든다", 2, false, 6, 450_000, Mat.CIRCUIT, 3, "craft");

	/** 한 주에 갈래마다 하나씩 걸린다. */
	public enum Group {
		HEAVY(0xFF4FC4D6), SWEEP(0xFF9A7BE0), DEEP(0xFFE5A344), DAILY(0xFF4DB98A);

		public final int color;

		Group(int color) {
			this.color = color;
		}
	}

	public final Group group;
	public final String ko, text;
	public final boolean kinds;
	public final int level, goal, won, count;
	/** 함께 주는 재료. 없으면 파편이다. */
	public final Mat mat;
	private final String[] keys;

	Bounty(Group group, String ko, String text, int level, boolean kinds, int goal, int won, Mat mat, int count, String... keys) {
		this.group = group;
		this.ko = ko;
		this.text = text;
		this.level = level;
		this.kinds = kinds;
		this.goal = goal;
		this.won = won;
		this.mat = mat;
		this.count = count;
		this.keys = keys;
	}

	public int progress(Map<String, Integer> notes) {
		int n = 0;
		for (Map.Entry<String, Integer> e : notes.entrySet()) {
			for (String k : keys) {
				if (e.getKey().startsWith(k)) {
					n += kinds ? 1 : e.getValue();
					break;
				}
			}
		}
		return Math.min(n, goal);
	}

	public boolean done(Map<String, Integer> notes) {
		return progress(notes) >= goal;
	}

	/** 그 주에 걸리는 네 가지. 갈래마다 차례로 돌아가므로 지난주와 겹치지 않는다. */
	public static List<Bounty> of(long week) {
		List<Bounty> out = new ArrayList<>();
		for (Group g : Group.values()) {
			List<Bounty> all = List.of(values()).stream().filter(b -> b.group == g).toList();
			out.add(all.get((int) Math.floorMod(week + g.ordinal(), (long) all.size())));
		}
		return out;
	}
}
