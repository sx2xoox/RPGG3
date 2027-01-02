package kr.rift.gear;

/** 둘째 칸에 드는 근접 무기. interval 은 한 번 휘두른 뒤 다음까지의 틱, reach 는 닿는 거리다. */
public enum Edge implements Arm {
	BLADE("마력 블레이드", "mana_blade", 1, 9, 3.8),
	/** 치켜들었다가 내려친다. 둘레의 적을 끌어모으며 띄운다. */
	HAMMER("중력 해머", "grav_hammer", 2.3F, 22, 4.4),
	/** 멀리 넓게 베고, 세 번째마다 길게 찔러 전격을 옮긴다. */
	HALBERD("아크 할버드", "arc_halberd", 1.13F, 13, 5.2);

	/** 해머를 치켜드는 틱, 내려친 자리의 반지름, 내려친 뒤 번지는 충격의 피해. */
	public static final int HEAVE = 7;
	public static final double CRATER = 3.2;
	public static final float SPREAD = 0.45F;
	/** 할버드의 찌르기: 거리, 피해 배율, 옮겨붙는 전격의 배율. */
	public static final double THRUST_REACH = 7.4;
	public static final float THRUST = 1.5F, ARC = 0.5F;

	public final String ko, item;
	public final float power;
	public final int interval;
	public final double reach;

	Edge(String ko, String item, float power, int interval, double reach) {
		this.ko = ko;
		this.item = item;
		this.power = power;
		this.interval = interval;
		this.reach = reach;
	}

	@Override
	public String ko() {
		return ko;
	}

	@Override
	public String item() {
		return item;
	}

	@Override
	public float power() {
		return power;
	}
}
