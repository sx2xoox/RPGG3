package kr.rift.gear;

/** 장비 칸. base 는 1단계 기본 수치이고, 지급품(아무것도 안 낀 상태)도 이 값이다. */
public enum Slot {
	RIFLE("마탄 소총", "피해", 26), BLADE("마력 블레이드", "피해", 74), DRONE("전술 드론", "피해", 30), GAUNTLET("중력 건틀릿", "피해", 90),
	VEST("방호 조끼", "방호", 100), CORE("마력 코어", "스킬 위력", 100);

	public final String ko, stat;
	public final float base;

	Slot(String ko, String stat, float base) {
		this.ko = ko;
		this.stat = stat;
		this.base = base;
	}
}
