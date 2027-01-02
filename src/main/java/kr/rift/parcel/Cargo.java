package kr.rift.parcel;

import java.util.List;

/** 나르는 물건. 성질에 따라 길에서 할 일이 달라진다. */
public enum Cargo {
	LETTER("등기 우편 한 묶음"),
	LAUNDRY("세탁소 맡긴 옷"),
	DINNER("김치찌개 3인분", Trait.URGENT),
	MEDICINE("혈압약과 파스", Trait.URGENT),
	CAKE("돌잔치 케이크", Trait.FRAGILE),
	GLASS("안경점 렌즈", Trait.FRAGILE),
	FLOWER("결혼식 꽃다발", Trait.FRAGILE, Trait.URGENT),
	RICE("쌀 두 포대", Trait.HEAVY),
	PARTS("계측기 부품 상자", Trait.HEAVY),
	FISH("활어 한 상자", Trait.HEAVY, Trait.URGENT),
	SAMPLE("마력 결정 시료", Trait.MANA, Trait.FRAGILE),
	BATTERY("차량용 마력 배터리", Trait.MANA, Trait.HEAVY);

	public enum Trait {
		FRAGILE("깨지기 쉬움", "부딪히면 크게 상합니다", 1.25F, 0xFFF0B45A),
		URGENT("급함", "시간이 짧습니다", 1.3F, 0xFFF0786A),
		HEAVY("무거움", "탈것이 느려집니다", 1.25F, 0xFFF0B45A),
		MANA("마력이 샘", "도중에 침식체가 몰려옵니다", 1.5F, 0xFFF0786A);

		public final String ko, note;
		public final float pay;
		public final int color;

		Trait(String ko, String note, float pay, int color) {
			this.ko = ko;
			this.note = note;
			this.pay = pay;
			this.color = color;
		}
	}

	public final String ko;
	public final List<Trait> traits;

	Cargo(String ko, Trait... traits) {
		this.ko = ko;
		this.traits = List.of(traits);
	}

	public boolean is(Trait t) {
		return traits.contains(t);
	}
}
