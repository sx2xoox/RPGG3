package kr.rift.gear;

/** 전설 장비의 고유 효과. 수치가 아니라 싸우는 방식을 바꾼다. */
public enum Unique {
	WIRE("전깃줄", Gun.RIFLE, "여섯 번째 명중마다 가까운 적에게 전격이 옮겨붙는다"),
	IDLING("공회전", Slot.RIFLE, "과열된 동안 탄약을 쓰지 않는다"),
	EXPRESS("무정차", Gun.RAIL, "적을 꿰뚫을 때마다 뒤에 선 적이 받는 피해가 30% 는다"),
	PILEUP("연쇄추돌", Gun.PULSE, "유탄이 터진 자리에서 작은 유탄 셋이 튀어 나가 한 번 더 터진다"),
	AFTERSHOCK("여진", Slot.BLADE, "근접 무기에 맞은 적은 잠시 뒤 절반 피해를 한 번 더 받는다"),
	RESTART("재시동", Slot.BLADE, "근접 무기로 처치하면 전격탄을 바로 다시 쓸 수 있다"),
	PILEDRIVER("항타기", Edge.HAMMER, "내려친 자리에서 충격이 앞으로 두 번 더 번진다"),
	FEEDER("특고압", Edge.HALBERD, "찌르기의 전격이 다섯 명까지 옮겨붙는다"),
	MAGPIE("까치집", Slot.DRONE, "드론이 두 적을 동시에 쏜다"),
	DRAIN("배수구", Slot.GAUNTLET, "함께 끌려온 적 하나마다 피해가 20% 는다"),
	BREAKER("누전차단기", Slot.VEST, "체력이 30% 아래로 떨어지면 결계가 저절로 켜진다 (60초마다)"),
	BARBED("철조망", Slot.VEST, "결계가 켜진 동안 때린 적은 전격을 맞는다"),
	SUBSTATION("변전소", Slot.CORE, "전격탄이 여섯 명까지 번진다"),
	COOKER("압력솥", Slot.CORE, "과부하 방출로 처치하면 질주와 결계를 바로 다시 쓸 수 있다");

	public final String ko, text;
	public final Slot slot;
	/** 이 종류에만 붙는다. null 이면 가리지 않는다. */
	public final Arm arm;

	Unique(String ko, Slot slot, String text) {
		this(ko, slot, null, text);
	}

	Unique(String ko, Gun arm, String text) {
		this(ko, Slot.RIFLE, arm, text);
	}

	Unique(String ko, Edge arm, String text) {
		this(ko, Slot.BLADE, arm, text);
	}

	Unique(String ko, Slot slot, Arm arm, String text) {
		this.ko = ko;
		this.slot = slot;
		this.arm = arm;
		this.text = text;
	}
}
