package kr.rift.gear;

/** 첫 번째 무기 칸에 드는 총의 종류. power 는 마탄 소총에 견준 한 발의 피해, cost 는 한 발에 드는 예비 탄약이다. */
public enum Gun implements Arm {
	RIFLE("마탄 소총", "mana_rifle", 1, 24, 3, 34, 1, 2.4F),
	/** 느리지만 한 줄로 선 적을 모두 꿰뚫는다. */
	RAIL("레일 저격총", "rail_sniper", 8.2F, 4, 24, 52, 8, 13),
	/** 포물선으로 날아가 터진다. */
	PULSE("펄스 유탄발사기", "pulse_launcher", 4.2F, 6, 14, 58, 4, 8);

	public final String ko, item;
	public final float power, overload;
	public final int mag, interval, reload, cost;

	Gun(String ko, String item, float power, int mag, int interval, int reload, int cost, float overload) {
		this.ko = ko;
		this.item = item;
		this.power = power;
		this.mag = mag;
		this.interval = interval;
		this.reload = reload;
		this.cost = cost;
		this.overload = overload;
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
