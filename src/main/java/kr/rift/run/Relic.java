package kr.rift.run;

import java.util.random.RandomGenerator;
import kr.rift.gear.Grade;

/** 폐역에서만 나오는 값나가는 물건. 쓰지는 못하고, 가지고 나오면 팔려서 돈이 된다. 이름으로 저장한다. */
public enum Relic {
	WIRE("구리 전선 다발", Grade.COMMON, 8_000, 40, 14, 0),
	TICKET("옛 승차권 묶음", Grade.COMMON, 12_000, 34, 16, 2),
	TOOLS("정비 공구 가방", Grade.FINE, 22_000, 16, 26, 14),
	RELAY("계전기", Grade.FINE, 30_000, 8, 22, 20),
	CELL("마력 축전지", Grade.RARE, 58_000, 2, 13, 28),
	LOG("운행 기록 장치", Grade.RARE, 74_000, 0, 7, 22),
	CRYSTAL("맑은 결정", Grade.EPIC, 150_000, 0, 2, 13),
	/** 막차가 품고 있는 것. 상자에서는 아주 드물게만 나온다. */
	HEART("결정심", Grade.LEGEND, 400_000, 0, 0, 1);

	public final String ko;
	public final Grade grade;
	public final int value;
	/** 상자 등급 1~3 에서 나오는 무게. */
	private final int[] weight;

	Relic(String ko, Grade grade, int value, int... weight) {
		this.ko = ko;
		this.grade = grade;
		this.value = value;
		this.weight = weight;
	}

	public static Relic roll(int tier, RandomGenerator r) {
		int sum = 0;
		for (Relic x : values()) {
			sum += x.weight[tier - 1];
		}
		int n = r.nextInt(sum);
		for (Relic x : values()) {
			n -= x.weight[tier - 1];
			if (n < 0) {
				return x;
			}
		}
		return WIRE;
	}
}
