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
 * 군주. 하늘 교차로를 들어 올린 마지막 보스. 떠다니며 싸우고, 몸은 늘 갑주로 막혀 있다.
 * 가슴의 태양으로 길바닥을 그을 때만 속이 드러난다. 날개를 접으면 곧 길을 따라 내려꽂힌다.
 */
public final class Archon extends Boss {
	public static final int PALM = 4, FEATHERS = 5, BEAM = 6, DIVE = 7, HALO = 8, RISE = 10, STAGGER = 11;
	public static final int PALM_MARK = 10, PALM_HIT = 30, PALM_AGAIN = 50, PALM_END = 72, FEATHERS_ON = 24, FEATHERS_OFF = 84, FEATHERS_END = 104, BEAM_ON = 34, BEAM_OFF = 104, BEAM_END = 142,
		DIVE_LOCK = 30, DIVE_GO = 54, DIVE_OUT = 72, DIVE_END = 104, HALO_HIT = 26, HALO_END = 78, RISE_HIT = 70, RISE_END = 104, BREAK_HIT = 40, BREAK_END = 76, STAGGER_END = 92;
	private static final int FALL = 22, GAP = 15, BEAM_NEAR = 4, BEAM_FAR = 25;
	private static final double FLOAT = 1.2, ROAM = 15, HEART = 8.9;
	/** 태양이 열린 동안 이만큼(최대 체력의 비율) 맞으면 힘이 풀려 내려앉는다. */
	private static final float STUN = 0.055F, TURN = 1.4F;

	private record Drop(Vec3 to, int at, double r, float amount, boolean bolt) {
	}

	private final List<Drop> drops = new ArrayList<>();
	private final Set<UUID> struck = new HashSet<>();
	private Vec3 home, speed = Vec3.ZERO, from = Vec3.ZERO, land = Vec3.ZERO;
	private int count, side = 1;
	private float hurt;

	public Archon(EntityType<? extends Archon> type, Level level) {
		super(type, level);
		setNoGravity(true);
		noPhysics = true;
	}

	public void rise() {
		act(RISE);
	}

	/** 정해진 행동을 바로 시킨다(시험용). */
	public void perform(int action) {
		act(action);
	}

	public boolean open() {
		return action() == BEAM && actionTime >= BEAM_ON - 20 && actionTime < BEAM_END - 8;
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.archon(angleTo(attacker), open(), action() == STAGGER);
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
			fx(Packets.FX_SHATTER, heart(), position(), 5);
			act(STAGGER);
		}
		return true;
	}

	/** 가슴의 태양이 있는 자리. */
	private Vec3 heart() {
		return position().add(facing().scale(1.5)).add(0, HEART, 0);
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		if (home == null) {
			home = position();
		}
		fall(level);
		boolean second = phase() == 2;
		if (!second && action() != RISE && action() != DIVE && getHealth() <= getMaxHealth() / 2) {
			second();
			return;
		}
		if (second && action() != BREAK && tickCount % 46 == 0) {
			storm(level, t);
		}
		switch (action()) {
			case RISE -> {
				if (actionTime == RISE_HIT) {
					fx(Packets.FX_TEAR, home, home.add(0, 46, 0), 1);
				}
				hover(home, 0.2);
				finish(RISE_END, 10);
			}
			case BREAK -> {
				hover(home.add(0, 2, 0), 0.1);
				if (actionTime == BREAK_HIT) {
					for (Player p : players(level, position(), 9)) {
						strike(level, p, 80, 1.8, 0.5);
					}
					fx(Packets.FX_NOVA, home, home, 12);
					fx(Packets.FX_TEAR, home, home.add(0, 46, 0), 1);
				}
				finish(BREAK_END, 8);
			}
			case PALM -> palm(level, t, second);
			case FEATHERS -> feathers(level, t, second);
			case BEAM -> beam(level, t, second);
			case DIVE -> dive(level, t, second);
			case HALO -> halo(level, second);
			case STAGGER -> {
				hover(new Vec3(getX(), home.y - FLOAT, getZ()), 0.16);
				finish(STAGGER_END, 10);
			}
			default -> {
				Vec3 away = position().subtract(t.position()).multiply(1, 0, 1);
				double a = away.length() < 0.1 ? 0 : Math.atan2(away.z, away.x) + 0.35 * side;
				hover(t.position().add(Math.cos(a) * 7, 0, Math.sin(a) * 7), second ? 0.34 : 0.26);
				turnTo(t.position(), 5);
				if (rest == 0) {
					choose(t, dist, second);
				}
			}
		}
	}

	private void choose(LivingEntity t, float dist, boolean second) {
		count++;
		side = -side;
		int k = count % (second ? 6 : 5);
		act(k == 0 || second && k == 3 ? BEAM : k == 2 ? DIVE : k == 4 ? HALO : dist > 12 || k == 5 ? FEATHERS : PALM);
	}

	/** 떠서 그쪽으로 미끄러져 간다. 네거리 밖으로는 나가지 않고, 늘 길바닥 위에 뜬다. */
	private void hover(Vec3 want, double pace) {
		Vec3 off = want.subtract(home).multiply(1, 0, 1);
		if (off.length() > ROAM) {
			off = off.normalize().scale(ROAM);
		}
		glide(new Vec3(home.x + off.x, Math.clamp(want.y, home.y, home.y + 3) + FLOAT, home.z + off.z), pace);
	}

	private void glide(Vec3 to, double pace) {
		Vec3 step = to.subtract(position());
		speed = speed.lerp(step.length() > pace * 4 ? step.normalize().scale(pace) : step.scale(0.25), 0.16);
		put(position().add(speed));
	}

	private void put(Vec3 p) {
		setDeltaMovement(Vec3.ZERO);
		setPos(p.x, p.y, p.z);
	}

	// ---------------------------------------------------------------- 공격

	/** 손바닥으로 내려친다. 반으로 꺾인 뒤에는 다른 손이 이어서 떨어진다. */
	private void palm(ServerLevel level, LivingEntity t, boolean second) {
		int beat = actionTime < PALM_HIT ? 0 : 20;
		if (actionTime == PALM_MARK || second && actionTime == PALM_MARK + 20) {
			land = ground(level, t.position().add(t.getKnownMovement().multiply(6, 0, 6)));
			fx(Packets.FX_MARK, land, land.add(4, 0, 0), PALM_HIT - PALM_MARK);
		}
		if (actionTime < PALM_MARK || beat > 0 && actionTime < PALM_MARK + 20) {
			turnTo(t.position(), 7);
		}
		if (actionTime >= PALM_MARK && (actionTime < PALM_HIT || second && actionTime < PALM_AGAIN)) {
			hover(land.subtract(facing().scale(7.5)), 0.5);
			turnTo(land, 9);
		} else {
			hover(position(), 0.05);
		}
		if (actionTime == PALM_HIT || second && actionTime == PALM_AGAIN) {
			for (Player p : players(level, land, 4)) {
				if (p.getY() < land.y + 3) {
					strike(level, p, 250, 1.3, 0.6);
				}
			}
			fx(Packets.FX_SLAM, land, land, 6);
			fx(Packets.FX_SPIKE, land, land, 1);
		}
		finish(second ? PALM_END + 12 : PALM_END, second ? 8 : 18);
	}

	/** 날개를 펴고 깃을 하늘로 쏘아 올린다. 깃은 사람이 있던 자리와 그 둘레에 차례로 꽂힌다. */
	private void feathers(ServerLevel level, LivingEntity t, boolean second) {
		hover(position(), 0.05);
		turnTo(t.position(), 3);
		int k = actionTime - FEATHERS_ON;
		if (k >= 0 && actionTime < FEATHERS_OFF && k % (second ? 3 : 4) == 0) {
			int n = k / (second ? 3 : 4);
			List<Player> in = players(level, home, 34);
			LivingEntity at = in.isEmpty() ? t : in.get(n % in.size());
			double a = n * 2.4, r = n % 3 == 0 ? 0 : 3 + n % 4 * 2.2;
			Vec3 g = ground(level, at.position().add(at.getKnownMovement().multiply(10, 0, 10)).add(Math.cos(a) * r, 0, Math.sin(a) * r));
			if (g.y < home.y - 2) {
				return;
			}
			Vec3 f = facing(), out = new Vec3(-f.z, 0, f.x).scale(n % 2 == 0 ? 8 : -8);
			fx(Packets.FX_MARK, g, g.add(1.9, 0, 0), FALL);
			fx(Packets.FX_FEATHER, position().add(out).add(0, 14, 0), g, FALL);
			drops.add(new Drop(g, tickCount + FALL, 1.9, 140, false));
		}
		finish(FEATHERS_END, second ? 8 : 20);
	}

	/** 태양의 빛줄기로 길바닥을 부채꼴로 긋는다. 걸어서도 앞지를 수 있는 빠르기다. 등 뒤와 발밑은 안전하다. */
	private void beam(ServerLevel level, LivingEntity t, boolean second) {
		hover(home.add(facing().scale(-6)), 0.24);
		int half = (BEAM_OFF - BEAM_ON) / 2;
		if (actionTime < BEAM_ON - 6) {
			turnTo(t.position(), 6);
			if (actionTime == BEAM_ON - 7) {
				// 사람이 있는 쪽보다 조금 옆에서 긋기 시작한다
				turnBy(-side * TURN * half);
			}
		} else if (actionTime >= BEAM_ON && actionTime < BEAM_OFF) {
			int way = second && actionTime >= BEAM_ON + half ? -side : side;
			turnBy(way * TURN * (second ? 1.7F : 1));
			Vec3 f = facing(), a = heart(), b = ground(level, position().add(f.scale(BEAM_FAR)).multiply(1, 0, 1).add(0, home.y, 0));
			if (actionTime % 2 == 0) {
				fx(Packets.FX_SUN, a, new Vec3(b.x, home.y, b.z), actionTime);
			}
			if (actionTime % 4 == 0) {
				for (Player p : players(level, position(), BEAM_FAR)) {
					Vec3 d = p.position().subtract(position()).multiply(1, 0, 1);
					double along = d.dot(f), off = Math.abs(d.x * f.z - d.z * f.x);
					if (along > BEAM_NEAR && off < 1.3 && p.getY() < home.y + 3) {
						strike(level, p, 90, 0.35, 0.2);
					}
				}
			}
		}
		finish(BEAM_END, second ? 12 : 22);
	}

	private void turnBy(float deg) {
		setYRot(yBodyRot + deg);
		yBodyRot = getYRot();
		yHeadRot = yBodyRot;
	}

	/** 날개를 접고 솟구쳤다가 길을 따라 낮게 지나간다. 지나갈 길은 미리 표시된다. */
	private void dive(ServerLevel level, LivingEntity t, boolean second) {
		if (actionTime < DIVE_LOCK) {
			turnTo(t.position(), 6);
			Vec3 back = facing().scale(-16);
			glide(new Vec3(t.getX() + back.x, home.y + 11, t.getZ() + back.z), 0.9);
		} else if (actionTime == DIVE_LOCK) {
			struck.clear();
			from = position();
			Vec3 way = t.position().subtract(from).multiply(1, 0, 1).normalize();
			land = from.add(way.scale(36));
			for (int i = 0; i < 5; i++) {
				Vec3 g = ground(level, new Vec3(from.x, home.y + 1, from.z).add(way.scale(6 + i * 5.5)));
				if (g.y > home.y - 2) {
					fx(Packets.FX_MARK, g, g.add(3.4, 0, 0), DIVE_GO - DIVE_LOCK + 2 + i * 3);
				}
			}
		} else if (actionTime < DIVE_GO) {
			turnTo(land, 20);
		} else if (actionTime <= DIVE_OUT) {
			double k = (actionTime - DIVE_GO) / (double) (DIVE_OUT - DIVE_GO), dip = Math.sin(Math.PI * Math.min(1, k * 1.1 + 0.05));
			Vec3 p = from.lerp(land, k);
			put(new Vec3(p.x, home.y + 11 - 10.6 * Math.min(1, dip * 1.25), p.z));
			for (Player q : players(level, new Vec3(getX(), home.y, getZ()), 3.8)) {
				if (getY() < home.y + 5 && q.getY() < home.y + 7 && struck.add(q.getUUID())) {
					strike(level, q, 260, 1.9, 0.7);
				}
			}
			if (actionTime % 3 == 0 && getY() < home.y + 4) {
				Vec3 g = ground(level, position());
				if (g.y > home.y - 2) {
					fx(Packets.FX_SPIKE, g, g, actionTime);
				}
			}
			speed = Vec3.ZERO;
		} else {
			hover(t.position().add(position().subtract(t.position()).multiply(1, 0, 1).normalize().scale(9)), 0.6);
			turnTo(t.position(), 7);
		}
		finish(DIVE_END, second ? 8 : 18);
	}

	/** 허리의 고리가 바닥을 타고 퍼진다. 닿는 순간에 뛰면 넘는다. */
	private void halo(ServerLevel level, boolean second) {
		hover(position(), 0.05);
		int waves = second ? 3 : 2;
		for (int w = 0; w < waves; w++) {
			int k = actionTime - HALO_HIT - w * GAP;
			if (k == 0) {
				land = new Vec3(getX(), home.y, getZ());
				struck.clear();
				fx(Packets.FX_SLAM, land, land, 24);
			}
			if (k > 0 && k <= 30) {
				for (Player p : players(level, land, 25)) {
					double d = p.position().subtract(land).horizontalDistance();
					if (MobRules.ringHits(d, (k - 1) * 0.8, k * 0.8) && p.getY() < home.y + 0.7) {
						strike(level, p, 150, 0.9, 0.45);
					}
				}
			}
		}
		finish(HALO_END, second ? 8 : 18);
	}

	/** 반으로 꺾인 뒤에는 벌어진 하늘에서 번개가 떨어진다. */
	private void storm(ServerLevel level, LivingEntity t) {
		List<Player> in = players(level, home, 34);
		LivingEntity at = in.isEmpty() ? t : in.get(random.nextInt(in.size()));
		Vec3 g = ground(level, at.position().add(at.getKnownMovement().multiply(8, 0, 8)));
		if (g.y > home.y - 2) {
			fx(Packets.FX_MARK, g, g.add(2.6, 0, 0), 26);
			drops.add(new Drop(g, tickCount + 26, 2.6, 150, true));
		}
	}

	private void fall(ServerLevel level) {
		for (Drop d : List.copyOf(drops)) {
			if (tickCount < d.at) {
				continue;
			}
			drops.remove(d);
			if (d.bolt) {
				fx(Packets.FX_STORM, d.to.add(0, 44, 0), d.to, 1);
			} else {
				fx(Packets.FX_SHATTER, d.to.add(0, 0.6, 0), d.to, 2);
			}
			for (Player p : players(level, d.to, d.r)) {
				if (Math.abs(p.getY() - d.to.y) < 3) {
					strike(level, p, d.amount, 0.5, 0.35);
				}
			}
		}
	}

	private Vec3 ground(ServerLevel level, Vec3 at) {
		return level.clip(new ClipContext(new Vec3(at.x, home.y + 2.5, at.z), new Vec3(at.x, home.y - 6, at.z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
	}

	@Override
	protected double sight() {
		return 60;
	}

	@Override
	public boolean causeFallDamage(double d, float m, DamageSource s) {
		return false;
	}
}
