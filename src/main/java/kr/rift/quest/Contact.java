package kr.rift.quest;

/** 메신저로 연락하는 사람들. 이름으로 저장하므로 순서를 바꿔도 된다. */
public enum Contact {
	HQ("정하윤", "3팀 상황실", "상황"), MINJAE("서민재", "보급", "민재"), MARKET("박순자", "성수 골목시장 상인회", "시장"), RIVER("오경수", "한강 순찰대", "한강"), UNKNOWN("발신번호 없음", "", "??"), SCRAP("차명길", "용두동 고물상", "고물");

	/** mark: 얼굴 자리에 넣는 두 글자. */
	public final String ko, role, mark;

	Contact(String ko, String role, String mark) {
		this.ko = ko;
		this.role = role;
		this.mark = mark;
	}

	/** 메신저에 쓰는 얼굴 사진 번호. 사진이 없는 사람은 -1. */
	public int photo() {
		return switch (this) {
			case HQ -> 0;
			case SCRAP -> 1;
			case MINJAE -> 2;
			case RIVER -> 3;
			case MARKET -> 8;
			case UNKNOWN -> -1;
		};
	}
}
