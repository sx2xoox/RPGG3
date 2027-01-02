package kr.rift.gear;

import java.util.List;

/** 붙는 옵션. 단계가 올라도 범위가 그대로라, 잘 붙은 옵션은 오래 쓸 만하다. */
public enum Affix {
	CRIT("치명타 확률", "%", 3, 7, "정밀", Slot.RIFLE, Slot.BLADE, Slot.DRONE, Slot.GAUNTLET),
	CRIT_POWER("치명타 피해", "%", 10, 25, "예리한", Slot.RIFLE, Slot.BLADE, Slot.DRONE, Slot.GAUNTLET),
	WEAK("약점 피해", "%", 10, 25, "관통", Slot.RIFLE, Slot.BLADE, Slot.DRONE),
	MAG("탄창", "발", 3, 8, "대용량", Slot.RIFLE),
	RELOAD("장전 시간 감소", "%", 8, 18, "속사", Slot.RIFLE),
	HEAT("과열 피해", "%", 6, 14, "고열", Slot.RIFLE, Slot.GAUNTLET, Slot.CORE),
	LEECH("처치 시 체력", "", 12, 30, "흡수", Slot.BLADE, Slot.VEST),
	HEALTH("최대 체력", "", 40, 110, "두꺼운", Slot.VEST, Slot.CORE),
	WARD("결계 지속", "%", 10, 25, "차폐", Slot.VEST),
	MANA("최대 마나", "", 8, 20, "고밀도", Slot.BLADE, Slot.GAUNTLET, Slot.CORE),
	REGEN("마나 회복", "%", 8, 18, "순환", Slot.DRONE, Slot.CORE),
	COOL("재사용 대기 감소", "%", 3, 7, "경량", Slot.DRONE, Slot.GAUNTLET, Slot.VEST, Slot.CORE);

	public final String ko, unit, prefix;
	public final int lo, hi;
	private final List<Slot> slots;

	Affix(String ko, String unit, int lo, int hi, String prefix, Slot... slots) {
		this.ko = ko;
		this.unit = unit;
		this.lo = lo;
		this.hi = hi;
		this.prefix = prefix;
		this.slots = List.of(slots);
	}

	/** 탄창이 작은 총에는 탄창 옵션이 붙지 않는다. */
	public boolean fits(Slot s, Arm g) {
		return fits(s) && (this != MAG || g == Gun.RIFLE);
	}

	public boolean fits(Slot s) {
		return slots.contains(s);
	}

	public String text(int value) {
		return ko + " " + value + unit;
	}
}
