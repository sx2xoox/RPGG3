package kr.rift.mob;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import kr.rift.net.Packets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 지배인. 백화점 4층 행사장의 보스. 결정 손톱으로 바닥을 긁어 줄지어 결정을 세우고, 뛰어올라 내리찍는다.
 * 샹들리에를 떨어뜨리는 동안에는 두 팔을 들어 가슴의 화로가 훤히 드러난다. 그때가 쏠 때다.
 */
public final class Manager extends Boss {
	public static final int CLAW = 4, SWEEP = 5, LAMPS = 6, LEAP = 7, RISE = 8, STAGGER = 10;
	public static final int CLAW_HIT = 24, CLAW_END = 56, SWEEP_HIT = 19, SWEEP_BACK = 33, SWEEP_END = 58, LAMPS_ON = 26, LAMPS_OFF = 92, LAMPS_END = 108, LEAP_GO = 20, LEAP_HIT = 42, LEAP_END = 74, RISE_HIT = 14, RISE_END = 60,
		BREAK_HIT = 34, BREAK_END = 70, STAGGER_END = 70;
	private static final int FALL = 24;
	/** 화로가 열린 동안 이만큼(최대 체력의 비율) 맞으면 주저앉는다. */
	private static final float STUN = 0.07F;

	private record Lamp(Vec3 to, int at) {
	}

	private final List<Lamp> lamps = new ArrayList<>();
	private final Set<UUID> struck = new HashSet<>();
	private Vec3 from = Vec3.ZERO, land = Vec3.ZERO;
	private int count;
	private float hurt;

	public Manager(EntityType<? extends Manager> type, Level level) {
		super(type, level);
	}

	public void rise() {
		act(RISE);
	}

	/** 정해진 행동을 바로 시킨다(시험용). */
	public void perform(int action) {
		act(action);
	}

	public boolean open() {
		return action() == LAMPS && actionTime >= LAMPS_ON - 10 && actionTime < LAMPS_OFF + 8;
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.manager(angleTo(attacker), open(), action() == STAGGER);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean open = open();
		if (action() == RISE || !super.hurtServer(level, source, amount)) {
			return false;
		}
		hurt = open ? hurt + amount : 0;
		if (open && isAlive() && hurt > getMaxHealth() * STUN) {
			hurt = 0;
			fx(Packets.FX_SHATTER, position().add(facing().scale(1)).add(0, 5.6, 0), position(), 4);
			act(STAGGER);
		}
		return true;
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		drop(level);
		boolean second = phase() == 2;
		if (!second && action() != RISE && action() != LEAP && getHealth() <= getMaxHealth() / 2) {
			second();
			return;
		}
		if (action() != IDLE) {
			getNavigation().stop();
		}
		switch (action()) {
			case RISE -> {
				if (actionTime == RISE_HIT) {
					fx(Packets.FX_SLAM, position(), position(), 10);
					fx(Packets.FX_SHATTER, position().add(0, 8, 0), position(), 5);
				}
				finish(RISE_END, 8);
			}
			case BREAK -> {
				if (actionTime == BREAK_HIT) {
					for (Player p : players(level, position(), 9)) {
						strike(level, p, 70, 1.6, 0.5);
					}
					fx(Packets.FX_NOVA, position(), position(), 9);
				}
				finish(BREAK_END, 8);
			}
			case CLAW -> {
				turnUntil(t, CLAW_HIT - 6, 6);
				claw(level, second);
				finish(CLAW_END, second ? 10 : 20);
			}
			case SWEEP -> {
				turnUntil(t, SWEEP_HIT - 5, 6);
				if (actionTime == SWEEP_HIT || second && actionTime == SWEEP_BACK) {
					sweep(level, 7.5, 80, 170, 1.1, 0.35);
					rake(actionTime == SWEEP_HIT ? 1 : -1, true);
				} else if (second && actionTime > SWEEP_HIT + 3 && actionTime < SWEEP_BACK - 4) {
					turnTo(t.position(), 6);
				}
				finish(SWEEP_END, second ? 10 : 20);
			}
			case LAMPS -> {
				if (actionTime < LAMPS_ON) {
					turnTo(t.position(), 4);
				} else if (actionTime < LAMPS_OFF - 10 && (actionTime - LAMPS_ON) % (second ? 9 : 13) == 0) {
					hang(level, t, (actionTime - LAMPS_ON) / (second ? 9 : 13));
				}
				finish(LAMPS_END, second ? 12 : 24);
			}
			case LEAP -> leap(level, t, second);
			case STAGGER -> finish(STAGGER_END, 8);
			default -> {
				if (dist > 5.5F) {
					getNavigation().moveTo(t, second ? 1.35 : 1.05);
				}
				turnTo(t.position(), 5);
				if (rest == 0) {
					choose(t, dist, second);
				}
			}
		}
	}

	private void choose(LivingEntity t, float dist, boolean second) {
		count++;
		if (count % (second ? 3 : 4) == 0) {
			act(LAMPS);
		} else if (dist > 11 && hasLineOfSight(t) && Math.abs(t.getY() - getY()) < 2) {
			act(count % 2 == 0 ? LEAP : CLAW);
		} else if (dist < 7.5F) {
			act(count % 2 == 0 ? SWEEP : CLAW);
		} else if (hasLineOfSight(t)) {
			act(CLAW);
		}
	}

	/** 손톱이 바닥에 꽂히고, 그 앞으로 결정이 줄지어 솟는다. 줄 사이로 비켜서면 맞지 않는다. */
	private void claw(ServerLevel level, boolean second) {
		if (actionTime == CLAW_HIT) {
			struck.clear();
			Vec3 c = position().add(facing().scale(4.6));
			for (Player p : players(level, c, 2.8)) {
				if (struck.add(p.getUUID())) {
					strike(level, p, 230, 1, 0.5);
				}
			}
			fx(Packets.FX_SLAM, c, c, 3);
			rake(1, false);
		}
		int k = actionTime - CLAW_HIT;
		if (k < 1 || k > 9) {
			return;
		}
		for (int lane = second ? -2 : -1; lane <= (second ? 2 : 1); lane++) {
			Vec3 way = facing().yRot(lane * 0.3F), at = position().add(way.scale(5 + k * 1.6));
			Vec3 g = ground(level, at);
			if (Math.abs(g.y - getY()) > 1.5) {
				continue;
			}
			fx(Packets.FX_SPIKE, g, g, k + lane * 3 + 9);
			for (Player p : players(level, g, 1.25)) {
				if (Math.abs(p.getY() - g.y) < 1.6 && struck.add(p.getUUID())) {
					strike(level, p, 140, 0.5, 0.6);
				}
			}
		}
	}

	/** 손톱이 지나간 자리에 남는 불티. side 는 휘두르는 쪽. */
	private void rake(int side, boolean flat) {
		Vec3 f = facing(), r = new Vec3(-f.z, 0, f.x).scale(side);
		Vec3 a = position().add(r.scale(flat ? 5.4 : 3.6)).add(f.scale(flat ? 2 : 1)).add(0, flat ? 3.4 : 9, 0), b = position().add(r.scale(flat ? -5 : 0.6)).add(f.scale(flat ? 3 : 4.8)).add(0, flat ? 2 : 0.3, 0);
		fx(Packets.FX_RAKE, a, b, flat ? 1 : 0);
	}

	/** 사람 머리 위의 등을 차례로 떨어뜨린다. 표시가 차오를 때까지 그 자리에 있으면 맞는다. */
	private void hang(ServerLevel level, LivingEntity t, int k) {
		List<Player> in = players(level, position(), 34);
		LivingEntity at = in.isEmpty() ? t : in.get(k % in.size());
		double a = k * 2.4, r = k % 3 == 2 ? 3.4 : 0;
		Vec3 aim = at.position().add(at.getKnownMovement().multiply(8, 0, 8)).add(Math.cos(a) * r, 0, Math.sin(a) * r), g = ground(level, aim);
		Vec3 up = level.clip(new ClipContext(g.add(0, 1, 0), g.add(0, 11, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation().add(0, -0.8, 0);
		fx(Packets.FX_MARK, g, g.add(2.4, 0, 0), FALL);
		fx(Packets.FX_LAMP, up, g, FALL);
		lamps.add(new Lamp(g, tickCount + FALL));
	}

	private void drop(ServerLevel level) {
		lamps.removeIf(l -> {
			if (tickCount < l.at) {
				return false;
			}
			fx(Packets.FX_SHATTER, l.to.add(0, 0.7, 0), l.to, 3);
			for (Player p : players(level, l.to, 2.4)) {
				if (Math.abs(p.getY() - l.to.y) < 3) {
					strike(level, p, 150, 0.6, 0.35);
				}
			}
			return true;
		});
	}

	private Vec3 ground(ServerLevel level, Vec3 at) {
		return level.clip(new ClipContext(at.add(0, 1.5, 0), at.add(0, -6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
	}

	/** 내려앉을 자리를 정해 두고 뛴다. 표시 밖으로 나가면 피한다. */
	private void leap(ServerLevel level, LivingEntity t, boolean second) {
		if (actionTime < LEAP_GO) {
			turnTo(t.position(), 7);
		} else if (actionTime == LEAP_GO) {
			from = position();
			Vec3 way = t.position().subtract(from).multiply(1, 0, 1);
			land = stand(level, from.add(way.normalize().scale(Math.clamp(way.length() - 1, 3, 20))));
			fx(Packets.FX_MARK, land, land.add(5, 0, 0), LEAP_HIT - LEAP_GO);
		} else if (actionTime <= LEAP_HIT) {
			double k = (actionTime - LEAP_GO) / (double) (LEAP_HIT - LEAP_GO);
			Vec3 p = from.lerp(land, k).add(0, Math.sin(Math.PI * k) * 2.2, 0);
			setDeltaMovement(Vec3.ZERO);
			setPos(p.x, p.y, p.z);
			if (actionTime == LEAP_HIT) {
				for (Player q : players(level, land, 5)) {
					if (q.getY() < getY() + 2.5) {
						strike(level, q, 240, 1.4, 0.6);
					}
				}
				fx(Packets.FX_SLAM, land, land, second ? 8 : 6);
			}
		}
		finish(LEAP_END, second ? 10 : 20);
	}

	/** 몸이 벽에 끼지 않고 설 수 있는 자리. 목표에서 제자리 쪽으로 물러나며 찾는다. */
	private Vec3 stand(ServerLevel level, Vec3 want) {
		for (int i = 0; i <= 10; i++) {
			Vec3 p = want.lerp(from, i / 10.0), q = new Vec3(p.x, from.y, p.z);
			if (level.noCollision(this, getBoundingBox().move(q.subtract(position())).deflate(0.1)) && Math.abs(ground(level, q).y - from.y) < 1) {
				return q;
			}
		}
		return from;
	}
}
