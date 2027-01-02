package kr.rift.mob;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import kr.rift.net.Packets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 좌초선. 항만 야적장의 보스. 사슬은 땅을 쓸고 지나가므로 뛰어넘거나 컨테이너 뒤에 숨는다.
 * 숨어만 있으면 등의 크레인이 머리 위로 집게를 떨어뜨린다. 등의 결정이 늘 약점이고, 불을 뿜거나 사슬을 거둘 때 가슴의 화로가 열린다.
 */
public final class Wreck extends Boss {
	public static final int SWIPE = 4, STOMP = 5, WHIP = 6, GRAB = 7, VOLLEY = 8, BREATH = 10, RUSH = 11, STAGGER = 12, RISE = 13;
	public static final int SWIPE_HIT = 22, SWIPE_END = 50, STOMP_HIT = 28, STOMP_END = 58, WHIP_HIT = 32, WHIP_SWING = 18, WHIP_BACK = 62, WHIP_END = 92,
		GRAB_DROP = 24, GRAB_HIT = 36, GRAB_END = 66, VOLLEY_HIT = 26, VOLLEY_END = 62, BREATH_ON = 34, BREATH_OFF = 84, BREATH_END = 102,
		RUSH_GO = 36, RUSH_STOP = 70, RUSH_END = 88, STAGGER_END = 80, RISE_END = 84, BREAK_HIT = 36, BREAK_END = 74;
	/** 사슬이 지나가는 각도의 절반과 닿는 거리. */
	public static final float ARC = 115;
	public static final double CHAIN = 16;
	private static final double WAVE_SPEED = 0.85, WAVE_MAX = 18, RANGE = 44;
	private static final int FLIGHT = 26;

	private record Fall(Vec3 to, int at, double r, float amount) {
	}

	private final List<Fall> falls = new ArrayList<>();
	private final Set<UUID> struck = new HashSet<>();
	private int count;
	private double wave = -1;
	private Vec3 origin = Vec3.ZERO;
	/** 싸움터 한가운데. 돌진해도 여기서 너무 멀어지지 않는다. */
	public Vec3 home;

	public Wreck(EntityType<? extends Wreck> type, Level level) {
		super(type, level);
	}

	/** 땅을 가르고 일어선다. */
	public void rise() {
		act(RISE);
	}

	/** 정해진 행동을 바로 시킨다(시험용). */
	public void perform(int action) {
		act(action);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return action() != RISE && super.hurtServer(level, source, amount);
	}

	/** 사슬을 거두는 때. 두 번째 모습에서는 되돌아오는 사슬까지 지나간 뒤다. */
	private int spent() {
		return phase() == 2 ? WHIP_BACK + WHIP_SWING : WHIP_HIT + WHIP_SWING;
	}

	public boolean open() {
		return action() == BREATH && actionTime >= BREATH_ON - 8 && actionTime < BREATH_OFF + 10 || action() == WHIP && actionTime > spent() + 2;
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.wreck(angleTo(attacker), open(), action() == STAGGER);
	}

	@Override
	public List<AABB> parts() {
		Vec3 f = facing(), head = position().add(f.scale(3.4)), side = new Vec3(-f.z, 0, f.x).scale(5.3);
		return List.of(new AABB(head.x - 2.3, getY() + 12.4, head.z - 2.3, head.x + 2.3, getY() + 17, head.z + 2.3), arm(position().add(side)), arm(position().subtract(side)));
	}

	private static AABB arm(Vec3 c) {
		return new AABB(c.x - 1.1, c.y + 4.5, c.z - 1.1, c.x + 1.1, c.y + 13.5, c.z + 1.1);
	}

	@Override
	protected double sight() {
		return 60;
	}

	@Override
	public int deathLength() {
		return 90;
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		fall(level);
		wave(level);
		boolean second = phase() == 2;
		if (!second && action() != RISE && getHealth() <= getMaxHealth() / 2) {
			wave = -1;
			second();
			return;
		}
		if (action() != IDLE) {
			getNavigation().stop();
		}
		switch (action()) {
			case RISE -> {
				if (actionTime == 1 || actionTime == 20 || actionTime == 42) {
					fx(Packets.FX_SLAM, position(), position(), 9);
				} else if (actionTime == 62) {
					fx(Packets.FX_SLAM, position(), position(), 14);
				}
				finish(RISE_END, 10);
			}
			case BREAK -> {
				if (actionTime == BREAK_HIT) {
					for (Player p : players(level, position(), 12)) {
						strike(level, p, 60, 1.8, 0.5);
					}
					Vec3 c = position().add(facing().scale(2)).add(0, 11, 0);
					fx(Packets.FX_SHATTER, c, c, 9);
					fx(Packets.FX_SLAM, position(), position(), 12);
				}
				finish(BREAK_END, 10);
			}
			case SWIPE -> {
				turnUntil(t, SWIPE_HIT - 6, 5);
				if (actionTime == SWIPE_HIT) {
					sweep(level, 10.5, 80, 210, 1.3, 0.4);
					Vec3 c = position().add(facing().scale(6.5));
					fx(Packets.FX_SLAM, c, c, 4);
				}
				finish(SWIPE_END, second ? 12 : 22);
			}
			case STOMP -> {
				turnUntil(t, STOMP_HIT - 10, 5);
				if (actionTime == STOMP_HIT) {
					origin = position();
					wave = 2.5;
					fx(Packets.FX_SLAM, origin, origin, (int) WAVE_MAX);
				}
				if (second) {
					spikes(level);
				}
				finish(second ? STOMP_END + 10 : STOMP_END, second ? 14 : 26);
			}
			case WHIP -> {
				turnUntil(t, WHIP_HIT - 10, 5);
				if (actionTime == WHIP_HIT || second && actionTime == WHIP_BACK) {
					struck.clear();
				}
				swing(level, actionTime - WHIP_HIT, 1);
				if (second) {
					swing(level, actionTime - WHIP_BACK, -1);
				}
				finish(second ? WHIP_END + WHIP_BACK - WHIP_HIT : WHIP_END, 6);
			}
			case GRAB -> {
				turnUntil(t, GRAB_DROP, 3);
				if (actionTime == GRAB_DROP || second && (actionTime == GRAB_DROP + 9 || actionTime == GRAB_DROP + 18)) {
					Vec3 to = ground(level, t, 8);
					int wait = GRAB_HIT - GRAB_DROP + 12;
					fx(Packets.FX_MARK, to, to.add(3.4, 0, 0), wait);
					fx(Packets.FX_CLAW, to.add(0, 26, 0), to, wait);
					falls.add(new Fall(to, tickCount + wait, 3.4, 190));
				}
				finish(second ? GRAB_END + 14 : GRAB_END, second ? 12 : 22);
			}
			case VOLLEY -> {
				turnUntil(t, VOLLEY_HIT - 4, 6);
				int k = (actionTime - VOLLEY_HIT) / 7;
				if (actionTime >= VOLLEY_HIT && (actionTime - VOLLEY_HIT) % 7 == 0 && k < (second ? 5 : 3)) {
					double a = k * 2.4 + tickCount, r = k == 0 ? 0 : 4 + k % 2 * 2;
					Vec3 to = ground(level, t, 12).add(Math.cos(a) * r, 0, Math.sin(a) * r);
					Vec3 from = position().add(new Vec3(-facing().z, 0, facing().x).scale(k % 2 == 0 ? 4.6 : -4.6)).add(0, 14, 0);
					fx(Packets.FX_CRATE, from, to, FLIGHT);
					fx(Packets.FX_MARK, to, to.add(3, 0, 0), FLIGHT);
					falls.add(new Fall(to, tickCount + FLIGHT, 3, 150));
				}
				finish(VOLLEY_END, second ? 12 : 24);
			}
			case BREATH -> breath(level, t, second);
			case RUSH -> rush(level, t, second);
			case STAGGER -> finish(STAGGER_END, 8);
			default -> {
				if (dist > 8.5F) {
					getNavigation().moveTo(t, second ? 1.25 : 1);
				}
				turnTo(t.position(), 3.5F);
				if (rest == 0) {
					choose(t, dist, second);
				}
			}
		}
	}

	private void choose(LivingEntity t, float dist, boolean second) {
		if (dist > RANGE) {
			return;
		}
		count++;
		boolean high = t.getY() > getY() + 2.5, sees = hasLineOfSight(t);
		if (high || !sees) {
			act(count % 2 == 0 ? VOLLEY : GRAB);
		} else if (dist > 18) {
			act(count % 3 == 0 ? RUSH : count % 3 == 1 ? GRAB : VOLLEY);
		} else if (dist > 10.5F) {
			act(count % 4 == 0 ? RUSH : count % 4 == 1 ? WHIP : count % 4 == 2 ? BREATH : GRAB);
		} else if (angleTo(t.position()) > 80) {
			act(STOMP);
		} else {
			act(count % 5 == 0 ? BREATH : count % 5 == 3 ? WHIP : count % 2 == 0 ? STOMP : SWIPE);
		}
	}

	/** 몸을 중심으로 사슬이 한 바퀴의 3분의 2쯤 쓸고 지나간다. 발이 떠 있거나 벽 뒤에 있으면 맞지 않는다. */
	private void swing(ServerLevel level, int k, int side) {
		if (k < 0 || k >= WHIP_SWING) {
			return;
		}
		float before = side * (-ARC + 2 * ARC * k / WHIP_SWING), now = side * (-ARC + 2 * ARC * (k + 1) / WHIP_SWING);
		if (k % 2 == 0) {
			Vec3 to = position().add(Vec3.directionFromRotation(0, yBodyRot + now).scale(CHAIN)).add(0, 0.4, 0);
			fx(Packets.FX_CHAIN, position().add(Vec3.directionFromRotation(0, yBodyRot + now).scale(5)).add(0, 1.2, 0), to, 1);
		}
		for (Player p : players(level, position(), CHAIN)) {
			float want = (float) (Mth.atan2(p.getZ() - getZ(), p.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
			if (struck.contains(p.getUUID()) || !MobRules.swept(Mth.wrapDegrees(want - yBodyRot), before, now) || !p.onGround() || p.getY() > getY() + 1.6) {
				continue;
			}
			Vec3 low = position().add(0, 1, 0), at = p.position().add(0, 0.6, 0);
			if (level.clip(new ClipContext(low, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
				struck.add(p.getUUID());
				strike(level, p, 200, 1.1, 0.5);
			}
		}
	}

	private void breath(ServerLevel level, LivingEntity t, boolean second) {
		if (actionTime < BREATH_ON) {
			turnTo(t.position(), 4);
		} else if (actionTime < BREATH_OFF) {
			turnTo(t.position(), second ? 1.8F : 1.3F);
			if (actionTime % 3 == 0) {
				fx(Packets.FX_FLAME, position().add(facing().scale(5.6)).add(0, 13.2, 0), position().add(facing().scale(18)).add(0, 0.6, 0), 1);
			}
			if ((actionTime - BREATH_ON) % 10 == 4) {
				for (Player p : players(level, position(), 19)) {
					double d = p.position().subtract(position()).horizontalDistance();
					if (d > 4 && angleTo(p.position()) < 22 && hasLineOfSight(p)) {
						strike(level, p, 85, 0.25, 0.1);
					}
				}
			}
		}
		finish(BREATH_END, second ? 12 : 24);
	}

	/** 무한궤도로 밀고 나간다. 컨테이너에 박으면 비틀거린다. */
	private void rush(ServerLevel level, LivingEntity t, boolean second) {
		if (actionTime < RUSH_GO - 12) {
			turnTo(t.position(), 5);
		} else if (actionTime == RUSH_GO - 12) {
			struck.clear();
			fx(Packets.FX_LANE, position(), position().add(facing().scale(28)), 12);
		} else if (actionTime >= RUSH_GO && actionTime < RUSH_STOP) {
			Vec3 v = facing().scale(second ? 1 : 0.85), next = position().add(facing().scale(7));
			if (home != null && next.subtract(home).horizontalDistance() > RANGE - 6 && next.distanceTo(home) > position().distanceTo(home)) {
				actionTime = RUSH_STOP;
				return;
			}
			setDeltaMovement(v.x, getDeltaMovement().y, v.z);
			for (Player p : players(level, position().add(facing().scale(1.8)), 4.4)) {
				if (struck.add(p.getUUID())) {
					strike(level, p, 280, 2, 0.6);
				}
			}
			if (horizontalCollision && actionTime > RUSH_GO + 4) {
				Vec3 c = position().add(facing().scale(4));
				fx(Packets.FX_SLAM, c, c, 9);
				fx(Packets.FX_SHATTER, c.add(0, 5, 0), c.add(0, 5, 0), 6);
				setDeltaMovement(Vec3.ZERO);
				act(STAGGER);
				return;
			}
		}
		finish(RUSH_END, second ? 12 : 24);
	}

	/** 두 번째 모습: 발을 구르면 세 갈래로 결정이 솟는다. */
	private void spikes(ServerLevel level) {
		int i = actionTime - STOMP_HIT - 6;
		if (i < 0 || i >= 16) {
			return;
		}
		for (int k = -1; k <= 1; k++) {
			Vec3 c = origin.add(Vec3.directionFromRotation(0, yBodyRot + k * 38).scale(4 + i * 1.15));
			fx(Packets.FX_SPIKE, c, c, i);
			for (Player p : players(level, c, 1.4)) {
				if (p.getY() < c.y + 1.2) {
					strike(level, p, 130, 0.4, 0.7);
				}
			}
		}
	}

	private Vec3 ground(ServerLevel level, LivingEntity t, int lead) {
		Vec3 aim = t.position().add(t.getKnownMovement().multiply(lead, 0, lead));
		return level.clip(new ClipContext(aim.add(0, 1, 0), aim.add(0, -10, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
	}

	private void fall(ServerLevel level) {
		falls.removeIf(r -> {
			if (tickCount < r.at) {
				return false;
			}
			fx(Packets.FX_SLAM, r.to, r.to, 4);
			for (Player p : players(level, r.to, r.r)) {
				if (Math.abs(p.getY() - r.to.y) < 3) {
					strike(level, p, r.amount, 0.9, 0.45);
				}
			}
			return true;
		});
	}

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
}
