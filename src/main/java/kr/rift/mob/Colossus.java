package kr.rift.mob;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import kr.rift.net.Packets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 교차로의 거인. 신호등이 붉어지면 움직이는 사람에게 전격을 떨어뜨린다.
 * 체력이 절반 아래로 내려가면 껍질이 터져 핵이 드러나고, 결정 가시가 땅을 가른다.
 */
public final class Colossus extends Boss {
	public static final int PUNCH = 4, CLAW = 5, STOMP = 6, SIGNAL = 7, SPIKES = 8;
	public static final int PUNCH_HIT = 22, CLAW_HIT = 18, STOMP_HIT = 30, LEAP = 10, AMBER = 45, RED_END = 90, SPIKES_HIT = 24, BREAK_END = 64;
	private static final double WAVE_SPEED = 0.8, WAVE_MAX = 15;

	private final Map<UUID, Vec3> last = new HashMap<>();
	private int count;
	/** 다가가지 못하고 제자리인지 두 초마다 보는 자리. */
	private Vec3 held = Vec3.ZERO;
	private boolean leap;
	private double wave = -1;
	private Vec3 origin = Vec3.ZERO, line = Vec3.ZERO;

	public Colossus(EntityType<? extends Colossus> type, Level level) {
		super(type, level);
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.colossus(angleTo(attacker), phase());
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		wave(level);
		boolean second = phase() == 2;
		if (!second && getHealth() <= getMaxHealth() / 2) {
			wave = -1;
			second();
			return;
		}
		if (action() != IDLE) {
			getNavigation().stop();
		}
		switch (action()) {
			case BREAK -> {
				if (actionTime == 30) {
					for (Player p : players(level, position(), 9)) {
						strike(level, p, 60, 1.6, 0.5);
					}
					Vec3 c = position().add(0, 6, 0);
					fx(Packets.FX_SHATTER, c, c, 9);
					fx(Packets.FX_SLAM, position(), position(), 9);
				}
				finish(BREAK_END, 10);
			}
			case PUNCH -> {
				turnUntil(t, PUNCH_HIT - 7, 5);
				if (actionTime == PUNCH_HIT) {
					Vec3 c = position().add(facing().scale(5));
					for (Player p : players(level, c, 3.2)) {
						strike(level, p, 220, 1.2, 0.45);
					}
					fx(Packets.FX_SLAM, c, c, 3);
				}
				finish(48, second ? 14 : 24);
			}
			case CLAW -> {
				turnUntil(t, CLAW_HIT - 6, 6);
				if (actionTime == CLAW_HIT) {
					sweep(level, 8, 85, 160, 1, 0.3);
				}
				finish(40, second ? 12 : 22);
			}
			case STOMP -> {
				if (leap) {
					leap(t);
				}
				if (actionTime == STOMP_HIT) {
					origin = position();
					wave = 1.5;
					fx(Packets.FX_SLAM, origin, origin, (int) WAVE_MAX);
				}
				finish(58, second ? 16 : 28);
			}
			case SIGNAL -> {
				signal(level);
				finish(RED_END + 14, second ? 16 : 30);
			}
			case SPIKES -> {
				turnUntil(t, SPIKES_HIT - 8, 6);
				if (actionTime == SPIKES_HIT - 7) {
					origin = position();
					line = t.position().subtract(origin).multiply(1, 0, 1).normalize();
				}
				int i = actionTime - SPIKES_HIT;
				if (i >= 0 && i < 18) {
					Vec3 c = origin.add(line.scale(3 + i * 1.15));
					fx(Packets.FX_SPIKE, c, c, i);
					for (Player p : players(level, c, 1.4)) {
						if (p.getY() < c.y + 1.2) {
							strike(level, p, 130, 0.4, 0.7);
						}
					}
				}
				finish(62, 14);
			}
			default -> {
				if (dist > 6.5F) {
					getNavigation().moveTo(t, second ? 1.3 : 1);
				}
				turnTo(t.position(), 4);
				if (rest == 0) {
					choose(dist, second);
				}
			}
		}
	}

	/** 다리를 들어 올린 채 날아가 내려찍는다. 발이 닿는 때는 보통 발구르기와 같다. */
	private void leap(LivingEntity t) {
		if (actionTime < LEAP) {
			turnTo(t.position(), 9);
		} else if (actionTime < STOMP_HIT) {
			Vec3 to = t.position().subtract(position()).multiply(1, 0, 1);
			double speed = Math.clamp((to.length() - 4) / (STOMP_HIT - actionTime), 0, 1.4);
			Vec3 v = to.normalize().scale(speed);
			setDeltaMovement(v.x, actionTime == LEAP ? 0.95 : actionTime > STOMP_HIT - 5 ? -1 : getDeltaMovement().y, v.z);
		}
	}

	@Override
	public boolean causeFallDamage(double d, float m, net.minecraft.world.damagesource.DamageSource s) {
		return false;
	}

	/** 거리에 맞는 공격 가운데 차례대로 고른다. 같은 공격이 잇달아 나오지 않는다. */
	private void choose(float dist, boolean second) {
		if (dist >= (second ? 24 : 14)) {
			// 멀면 걸어온다. 길이 막혀 두 초 동안 제자리면 뛰어서 덮친다
			if (actionTime % 40 == 0) {
				if (actionTime > 40 && position().distanceToSqr(held) < 4) {
					leap = true;
					act(STOMP);
				}
				held = position();
			}
			return;
		}
		count++;
		leap = false;
		if (count % 5 == 0) {
			last.clear();
			act(SIGNAL);
		} else if (dist < 8.5F) {
			act(count % 4 == 0 ? STOMP : count % 2 == 0 ? PUNCH : CLAW);
		} else if (second) {
			act(SPIKES);
		} else {
			act(STOMP);
		}
	}

	/** 발구르기 충격파. 고리가 지나갈 때 땅에 발이 붙어 있으면 맞는다. */
	private void wave(ServerLevel level) {
		if (wave < 0) {
			return;
		}
		double before = wave;
		wave += WAVE_SPEED;
		for (Player p : players(level, origin, wave)) {
			if (p.onGround() && MobRules.ringHits(p.position().subtract(origin).horizontalDistance(), before, wave)) {
				strike(level, p, 150, 0.5, 0.5);
			}
		}
		if (wave > WAVE_MAX) {
			wave = -1;
		}
	}

	/** 붉은 신호: 5틱마다 움직인 거리를 재고, 움직였으면 전격을 떨어뜨린다. 처음 5틱은 멈출 시간을 준다. */
	private void signal(ServerLevel level) {
		if (actionTime < AMBER || actionTime > RED_END || (actionTime - AMBER) % 5 != 0) {
			return;
		}
		for (Player p : players(level, position(), 30)) {
			Vec3 now = p.position(), before = last.put(p.getUUID(), now);
			if (before != null && actionTime > AMBER + 5 && now.subtract(before).horizontalDistance() > 0.25) {
				fx(Packets.FX_BOLT, now.add(0, 9, 0), now, 1);
				strike(level, p, 80, 0, 0.1);
			}
		}
	}
}
