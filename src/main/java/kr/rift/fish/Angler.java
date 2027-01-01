package kr.rift.fish;

import java.util.Random;

/** 낚싯대 하나의 진행. 마인크래프트와 무관한 규칙만 있다. */
public final class Angler {
	public enum State { IDLE, FLY, WAIT, BITE, FIGHT }

	public enum Event { NONE, SPLASH, NIBBLE, HOOKED, MISSED, SAVED, SNAPPED, ESCAPED, LANDED }

	/** 던진 찌가 떨어지기까지, 입질을 받아칠 수 있는 시간(틱). */
	public static final int FLY = 14, CATCH = 26;
	/** 뜰채가 닿는 거리. */
	public static final float NET = 40;
	private final Random r;

	public State state = State.IDLE;
	public Fish fish;
	public float cm, tension, far;
	public int timer;
	/** 물고기가 버티며 내달리는 동안 남은 틱. */
	public int surge;
	public boolean pull, heavy;
	/** 떡밥이 남은 횟수. */
	public int bait;
	private int slack, next;

	public Angler(Random r) {
		this.r = r;
	}

	public void cast() {
		state = State.FLY;
		timer = FLY;
		pull = false;
	}

	public void reset() {
		state = State.IDLE;
		fish = null;
		pull = false;
		surge = 0;
	}

	/** 왼쪽 단추를 눌렀을 때. */
	public Event press(boolean night) {
		if (state == State.BITE) {
			fish = Fish.roll(r, night, bait > 0, heavy);
			cm = fish.size(r);
			bait = Math.max(0, bait - 1);
			state = State.FIGHT;
			tension = 42;
			far = 100;
			slack = 0;
			surge = 0;
			next = 30 + r.nextInt(25);
			pull = true;
			return Event.HOOKED;
		}
		if (state == State.WAIT) {
			reset();          // 입질 전에 감으면 그대로 거둔다
			return Event.NONE;
		}
		pull = true;
		return Event.NONE;
	}

	/** rigs: 남은 여벌 채비. 줄이 끊길 때 하나를 대신 쓰면 SAVED 가 나온다. */
	public Event tick(int rigs) {
		switch (state) {
			case FLY -> {
				if (--timer <= 0) {
					state = State.WAIT;
					timer = Math.round((70 + r.nextInt(110)) * (bait > 0 ? 0.55F : 1));
					return Event.SPLASH;
				}
			}
			case WAIT -> {
				if (--timer <= 0) {
					state = State.BITE;
					timer = CATCH;
					return Event.NIBBLE;
				}
			}
			case BITE -> {
				if (--timer <= 0) {
					state = State.WAIT;
					timer = 60 + r.nextInt(80);
					return Event.MISSED;
				}
			}
			case FIGHT -> {
				return fight(rigs);
			}
			default -> { }
		}
		return Event.NONE;
	}

	private Event fight(int rigs) {
		float power = fish.power * (0.85F + 0.3F * (cm - fish.lo) / (fish.hi - fish.lo));
		if (surge > 0) {
			surge--;
		} else if (--next <= 0) {
			surge = 14 + r.nextInt(12);
			next = 34 + r.nextInt(36);
		}
		boolean runs = surge > 0;
		if (pull) {
			tension += (0.75F + 0.75F * power) * (runs ? 2.3F : 1);
			far -= (runs ? 0.25F : 1.05F) / (0.55F + 0.45F * power);
		} else {
			tension -= runs ? 0.7F : 2.3F;
			far = Math.min(100, far + (runs ? 0.5F : 0.12F) * power);
		}
		if (tension >= 100) {
			if (rigs > 0) {
				tension = 55;
				return Event.SAVED;
			}
			reset();
			return Event.SNAPPED;
		}
		tension = Math.max(0, tension);
		slack = tension <= 0 ? slack + 1 : 0;
		if (slack > 24) {
			reset();
			return Event.ESCAPED;
		}
		return far <= 0 ? Event.LANDED : Event.NONE;
	}

	/** 뜰채가 닿으면 바로 건진다. */
	public boolean net() {
		return state == State.FIGHT && far <= NET;
	}
}
