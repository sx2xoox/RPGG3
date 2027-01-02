package kr.rift.gear;

/** 한 칸에 여러 종류가 있는 무기. 총(Gun)은 첫 칸, 근접 무기(Edge)는 둘째 칸에 든다. */
public sealed interface Arm permits Gun, Edge {
	String name();

	String ko();

	/** 아이템 이름이자 모델 이름. */
	String item();

	/** 지급품에 견준 한 방의 피해. */
	float power();

	/** 그 칸에 들 수 있는 것들. 첫째가 지급품이다. 종류가 나뉘지 않는 칸이면 빈 배열. */
	static Arm[] of(Slot s) {
		return switch (s) {
			case RIFLE -> Gun.values();
			case BLADE -> Edge.values();
			default -> new Arm[0];
		};
	}

	static Arm basic(Slot s) {
		Arm[] all = of(s);
		return all.length == 0 ? null : all[0];
	}

	static Arm named(Slot s, String name) {
		for (Arm a : of(s)) {
			if (a.name().equals(name)) {
				return a;
			}
		}
		return basic(s);
	}
}
