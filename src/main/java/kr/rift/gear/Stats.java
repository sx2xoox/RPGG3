package kr.rift.gear;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import kr.rift.combat.Fighter;

/** 낀 장비를 모두 더한 결과. 서버의 판정과 화면 표시가 같은 계산을 쓴다. */
public final class Stats {
	public static final Stats NONE = new Stats(Map.of());
	private static final float CRIT = 0.05F, CRIT_POWER = 0.5F;

	private final Map<Slot, Float> main = new EnumMap<>(Slot.class);
	private final int[] sum = new int[Affix.values().length];
	private final Set<Unique> uniques = EnumSet.noneOf(Unique.class);

	public Stats(Map<Slot, Gear> worn) {
		for (Slot s : Slot.values()) {
			main.put(s, worn.containsKey(s) ? worn.get(s).main() : s.base);
		}
		for (Gear g : worn.values()) {
			g.lines().forEach(l -> sum[l.affix().ordinal()] += l.value());
			if (g.unique() != null) {
				uniques.add(g.unique());
			}
		}
	}

	public float main(Slot s) {
		return main.get(s);
	}

	public int sum(Affix a) {
		return sum[a.ordinal()];
	}

	public boolean has(Unique u) {
		return uniques.contains(u);
	}

	private float up(Affix a) {
		return 1 + sum(a) / 100F;
	}

	public float skill(float base) {
		return base * main(Slot.CORE) / Slot.CORE.base;
	}

	/** 받는 피해 배율. */
	public float taken() {
		return Slot.VEST.base / main(Slot.VEST);
	}

	public float critChance() {
		return CRIT + sum(Affix.CRIT) / 100F;
	}

	public float critPower() {
		return 1 + CRIT_POWER + sum(Affix.CRIT_POWER) / 100F;
	}

	public float weakPower() {
		return up(Affix.WEAK);
	}

	public float hotPower() {
		return Fighter.HOT_BONUS + sum(Affix.HEAT) / 100F;
	}

	public float maxMana() {
		return Fighter.MAX_MANA + sum(Affix.MANA);
	}

	public float manaRegen() {
		return Fighter.MANA_REGEN * up(Affix.REGEN);
	}

	public int mag() {
		return Fighter.MAG + sum(Affix.MAG);
	}

	public int reload() {
		return Math.round(Fighter.RELOAD * (1 - sum(Affix.RELOAD) / 100F));
	}

	public int ward() {
		return Math.round(Fighter.WARD_TIME * up(Affix.WARD));
	}

	public int cooldown(int base) {
		return Math.round(base * (1 - sum(Affix.COOL) / 100F));
	}
}
