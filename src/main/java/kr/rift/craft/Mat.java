package kr.rift.craft;

import kr.rift.gear.Grade;
import net.minecraft.util.RandomSource;

/** 제작 재료. 파편은 장비 쪽에서 함께 세므로 여기 없다. */
public enum Mat {
	ALLOY("회수 합금", Grade.FINE, "단단한 침식체의 껍데기에서 나온다. 사냥개, 방벽병, 불도저, 기어가는 것."),
	CIRCUIT("회로 기판", Grade.RARE, "기계가 섞인 침식체에서 나온다. 감시자, 발전기."),
	CRYSTAL("마력 결정", Grade.EPIC, "큰 침식체가 품고 있다. 거인, 막차, 좌초선. 한강에서 낚이기도 한다.");

	public final String ko, text;
	public final Grade grade;

	Mat(String ko, Grade grade, String text) {
		this.ko = ko;
		this.grade = grade;
		this.text = text;
	}

	/** 몬스터 하나가 한 사람에게 주는 양. 확률의 소수 부분은 굴려서 정한다. */
	public static float yield(String mob, Mat m) {
		return switch (mob) {
			case "hound" -> m == ALLOY ? 0.3F : 0;
			case "sentinel", "jelly" -> m == CIRCUIT ? 0.55F : 0;
			case "bulwark" -> m == ALLOY ? 1.5F : m == CIRCUIT ? 0.3F : 0;
			case "crawler" -> m == ALLOY ? 0.7F : 0;
			case "dynamo" -> m == CIRCUIT ? 0.9F : 0;
			case "dozer" -> m == ALLOY ? 2 : m == CIRCUIT ? 0.6F : 0;
			case "hound_elite", "bulwark_elite" -> m == ALLOY ? 3 : m == CIRCUIT ? 1 : 0.7F;
			case "sentinel_elite" -> m == CIRCUIT ? 3 : m == ALLOY ? 1 : 0.7F;
			case "colossus" -> m == ALLOY ? 4 : m == CIRCUIT ? 3 : 2;
			case "lasttrain", "wreck", "titan", "manager", "teller", "archon" -> m == ALLOY ? 5 : m == CIRCUIT ? 4 : 2.5F;
			default -> 0;
		};
	}

	static int roll(float n, RandomSource r) {
		return (int) n + (r.nextFloat() < n - (int) n ? 1 : 0);
	}
}
