package kr.rift.combat;

/** 스킬 6종. 시간은 모두 틱(1/20초). */
public enum Skill {
	DASH(20, 50), WARD(40, 260), SHOCK(35, 140), BURST(0, 400), MELEE(0, 24), WIRE(12, 26);

	public final float mana;
	public final int cooldown;

	Skill(float mana, int cooldown) {
		this.mana = mana;
		this.cooldown = cooldown;
	}
}
