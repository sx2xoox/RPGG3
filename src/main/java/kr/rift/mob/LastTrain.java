package kr.rift.mob;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import kr.rift.net.Packets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 막차. 폐역 깊은 곳의 보스. 경적을 울리고 돌진하며, 멀리 있으면 콘크리트를 던진다.
 * 등뼈와 환풍기 뒤쪽이 늘 약점이고, 불을 뿜는 동안에는 벌린 입이 더 약하다. 돌진하다 벽에 박으면 크게 비틀거린다.
 */
public final class LastTrain extends Boss {
	public static final int PUNCH = 4, SWEEP = 5, THROW = 6, CHARGE = 7, BREATH = 8, STAGGER = 10, STEAM = 11;
	public static final int PUNCH_HIT = 25, PUNCH_END = 52, SWEEP_HIT = 20, SWEEP_END = 44, THROW_HIT = 28, THROW_END = 56, CHARGE_GO = 38, CHARGE_END = 66, CHARGE_REST = 84,
		BREATH_ON = 30, BREATH_OFF = 78, BREATH_END = 94, STAGGER_END = 74, STEAM_HIT = 24, STEAM_END = 44, BREAK_HIT = 34, BREAK_END = 70;
	private static final int FLIGHT = 20;

	private record Rock(Vec3 to, int at) {
	}

	private final List<Rock> rocks = new ArrayList<>();
	private final Set<UUID> struck = new HashSet<>();
	private int count;

	public LastTrain(EntityType<? extends LastTrain> type, Level level) {
		super(type, level);
	}

	@Override
	public float taken(Vec3 attacker) {
		boolean open = action() == BREATH && actionTime >= BREATH_ON - 8 && actionTime < BREATH_OFF + 8;
		return MobRules.lastTrain(angleTo(attacker), open, action() == STAGGER);
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		fall(level);
		boolean second = phase() == 2;
		if (!second && getHealth() <= getMaxHealth() / 2) {
			second();
			return;
		}
		if (action() != IDLE) {
			getNavigation().stop();
		}
		switch (action()) {
			case BREAK -> {
				if (actionTime == BREAK_HIT) {
					for (Player p : players(level, position(), 10)) {
						strike(level, p, 60, 1.7, 0.5);
					}
					fx(Packets.FX_SLAM, position(), position(), 10);
				}
				finish(BREAK_END, 10);
			}
			case PUNCH -> {
				turnUntil(t, PUNCH_HIT - 7, 5);
				if (actionTime == PUNCH_HIT) {
					Vec3 c = position().add(facing().scale(5.6));
					for (Player p : players(level, c, 3.6)) {
						strike(level, p, 240, 1.2, 0.5);
					}
					fx(Packets.FX_SLAM, c, c, 4);
				}
				finish(PUNCH_END, second ? 12 : 22);
			}
			case SWEEP -> {
				turnUntil(t, SWEEP_HIT - 6, 6);
				if (actionTime == SWEEP_HIT) {
					sweep(level, 9, 85, 180, 1.2, 0.35);
				}
				finish(SWEEP_END, second ? 12 : 22);
			}
			case THROW -> {
				turnUntil(t, THROW_HIT - 4, 6);
				if (actionTime == THROW_HIT || second && actionTime == THROW_HIT + 8) {
					toss(level, t, actionTime == THROW_HIT ? 1 : -1);
				}
				finish(THROW_END, second ? 16 : 28);
			}
			case CHARGE -> charge(level, t, second);
			case BREATH -> {
				if (actionTime < BREATH_ON) {
					turnTo(t.position(), 4);
				} else if (actionTime < BREATH_OFF) {
					turnTo(t.position(), second ? 2 : 1.5F);
					if (actionTime % 3 == 0) {
						Vec3 mouth = position().add(facing().scale(3.6)).add(0, 6.6, 0);
						fx(Packets.FX_FLAME, mouth, position().add(facing().scale(13)).add(0, 0.6, 0), 1);
					}
					if ((actionTime - BREATH_ON) % 10 == 4) {
						for (Player p : players(level, position(), 13.5)) {
							double d = p.position().subtract(position()).horizontalDistance();
							if (d > 2.5 && angleTo(p.position()) < 24 && hasLineOfSight(p)) {
								strike(level, p, 80, 0.25, 0.1);
							}
						}
					}
				}
				finish(BREATH_END, second ? 14 : 26);
			}
			case STEAM -> {
				if (actionTime == 1) {
					fx(Packets.FX_MARK, position(), position().add(8, 0, 0), STEAM_HIT);
				} else if (actionTime == STEAM_HIT) {
					for (Player p : players(level, position(), 8)) {
						strike(level, p, 110, 1.9, 0.45);
					}
					fx(Packets.FX_NOVA, position(), position(), 8);
				}
				finish(STEAM_END, second ? 12 : 22);
			}
			case STAGGER -> finish(STAGGER_END, 8);
			default -> {
				if (dist > 6.5F) {
					getNavigation().moveTo(t, second ? 1.3 : 1);
				}
				turnTo(t.position(), 4);
				if (rest == 0) {
					choose(t, dist, second);
				}
			}
		}
	}

	/** 정해진 행동을 바로 시킨다(시험용). */
	public void perform(int action) {
		act(action);
	}

	private void choose(LivingEntity t, float dist, boolean second) {
		boolean high = t.getY() > getY() + 3, sees = hasLineOfSight(t);
		if (!sees && !high || dist > 34) {
			return;
		}
		count++;
		if (high || dist > 15) {
			act(!high && count % 2 == 0 ? CHARGE : THROW);
		} else if (dist < 6 && angleTo(t.position()) > 75) {
			act(STEAM);
		} else if (dist < 9) {
			act(second && count % 4 == 0 ? BREATH : count % 5 == 0 ? STEAM : count % 2 == 0 ? PUNCH : SWEEP);
		} else {
			act(count % 3 == 0 ? CHARGE : count % 3 == 1 ? BREATH : THROW);
		}
	}

	/** 경적 → 길 표시 → 돌진. 벽에 박으면 비틀거린다. */
	private void charge(ServerLevel level, LivingEntity t, boolean second) {
		if (actionTime < CHARGE_GO - 12) {
			turnTo(t.position(), 5);
		} else if (actionTime == CHARGE_GO - 12) {
			struck.clear();
			fx(Packets.FX_LANE, position(), position().add(facing().scale(26)), 12);
		} else if (actionTime >= CHARGE_GO && actionTime < CHARGE_END) {
			Vec3 v = facing().scale(second ? 1.05 : 0.9);
			setDeltaMovement(v.x, getDeltaMovement().y, v.z);
			for (Player p : players(level, position().add(facing().scale(1.6)), 3.4)) {
				if (struck.add(p.getUUID())) {
					strike(level, p, 270, 2, 0.6);
				}
			}
			if (horizontalCollision && actionTime > CHARGE_GO + 4) {
				Vec3 c = position().add(facing().scale(3));
				fx(Packets.FX_SLAM, c, c, 7);
				fx(Packets.FX_SHATTER, c.add(0, 5, 0), c.add(0, 5, 0), 5);
				setDeltaMovement(Vec3.ZERO);
				act(STAGGER);
				return;
			}
		}
		finish(CHARGE_REST, second ? 12 : 24);
	}

	private void toss(ServerLevel level, LivingEntity t, int side) {
		Vec3 aim = t.position().add(t.getKnownMovement().multiply(10, 0, 10));
		Vec3 to = level.clip(new ClipContext(aim.add(0, 1, 0), aim.add(0, -10, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
		Vec3 from = position().add(facing().scale(3)).add(facing().yRot((float) Math.PI / 2).scale(-side * 2.6)).add(0, 8, 0);
		fx(Packets.FX_ROCK, from, to, FLIGHT);
		fx(Packets.FX_MARK, to, to.add(3, 0, 0), FLIGHT);
		rocks.add(new Rock(to, tickCount + FLIGHT));
	}

	private void fall(ServerLevel level) {
		rocks.removeIf(r -> {
			if (tickCount < r.at) {
				return false;
			}
			fx(Packets.FX_SLAM, r.to, r.to, 3);
			for (Player p : players(level, r.to, 3)) {
				if (Math.abs(p.getY() - r.to.y) < 3) {
					strike(level, p, 170, 0.9, 0.45);
				}
			}
			return true;
		});
	}
}
