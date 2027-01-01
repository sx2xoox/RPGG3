package kr.rift.combat;

import kr.rift.gear.Gun;
import kr.rift.gear.Stats;
import kr.rift.gear.Unique;
import kr.rift.grow.Perk;

/** 한 사람의 전투 상태와 규칙. 마인크래프트에 의존하지 않아 그대로 단위 시험한다. */
public final class Fighter {
	public static final float MAX_MANA = 100, MANA_REGEN = 0.35F;
	public static final float MAX_OVERLOAD = 100, HOT = 80, BURST_MIN = 60;
	public static final float OVERLOAD_DECAY = 0.7F;
	public static final int DECAY_DELAY = 30, RESERVE = 96, WARD_TIME = 80, BLADE_INTERVAL = 9, DODGE_TIME = 7, KILL_AMMO = 16, DRONE_INTERVAL = 10, PULL_INTERVAL = 36, BREAKER_WAIT = 1200;
	public static final float RIFLE = 26, BLADE = 74, STRIKE = 40, SHOCK = 120, BURST_PER_POINT = 3.2F;
	public static final float HOT_BONUS = 1.25F, WARD_TAKEN = 0.4F, BLADE_MANA = 8, DRONE_MANA = 25, PULL_MANA = 18;

	public static final int GUARD_TIME = 8, FRESH = 160;
	public static final float PARRY_GAIN = 15;

	public float mana = MAX_MANA, overload;
	public int mag = Gun.RIFLE.mag, reserve = RESERVE, reload, ward, dodge;
	public final int[] cooldown = new int[Skill.values().length];
	/** 낀 장비에서 나온 수치. */
	public Stats stats = Stats.NONE;
	/** 연속 명중 수(전깃줄). */
	public int streak;
	/** 결계를 막 켠 순간. 이때 맞으면 피해 없이 받아친다. */
	public int guard;
	/** 마지막으로 맞은 뒤 지난 틱, 탈것에서 내린 뒤 남은 급습 시간. */
	public int calm, ambush;
	/** 체력이 30% 아래다 / 발이 땅에서 떨어졌다 / 파티원이 가까이 있다. 매 틱 서버가 적어 준다. */
	public boolean weak, aloft, together;
	private int fireWait, bladeWait, droneWait, pullWait, breakerWait, sinceGain;

	public void tick() {
		mana = Math.min(stats.maxMana(), mana + stats.manaRegen() * (weak && stats.has(Perk.RESERVE) ? 2 : 1));
		calm++;
		ambush = Math.max(0, ambush - 1);
		if (++sinceGain > DECAY_DELAY) {
			overload = Math.max(0, overload - OVERLOAD_DECAY);
		}
		for (int i = 0; i < cooldown.length; i++) {
			cooldown[i] = Math.max(0, cooldown[i] - 1);
		}
		fireWait = Math.max(0, fireWait - 1);
		bladeWait = Math.max(0, bladeWait - 1);
		droneWait = Math.max(0, droneWait - 1);
		pullWait = Math.max(0, pullWait - 1);
		breakerWait = Math.max(0, breakerWait - 1);
		ward = Math.max(0, ward - 1);
		dodge = Math.max(0, dodge - 1);
		guard = Math.max(0, guard - 1);
		if (reload > 0 && --reload == 0) {
			int n = Math.clamp(stats.mag() - mag, 0, reserve / stats.gun.cost);
			mag += n;
			reserve -= n * stats.gun.cost;
		}
	}

	/** 한 발을 쓴다. 탄창이 비었으면 장전을 시작하고 쏘지 않는다. */
	public boolean fire() {
		if (fireWait > 0 || reload > 0) {
			return false;
		}
		if (mag == 0) {
			startReload();
			return false;
		}
		if (!(hot() && stats.has(Unique.IDLING))) {
			mag--;
		}
		fireWait = stats.gun.interval;
		gain(stats.gun.overload);
		return true;
	}

	/** 바뀐 장비를 받는다. 총이 달라졌으면 탄창에 남은 것을 돌려받고 새 총을 장전한다. */
	public void equip(Stats now) {
		Gun old = stats.gun;
		stats = now;
		if (now.gun != old) {
			reserve = Math.min(now.reserve(), reserve + mag * old.cost);
			mag = reload = 0;
			startReload();
		}
	}

	public boolean slash() {
		if (bladeWait > 0) {
			return false;
		}
		bladeWait = stats.swing();
		return true;
	}

	public boolean startReload() {
		if (reload > 0 || mag >= stats.mag() || reserve < stats.gun.cost) {
			return false;
		}
		reload = stats.reload();
		return true;
	}

	public boolean ready(Skill s) {
		return cooldown[s.ordinal()] == 0 && mana >= s.mana && (s != Skill.BURST || overload >= BURST_MIN);
	}

	public boolean use(Skill s) {
		if (!ready(s)) {
			return false;
		}
		mana -= s.mana;
		cooldown[s.ordinal()] = stats.cooldown(s);
		switch (s) {
			case DASH -> dodge = stats.dodge();
			case WARD -> {
				ward = stats.ward();
				guard = stats.guard();
			}
			case SHOCK -> gain(12);
			case MELEE -> reload = 0;       // 근접으로 장전을 끊는다
			default -> { }
		}
		return true;
	}

	/** 쌓인 과부하를 모두 쏟아 피해로 바꾼다. */
	public float releaseOverload() {
		float d = stats.skill(overload * BURST_PER_POINT);
		overload = Math.min(overload, stats.value(Perk.EMBER));
		return d;
	}

	public void addAmmo(int n) {
		reserve = Math.min(stats.reserve(), reserve + n);
	}

	public void bladeHit() {
		mana = Math.min(stats.maxMana(), mana + BLADE_MANA);
	}

	public boolean hot() {
		return overload >= HOT;
	}

	public float outgoing(float base) {
		float k = hot() ? stats.hotPower() : 1;
		if (aloft) {
			k *= stats.perk(Perk.AERIAL);
		}
		return base * (ambush > 0 ? k * stats.perk(Perk.AMBUSH) : k);
	}

	public float incoming(float amount) {
		if (dodge > 0) {
			if (stats.has(Perk.AGAIN)) {
				reset(Skill.DASH);
			}
			return 0;       // 질주 초반은 공격을 흘린다
		}
		calm = 0;
		return amount * (together ? 1 - stats.value(Perk.TOGETHER) / 100 : 1) * stats.taken() * (ward > 0 ? WARD_TAKEN : 1);
	}

	/** 때맞춰 막았으면 결계에 쓴 마나 절반을 돌려받는다. 한 번 막으면 끝난다. */
	public boolean parry() {
		if (guard == 0) {
			return false;
		}
		guard = 0;
		mana = Math.min(stats.maxMana(), mana + Skill.WARD.mana / 2F);
		gain(PARRY_GAIN);
		return true;
	}

	/** 드론을 새로 띄운다. */
	public boolean launch() {
		if (droneWait > 0 || mana < DRONE_MANA) {
			return false;
		}
		mana -= DRONE_MANA;
		droneWait = stats.cooldown(DRONE_INTERVAL);
		return true;
	}

	public boolean pull() {
		if (pullWait > 0 || mana < PULL_MANA) {
			return false;
		}
		mana -= PULL_MANA;
		pullWait = stats.cooldown(PULL_INTERVAL);
		gain(8);
		return true;
	}

	/** 누전차단기: 위험할 때 결계를 켠다. */
	public boolean trip(float healthLeft) {
		if (!stats.has(Unique.BREAKER) || breakerWait > 0 || ward > 0 || healthLeft >= 0.3F) {
			return false;
		}
		breakerWait = BREAKER_WAIT;
		ward = stats.ward();
		return true;
	}

	public void reset(Skill... skills) {
		for (Skill s : skills) {
			cooldown[s.ordinal()] = 0;
		}
	}

	private void gain(float v) {
		overload = Math.min(MAX_OVERLOAD, overload + v);
		sinceGain = 0;
	}
}
