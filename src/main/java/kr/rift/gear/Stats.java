package kr.rift.gear;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import kr.rift.combat.Fighter;
import kr.rift.combat.Skill;
import kr.rift.grow.Growth;
import kr.rift.grow.Perk;

/** 낀 장비를 모두 더한 결과. 서버의 판정과 화면 표시가 같은 계산을 쓴다. */
public final class Stats {
	public static final Stats NONE = new Stats(Map.of(), new Growth());
	private static final float CRIT = 0.05F, CRIT_POWER = 0.5F;

	private final Map<Slot, Float> main = new EnumMap<>(Slot.class);
	private final int[] sum = new int[Affix.values().length];
	private final Set<Unique> uniques = EnumSet.noneOf(Unique.class);

	private final Growth grown;
	/** 들고 있는 총. */
	public final Gun gun;
	/** 들고 있는 근접 무기. */
	public final Edge edge;

	public Stats(Map<Slot, Gear> worn, Growth grown) {
		this.grown = grown;
		gun = worn.containsKey(Slot.RIFLE) ? (Gun) worn.get(Slot.RIFLE).arm() : Gun.RIFLE;
		edge = worn.containsKey(Slot.BLADE) ? (Edge) worn.get(Slot.BLADE).arm() : Edge.BLADE;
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
		return main.get(s) * (switch (s) {
			case RIFLE -> perk(Perk.SHOOTING);
			case BLADE -> perk(Perk.FENCING);
			case DRONE -> perk(Perk.TUNING);
			case GAUNTLET -> perk(Perk.GRIP);
			default -> 1;
		});
	}

	public boolean has(Perk p) {
		return grown.rank(p) > 0;
	}

	/** 스킬 효과의 크기. */
	public float value(Perk p) {
		return grown.value(p);
	}

	/** 퍼센트로 늘리는 스킬의 배율. */
	public float perk(Perk p) {
		return 1 + grown.value(p) / 100F;
	}

	public int health() {
		return Math.round(sum(Affix.HEALTH) + value(Perk.BODY));
	}

	/** 한 번 휘두른 뒤 다음까지의 틱. */
	public int swing() {
		return Math.round(edge.interval * (Fighter.BLADE_INTERVAL - grown.rank(Perk.SWIFT)) / (float) Fighter.BLADE_INTERVAL);
	}

	public int guard() {
		return Fighter.GUARD_TIME + 2 * grown.rank(Perk.GUARD);
	}

	public int dodge() {
		return Fighter.DODGE_TIME + grown.rank(Perk.SLIP);
	}

	public int reserve() {
		return Fighter.RESERVE + Math.round(value(Perk.POUCH));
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
		return CRIT + (sum(Affix.CRIT) + value(Perk.AIM)) / 100F;
	}

	public float critPower() {
		return 1 + CRIT_POWER + sum(Affix.CRIT_POWER) / 100F;
	}

	public float weakPower() {
		return up(Affix.WEAK) + value(Perk.PIERCE) / 100F;
	}

	public float hotPower() {
		return Fighter.HOT_BONUS + (sum(Affix.HEAT) + value(Perk.HEAT)) / 100F;
	}

	public float maxMana() {
		return Fighter.MAX_MANA + sum(Affix.MANA) + value(Perk.WELL);
	}

	public float manaRegen() {
		return Fighter.MANA_REGEN * (up(Affix.REGEN) + value(Perk.FLOW) / 100F);
	}

	public int mag() {
		return gun.mag + sum(Affix.MAG);
	}

	public int reload() {
		return Math.round(gun.reload * (1 - Math.min(60, sum(Affix.RELOAD) + value(Perk.HANDS)) / 100F));
	}

	public int ward() {
		return Math.round(Fighter.WARD_TIME * (up(Affix.WARD) + value(Perk.BARRIER) / 100F));
	}

	public int cooldown(Skill s) {
		float less = s == Skill.DASH ? value(Perk.DASHING) : s == Skill.WIRE ? value(Perk.REEL) : 0;
		return Math.round(cooldown(s.cooldown) * (1 - less / 100F));
	}

	public int cooldown(int base) {
		return Math.round(base * (1 - sum(Affix.COOL) / 100F));
	}
}
