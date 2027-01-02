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
 * 매표원. 무지개동산의 보스. 어깨의 회전목마에서 말을 풀어 달리게 하고, 등의 관람차를 돌려 객차를 던진다.
 * 불을 뿜을 때는 가슴의 창살이, 관람차가 도는 동안에는 등이 약하다.
 */
public final class Teller extends Boss {
	public static final int SLAM = 4, SWIPE = 5, HORSES = 6, WHEEL = 7, FURNACE = 8, RISE = 10, STAGGER = 11;
	public static final int SLAM_HIT = 28, SLAM_END = 66, SWIPE_HIT = 18, SWIPE_BACK = 35, SWIPE_END = 58, HORSES_ON = 24, HORSES_GAP = 22, HORSES_END = 104, WHEEL_ON = 18, WHEEL_OFF = 92, WHEEL_END = 110,
		FURNACE_ON = 24, FURNACE_OFF = 74, FURNACE_END = 96, RISE_HIT = 34, RISE_END = 64, BREAK_HIT = 36, BREAK_END = 72, STAGGER_END = 78;
	/** 말이 달리기 전에 길이 보이는 시간, 달리는 시간과 거리. */
	private static final int WARN = 16, RUN = 22;
	private static final double FAR = 27;
	private static final int FALL = 26;
	/** 약한 곳이 드러난 동안 이만큼(최대 체력의 비율) 맞으면 주저앉는다. */
	private static final float STUN = 0.075F;

	private record Horse(Vec3 from, Vec3 way, int at, Set<UUID> hit) {
	}

	private record Drop(Vec3 to, int at, boolean bolt) {
	}

	private final List<Horse> horses = new ArrayList<>();
	private final List<Drop> drops = new ArrayList<>();
	private int count;
	private float hurt;

	public Teller(EntityType<? extends Teller> type, Level level) {
		super(type, level);
	}

	public void rise() {
		act(RISE);
	}

	/** 정해진 행동을 바로 시킨다(시험용). */
	public void perform(int action) {
		act(action);
	}

	/** 가슴의 창살이 열려 있는가. */
	public boolean open() {
		return action() == FURNACE && actionTime >= FURNACE_ON - 10 && actionTime < FURNACE_OFF + 8;
	}

	/** 등의 관람차가 도는가. */
	public boolean spins() {
		return action() == WHEEL && actionTime >= WHEEL_ON - 8 && actionTime < WHEEL_OFF + 8;
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.teller(angleTo(attacker), open(), spins(), action() == STAGGER);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean weak = open() || spins();
		if (action() == RISE || !super.hurtServer(level, source, amount)) {
			return false;
		}
		hurt = weak ? hurt + amount : 0;
		if (weak && isAlive() && hurt > getMaxHealth() * STUN) {
			hurt = 0;
			fx(Packets.FX_SHATTER, position().add(facing().scale(open() ? 1.6 : -2)).add(0, 6.6, 0), position(), 5);
			act(STAGGER);
		}
		return true;
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		boolean second = phase() == 2;
		gallop(level);
		fall(level);
		if (!second && action() != RISE && getHealth() <= getMaxHealth() / 2) {
			second();
			return;
		}
		if (action() != IDLE) {
			getNavigation().stop();
		}
		if (second && action() != BREAK && tickCount % 46 == 0) {
			storm(level, t);
		}
		switch (action()) {
			case RISE -> {
				if (actionTime == RISE_HIT) {
					fx(Packets.FX_SLAM, position(), position(), 11);
					fx(Packets.FX_STORM, position().add(0, 46, 0), position().add(0, 11, 0), 0);
				}
				finish(RISE_END, 8);
			}
			case BREAK -> {
				if (actionTime == BREAK_HIT) {
					for (Player p : players(level, position(), 10)) {
						strike(level, p, 80, 1.7, 0.5);
					}
					fx(Packets.FX_NOVA, position(), position(), 10);
					fx(Packets.FX_STORM, position().add(0, 46, 0), position().add(0, 12, 0), 0);
				}
				finish(BREAK_END, 8);
			}
			case SLAM -> {
				turnUntil(t, SLAM_HIT - 6, 5);
				if (actionTime == SLAM_HIT) {
					Vec3 c = ground(level, position().add(facing().scale(4.4)));
					for (Player p : players(level, c, 4.4)) {
						strike(level, p, 250, 1.2, 0.6);
					}
					fx(Packets.FX_SLAM, c, c, 6);
					if (second) {
						// 2페이즈에서는 내려친 자리 둘레로 벼락이 둘러 떨어진다
						for (int k = 0; k < 6; k++) {
							double a = k * Math.PI / 3 + 0.4;
							mark(level, c.add(Math.cos(a) * 7.5, 0, Math.sin(a) * 7.5), 22, true);
						}
					}
				}
				finish(SLAM_END, second ? 10 : 20);
			}
			case SWIPE -> {
				turnUntil(t, SWIPE_HIT - 4, 6);
				if (actionTime == SWIPE_HIT || second && actionTime == SWIPE_BACK) {
					int side = actionTime == SWIPE_HIT ? 1 : -1;
					sweep(level, 8, 85, 180, 1.3, 0.35);
					fx(Packets.FX_RAKE, spot(side * 6.5, 4, 2), spot(side * -6, 2.2, 3.4), 1);
				} else if (second && actionTime > SWIPE_HIT + 3 && actionTime < SWIPE_BACK - 4) {
					turnTo(t.position(), 6);
				}
				finish(SWIPE_END, second ? 10 : 20);
			}
			case HORSES -> {
				turnUntil(t, HORSES_ON, 5);
				int wave = (actionTime - HORSES_ON) / HORSES_GAP;
				if (actionTime >= HORSES_ON && (actionTime - HORSES_ON) % HORSES_GAP == 0 && wave < (second ? 3 : 2)) {
					turnTo(t.position(), 30);
					release(level, t, wave, second);
				}
				finish(HORSES_END - (second ? 0 : 20), second ? 10 : 22);
			}
			case WHEEL -> {
				if (actionTime < WHEEL_ON) {
					turnTo(t.position(), 4);
				} else if (actionTime < WHEEL_OFF - 8 && (actionTime - WHEEL_ON) % (second ? 9 : 12) == 0) {
					int k = (actionTime - WHEEL_ON) / (second ? 9 : 12);
					List<Player> in = players(level, position(), 34);
					LivingEntity at = in.isEmpty() ? t : in.get(k % in.size());
					double a = k * 2.4, r = k % 3 == 2 ? 3.6 : 0;
					mark(level, at.position().add(at.getKnownMovement().multiply(9, 0, 9)).add(Math.cos(a) * r, 0, Math.sin(a) * r), FALL, false);
				}
				finish(WHEEL_END, second ? 12 : 26);
			}
			case FURNACE -> furnace(level, t, second);
			case STAGGER -> finish(STAGGER_END, 8);
			default -> {
				if (dist > 6) {
					getNavigation().moveTo(t, second ? 1.3 : 1);
				}
				turnTo(t.position(), 4.5F);
				if (rest == 0) {
					choose(t, dist);
				}
			}
		}
	}

	private void choose(LivingEntity t, float dist) {
		count++;
		if (count % 4 == 0) {
			act(WHEEL);
		} else if (count % 4 == 2) {
			act(dist < 13 ? FURNACE : HORSES);
		} else if (dist > 9) {
			act(HORSES);
		} else {
			act(count % 8 < 4 ? SLAM : SWIPE);
		}
	}

	/** 몸의 앞(f)·오른쪽(r)·위(y)로 떨어진 자리. */
	private Vec3 spot(double r, double y, double f) {
		Vec3 a = facing();
		return position().add(a.x * f - a.z * r, y, a.z * f + a.x * r);
	}

	private Vec3 ground(ServerLevel level, Vec3 at) {
		return level.clip(new ClipContext(at.add(0, 2, 0), at.add(0, -7, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
	}

	/** 말 한 줄을 부채꼴로 푼다. 바닥에 길이 먼저 보이고, 길과 길 사이는 비어 있다. */
	private void release(ServerLevel level, LivingEntity t, int wave, boolean second) {
		int n = second ? 5 : 3;
		for (int k = 0; k < n; k++) {
			double lane = k - (n - 1) / 2.0 + (wave % 2 == 0 ? 0 : 0.5);
			Vec3 way = facing().yRot((float) (-lane * 0.34)), from = ground(level, position().add(way.scale(3.2)));
			if (Math.abs(from.y - getY()) > 1.6) {
				from = new Vec3(from.x, getY(), from.z);
			}
			Vec3 end = level.clip(new ClipContext(from.add(0, 1.2, 0), from.add(0, 1.2, 0).add(way.scale(FAR)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation().add(0, -1.2, 0);
			fx(Packets.FX_LANE, from, end, WARN);
			horses.add(new Horse(from, way, tickCount + WARN, new HashSet<>()));
			fx(Packets.FX_HORSE, from, from.add(way.scale(FAR)), WARN);
		}
	}

	private void gallop(ServerLevel level) {
		horses.removeIf(h -> tickCount > h.at + RUN);
		for (Horse h : horses) {
			if (tickCount < h.at) {
				continue;
			}
			Vec3 at = h.from.add(h.way.scale(FAR * (tickCount - h.at) / RUN));
			for (Player p : players(level, at, 1.7)) {
				if (Math.abs(p.getY() - at.y) < 1.9 && h.hit.add(p.getUUID())) {
					strike(level, p, 160, 1.1, 0.5);
				}
			}
		}
	}

	/** 표시를 남기고 객차나 벼락을 떨어뜨린다. */
	private void mark(ServerLevel level, Vec3 to, int wait, boolean bolt) {
		Vec3 g = ground(level, to);
		fx(Packets.FX_MARK, g, g.add(bolt ? 2 : 2.8, 0, 0), wait);
		if (!bolt) {
			fx(Packets.FX_CABIN, position().add(facing().scale(-2)).add(0, 12, 0), g, wait);
		}
		drops.add(new Drop(g, tickCount + wait, bolt));
	}

	private void fall(ServerLevel level) {
		drops.removeIf(d -> {
			if (tickCount < d.at) {
				return false;
			}
			if (d.bolt) {
				fx(Packets.FX_STORM, d.to.add(5, 44, -4), d.to, 0);
			} else {
				fx(Packets.FX_SLAM, d.to, d.to, 3);
			}
			for (Player p : players(level, d.to, d.bolt ? 2 : 2.8)) {
				if (Math.abs(p.getY() - d.to.y) < 3) {
					strike(level, p, d.bolt ? 120 : 170, 0.6, 0.4);
				}
			}
			return true;
		});
	}

	/** 체력이 절반 아래면 하늘이 끼어든다. */
	private void storm(ServerLevel level, LivingEntity t) {
		List<Player> in = players(level, position(), 34);
		LivingEntity at = in.isEmpty() ? t : in.get(random.nextInt(in.size()));
		mark(level, at.position(), 24, true);
		double a = random.nextDouble() * Math.PI * 2;
		mark(level, at.position().add(Math.cos(a) * 5, 0, Math.sin(a) * 5), 30, true);
	}

	/** 창살을 열고 불을 뿜으며 천천히 돌아선다. 옆으로 돌면 닿지 않는다. */
	private void furnace(ServerLevel level, LivingEntity t, boolean second) {
		if (actionTime < FURNACE_ON) {
			turnTo(t.position(), 5);
		} else if (actionTime < FURNACE_OFF) {
			turnTo(t.position(), second ? 1.5F : 1);
			if (actionTime % 2 == 0) {
				Vec3 a = spot(0, 6.2, 2), b = spot(0, 0.6, 13);
				fx(Packets.FX_FLAME, a, b, 0);
			}
			if (actionTime % 6 == 0) {
				for (Player p : players(level, position(), 13.5)) {
					if (angleTo(p.position()) < 24 && hasLineOfSight(p)) {
						strike(level, p, 62, 0.35, 0.1);
					}
				}
			}
		}
		finish(FURNACE_END, second ? 10 : 22);
	}
}
