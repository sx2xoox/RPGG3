package kr.rift.fish;

import java.util.Random;
import kr.rift.craft.Mat;
import kr.rift.gear.Grade;

/** 한강에서 낚이는 것. 길이가 길수록 비싸고 힘도 세다. */
public enum Fish {
	SHOE("젖은 운동화", Grade.COMMON, 26, 29, 500, 0.3F, 7, 7),
	BOTTLE("빈 페트병", Grade.COMMON, 20, 28, 300, 0.25F, 6, 6),
	MINNOW("피라미", Grade.COMMON, 8, 16, 3_000, 0.45F, 24, 12),
	CRUCIAN("붕어", Grade.COMMON, 18, 36, 6_000, 0.7F, 22, 16),
	BARBEL("누치", Grade.FINE, 28, 55, 10_000, 0.95F, 16, 12),
	MULLET("숭어", Grade.FINE, 35, 68, 13_000, 1.15F, 14, 8),
	CARP("잉어", Grade.RARE, 45, 92, 23_000, 1.35F, 8, 7),
	CATFISH("메기", Grade.RARE, 40, 85, 21_000, 1.3F, 3, 9),
	EEL("민물장어", Grade.RARE, 50, 95, 26_000, 1.2F, 2, 5),
	PERCH("쏘가리", Grade.EPIC, 25, 48, 38_000, 1.32F, 2.4F, 3),
	GLOW("빛비늘 잉어", Grade.EPIC, 60, 110, 56_000, 1.42F, 1.2F, 2),
	GIANT("다리 밑 메기", Grade.LEGEND, 130, 210, 180_000, 1.56F, 0.2F, 0.4F);

	public final String ko;
	public final Grade grade;
	public final int lo, hi, won;
	/** 줄을 당기는 힘. 1 이 보통이다. */
	public final float power;
	private final float day, night;

	Fish(String ko, Grade grade, int lo, int hi, int won, float power, float day, float night) {
		this.ko = ko;
		this.grade = grade;
		this.lo = lo;
		this.hi = hi;
		this.won = won;
		this.power = power;
		this.day = day;
		this.night = night;
	}

	/** 어느 때 더 잘 무는가. */
	public String hours() {
		return day > night * 1.4F ? "낮" : night > day * 1.4F ? "밤" : "가리지 않음";
	}

	public boolean junk() {
		return this == SHOE || this == BOTTLE;
	}

	/** 떡밥을 쓰면 허탕이 없고, 큰 채비를 쓰면 희귀한 것이 세 배로 문다. */
	static Fish roll(Random r, boolean night, boolean bait, boolean heavy) {
		float sum = 0;
		for (Fish f : values()) {
			sum += f.weight(night, bait, heavy);
		}
		float at = r.nextFloat() * sum;
		for (Fish f : values()) {
			at -= f.weight(night, bait, heavy);
			if (at < 0) {
				return f;
			}
		}
		return CRUCIAN;
	}

	float weight(boolean night, boolean bait, boolean heavy) {
		float w = night ? this.night : day;
		return junk() && bait ? 0 : heavy ? grade.ordinal() >= Grade.RARE.ordinal() ? w * 3 : w * 0.6F : w;
	}

	/** 큰 것일수록 드물다. */
	float size(Random r) {
		float t = (r.nextFloat() + r.nextFloat() * r.nextFloat()) / 2;
		return Math.round((lo + (hi - lo) * t) * 10) / 10F;
	}

	/** 길이에 따라 0.7~1.6배. */
	public int price(float cm) {
		float t = (cm - lo) / (hi - lo);
		return Math.round(won * (0.7F + 0.9F * t) / 100) * 100;
	}

	/** 함께 나오는 제작 재료. 없으면 null. */
	public Mat mat() {
		return switch (this) {
			case SHOE, BOTTLE -> null;
			case GLOW, GIANT -> Mat.CRYSTAL;
			default -> null;
		};
	}

	public String length(float cm) {
		return cm >= 100 ? String.format("%.2fm", cm / 100) : String.format("%.1fcm", cm);
	}
}
