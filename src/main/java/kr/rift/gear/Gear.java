package kr.rift.gear;

import java.util.List;

/** 장비 한 점. roll 은 0~1 로, 같은 단계와 등급 안에서의 품질이다. unique 는 전설에만 있고 아니면 null. */
public record Gear(int id, Slot slot, int level, Grade grade, float roll, List<Line> lines, Unique unique, int plus, boolean locked) {
	public static final float GROWTH = 1.1F;
	public static final int MAX_PLUS = 10;

	public record Line(Affix affix, int value) {
	}

	/** 주 수치. 단계마다 10%, 강화마다 3% 오른다. */
	public float main() {
		return slot.base * growth(level) * grade.power * (0.94F + 0.12F * roll) * (1 + 0.03F * plus);
	}

	public static float growth(int level) {
		return (float) Math.pow(GROWTH, level - 1);
	}

	/** 견주기 위한 점수. 옵션 하나를 주 수치 4~8% 로 친다. */
	public float score() {
		float k = 1;
		for (Line l : lines) {
			k += 0.04F + 0.04F * (l.value - l.affix.lo) / (l.affix.hi - l.affix.lo);
		}
		return main() / slot.base * (unique != null ? k + 0.12F : k);
	}

	public String name() {
		return unique != null ? unique.ko : lines.isEmpty() ? slot.ko : lines.getFirst().affix.prefix + " " + slot.ko;
	}

	public int salvage() {
		int spent = 0;
		for (int i = 0; i < plus; i++) {
			spent += cost(i);
		}
		return grade.shards * (4 + level) / 5 + spent / 2;
	}

	/** 다음 강화에 드는 파편. */
	public int upgradeCost() {
		return cost(plus);
	}

	private int cost(int at) {
		return (4 + grade.shards / 2) * (at + 1) * (4 + level) / 5;
	}

	public Gear with(int plus, boolean locked) {
		return new Gear(id, slot, level, grade, roll, lines, unique, plus, locked);
	}
}
