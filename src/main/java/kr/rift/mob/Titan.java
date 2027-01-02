package kr.rift.mob;

import java.util.ArrayList;
import java.util.List;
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
 * 바위거인. 길 끝에 버티고 서서 움직이지 않는다. 바위를 던지고, 가슴의 핵으로 길을 훑는다.
 * 핵을 연 동안이 쏠 때다. 광선은 건물 뒤로 피할 수 있고, 발밑으로 파고들면 땅을 구른다.
 */
public final class Titan extends Boss {
	public static final int THROW = 4, BEAM = 5, STOMP = 6, RISE = 7;
	public static final int THROW_HIT = 26, THROW_END = 70, BEAM_ON = 34, BEAM_OFF = 88, BEAM_END = 118, STOMP_HIT = 30, STOMP_END = 62, RISE_END = 100, BREAK_HIT = 36, BREAK_END = 80;
	/** 발밑에서 가슴의 핵까지의 높이와 앞으로 나온 길이. */
	public static final double CORE = 17.4, OUT = 4.6;
	private static final int FLIGHT = 32;
	private static final double WAVE_SPEED = 0.9, WAVE_MAX = 24, NEAR = 17;

	private record Fall(Vec3 to, int at) {
	}

	private final List<Fall> falls = new ArrayList<>();
	private int count;
	private double wave = -1;
	private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;

	public Titan(EntityType<? extends Titan> type, Level level) {
		super(type, level);
	}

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

	/** 가슴이 열려 핵이 드러난 동안. */
	public boolean open() {
		return action() == BEAM && actionTime >= BEAM_ON - 14 && actionTime < BEAM_OFF + 20;
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.titan(open());
	}

	public Vec3 core() {
		return position().add(facing().scale(OUT)).add(0, CORE, 0);
	}

	@Override
	protected double sight() {
		return 84;
	}

	@Override
	public int deathLength() {
		return 110;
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
		switch (action()) {
			case RISE -> {
				turnTo(t.position(), 1.5F);
				if (actionTime == 1 || actionTime == 30 || actionTime == 56) {
					fx(Packets.FX_SLAM, position(), position(), 12);
				}
				finish(RISE_END, 10);
			}
			case BREAK -> {
				if (actionTime == BREAK_HIT) {
					fx(Packets.FX_SHATTER, core(), core(), 9);
					fx(Packets.FX_SLAM, position(), position(), 14);
				}
				finish(BREAK_END, 10);
			}
			case THROW -> {
				turnUntil(t, THROW_HIT, 3);
				int k = actionTime - THROW_HIT;
				if (k >= 0 && k % 6 == 0 && k / 6 < (second ? 5 : 3)) {
					hurl(level, t, k / 6);
				}
				finish(THROW_END, second ? 12 : 26);
			}
			case BEAM -> beam(level, t, second);
			case STOMP -> {
				turnUntil(t, STOMP_HIT - 8, 4);
				if (actionTime == STOMP_HIT) {
					wave = 4;
					fx(Packets.FX_SLAM, position(), position(), (int) WAVE_MAX);
				}
				finish(STOMP_END, second ? 12 : 22);
			}
			default -> {
				turnTo(t.position(), 2.5F);
				if (rest == 0) {
					count++;
					act(dist < NEAR && count % 3 != 0 ? STOMP : count % 2 == 0 ? BEAM : THROW);
				}
			}
		}
	}

	/** 사람마다 하나씩, 남으면 그 둘레로 던진다. */
	private void hurl(ServerLevel level, LivingEntity t, int k) {
		List<Player> in = players(level, t.position(), 30);
		LivingEntity at = in.isEmpty() ? t : in.get(k % in.size());
		double a = k * 2.4 + tickCount, r = k < Math.max(1, in.size()) ? 0 : 3.5 + k % 2 * 2;
		Vec3 aim = at.position().add(at.getKnownMovement().multiply(14, 0, 14)).add(Math.cos(a) * r, 0, Math.sin(a) * r), land = ground(level, aim);
		Vec3 hand = position().add(new Vec3(-facing().z, 0, facing().x).scale(k % 2 == 0 ? 6 : -6)).add(0, 21, 0);
		fx(Packets.FX_ROCK, hand, land, FLIGHT);
		fx(Packets.FX_MARK, land, land.add(3.2, 0, 0), FLIGHT);
		falls.add(new Fall(land, tickCount + FLIGHT));
	}

	private Vec3 ground(ServerLevel level, Vec3 at) {
		return level.clip(new ClipContext(at.add(0, 2, 0), at.add(0, -10, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
	}

	/** 노린 사람의 한쪽에서 시작해 발밑을 지나 반대쪽까지 긋는다. 시작하기 전에 지나갈 자리를 바닥에 띄운다. */
	private void beam(ServerLevel level, LivingEntity t, boolean second) {
		if (actionTime < BEAM_ON - 20) {
			turnTo(t.position(), 3);
		} else if (actionTime == BEAM_ON - 20) {
			Vec3 way = t.position().subtract(position()).multiply(1, 0, 1).normalize().yRot(count % 4 < 2 ? 0.5F : -0.5F);
			from = ground(level, t.position().subtract(way.scale(11)));
			to = ground(level, t.position().add(way.scale(11)));
			fx(Packets.FX_LANE, from, to, 18);
		} else if (actionTime >= BEAM_ON && actionTime < BEAM_OFF) {
			double k = (actionTime - BEAM_ON) / (double) (BEAM_OFF - BEAM_ON);
			// 두 번째 모습에서는 되돌아오며 한 번 더 긋는다
			k = second ? 1 - Math.abs(1 - 2 * k) : k;
			Vec3 aim = from.lerp(to, k).add(0, 0.1, 0), a = core();
			Vec3 end = level.clip(new ClipContext(a, aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
			if (actionTime % 2 == 0) {
				fx(Packets.FX_RAY, a, end, 1);
			}
			if (actionTime % 6 == 0) {
				fx(Packets.FX_SLAM, end, end, 1);
			}
			if (actionTime % 4 == 0 && end.distanceToSqr(aim) < 4) {
				for (Player p : players(level, end, 1.9)) {
					strike(level, p, 95, 0.3, 0.15);
				}
			}
		}
		finish(BEAM_END, second ? 12 : 24);
	}

	private void fall(ServerLevel level) {
		falls.removeIf(r -> {
			if (tickCount < r.at) {
				return false;
			}
			fx(Packets.FX_SLAM, r.to, r.to, 4);
			for (Player p : players(level, r.to, 3.2)) {
				if (Math.abs(p.getY() - r.to.y) < 3) {
					strike(level, p, 150, 0.9, 0.45);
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
		for (Player p : players(level, position(), wave)) {
			if (p.onGround() && MobRules.ringHits(p.position().subtract(position()).horizontalDistance(), before, wave)) {
				strike(level, p, 140, 0.6, 0.5);
			}
		}
		if (wave > WAVE_MAX) {
			wave = -1;
		}
	}
}
