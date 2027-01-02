package kr.rift.mob;

import java.util.ArrayList;
import java.util.List;
import kr.rift.net.Packets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 정예 변이 공통. 보스보다 작지만 밀리지 않고, 저마다 몸이 열리는 순간이 있다. */
public abstract class Elite extends RiftMob {
	/** 표시가 차면 떨어지는 것. */
	private record Fall(Vec3 to, int at, int kind, double r, float amount) {
	}

	private final List<Fall> falls = new ArrayList<>();

	protected Elite(EntityType<? extends Elite> type, Level level) {
		super(type, level);
	}

	/** 정해진 행동을 바로 시킨다(시험용). */
	public void perform(int action) {
		act(action);
	}

	/** 지금 약한 곳이 드러나 있는가. */
	public abstract boolean open();

	protected void finish(int at, int wait) {
		if (actionTime >= at) {
			rest = wait + random.nextInt(10);
			act(IDLE);
		}
	}

	/** 바닥에 표시를 남기고 그만큼 뒤에 떨어뜨린다. from 이 있으면 거기서 날아온다. */
	protected void mark(ServerLevel level, Vec3 to, int wait, int kind, double r, float amount, Vec3 from) {
		Vec3 g = ground(level, to);
		fx(Packets.FX_MARK, g, g.add(r, 0, 0), wait);
		if (from != null) {
			fx(kind == Packets.FX_SPIKE ? Packets.FX_FEATHER : Packets.FX_ROCK, from, g, wait);
		}
		falls.add(new Fall(g, tickCount + wait, kind, r, amount));
	}

	/** 표시가 찬 자리를 때린다. */
	protected void land(ServerLevel level, Vec3 sky) {
		falls.removeIf(f -> {
			if (tickCount < f.at) {
				return false;
			}
			fx(f.kind, f.kind == Packets.FX_STORM ? sky : f.to, f.to, f.kind == Packets.FX_SLAM ? (int) Math.round(f.r) : (int) (f.to.x * 7 + f.to.z * 3) & 15);
			for (Player p : players(level, f.to, f.r)) {
				if (Math.abs(p.getY() - f.to.y) < 3) {
					strike(level, p, f.amount, 0.5, 0.4);
				}
			}
			return true;
		});
	}

	protected Vec3 ground(ServerLevel level, Vec3 at) {
		return level.clip(new ClipContext(at.add(0, 1.5, 0), at.add(0, -7, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
	}

	protected LivingEntity pick(ServerLevel level, LivingEntity t, int k, double r) {
		List<Player> in = players(level, position(), r);
		return in.isEmpty() ? t : in.get(k % in.size());
	}

	/** 몸의 앞(f)·오른쪽(r)·위(y)로 떨어진 자리. */
	protected Vec3 spot(double r, double y, double f) {
		Vec3 a = facing();
		return position().add(a.x * f - a.z * r, y, a.z * f + a.x * r);
	}

	@Override
	protected double sight() {
		return 40;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean causeFallDamage(double d, float m, net.minecraft.world.damagesource.DamageSource s) {
		return false;
	}

	@Override
	public int deathLength() {
		return 46;
	}

	/** 이 몬스터가 부른 것까지 함께 치운다. */
	protected static void gone(List<? extends Entity> called) {
		called.forEach(Entity::discard);
	}
}
