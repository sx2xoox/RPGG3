package kr.rift.mob;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import kr.rift.net.Packets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 정예 사냥개. 멀리서 덮치고, 등의 결정을 쏘아 올린다. 덮친 뒤 숨을 고르는 동안 가슴의 화로가 벌어진다. */
public final class Alpha extends Elite {
	public static final int POUNCE = 4, RAKE = 5, VOLLEY = 6, HOWL = 7;
	public static final int POUNCE_GO = 20, POUNCE_HIT = 34, POUNCE_END = 78, RAKE_HIT = 13, RAKE_BACK = 25, RAKE_END = 44, VOLLEY_ON = 16, VOLLEY_END = 62, HOWL_HIT = 18, HOWL_END = 46;
	private final Set<UUID> struck = new HashSet<>();
	private Vec3 from = Vec3.ZERO, land = Vec3.ZERO;
	private int count, side = 1;
	private boolean howled;

	public Alpha(EntityType<? extends Alpha> type, Level level) {
		super(type, level);
	}

	@Override
	public boolean open() {
		return action() == POUNCE && actionTime > POUNCE_HIT + 4 && actionTime < POUNCE_END - 6;
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.alpha(angleTo(attacker), open());
	}

	/** 머리와 엉덩이는 가운데 상자 밖으로 나온다. */
	@Override
	public List<AABB> parts() {
		Vec3 h = spot(0, 3.5, 3.3), b = spot(0, 2.6, -2.2);
		return List.of(AABB.ofSize(h, 2, 2.2, 2), AABB.ofSize(b, 2.4, 4, 2.4));
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		land(level, position());
		if (action() != IDLE) {
			getNavigation().stop();
		}
		switch (action()) {
			case POUNCE -> pounce(level, t);
			case RAKE -> {
				if (actionTime < RAKE_HIT - 4 || actionTime > RAKE_HIT + 2 && actionTime < RAKE_BACK - 4) {
					turnTo(t.position(), 9);
				} else if (actionTime == RAKE_HIT - 2 || actionTime == RAKE_BACK - 2) {
					setDeltaMovement(facing().scale(0.5).add(0, 0.05, 0));
				}
				if (actionTime == RAKE_HIT || actionTime == RAKE_BACK) {
					int s = actionTime == RAKE_HIT ? 1 : -1;
					sweep(level, 6.2, 70, 130, 0.9, 0.25);
					fx(Packets.FX_RAKE, spot(3 * s, 3.4, 3), spot(-2.6 * s, 0.8, 4.4), 1);
				}
				finish(RAKE_END, 16);
			}
			case VOLLEY -> {
				turnTo(t.position(), 3);
				int k = actionTime - VOLLEY_ON;
				if (k >= 0 && k < 30 && k % 5 == 0) {
					LivingEntity at = pick(level, t, k / 5, 30);
					double a = k * 1.7, r = k % 10 == 0 ? 0 : 2.6;
					mark(level, at.position().add(at.getKnownMovement().multiply(8, 0, 8)).add(Math.cos(a) * r, 0, Math.sin(a) * r), 22, Packets.FX_SPIKE, 1.8, 110, spot(0, 7, -0.5));
				}
				finish(VOLLEY_END, 18);
			}
			case HOWL -> {
				if (actionTime == HOWL_HIT) {
					fx(Packets.FX_NOVA, position(), position(), 8);
					for (Player p : players(level, position(), 7)) {
						strike(level, p, 50, 1.5, 0.35);
					}
					for (int s = -1; s <= 1; s += 2) {
						call(level, spot(3.4 * s, 0, 1), t);
					}
				}
				finish(HOWL_END, 10);
			}
			default -> {
				if (!howled && getHealth() < getMaxHealth() * 0.55F) {
					howled = true;
					act(HOWL);
					return;
				}
				if (dist > 9 || !hasLineOfSight(t)) {
					getNavigation().moveTo(t, 1.25);
				} else {
					// 옆으로 돌며 틈을 본다
					Vec3 out = position().subtract(t.position()).multiply(1, 0, 1).normalize(), goal = t.position().add(out.yRot(side * 0.6F).scale(7));
					if (tickCount % 8 == 0 && !getNavigation().moveTo(goal.x, t.getY(), goal.z, 1)) {
						side = -side;
					}
				}
				turnTo(t.position(), 7);
				if (rest == 0 && hasLineOfSight(t)) {
					count++;
					if (dist < 6) {
						act(count % 4 == 0 ? VOLLEY : RAKE);
					} else if (dist < 18) {
						act(count % 3 == 0 ? VOLLEY : POUNCE);
					}
				}
			}
		}
	}

	private void pounce(ServerLevel level, LivingEntity t) {
		if (actionTime < POUNCE_GO - 2) {
			turnTo(t.position(), 9);
		} else if (actionTime == POUNCE_GO) {
			from = position();
			Vec3 way = t.position().add(t.getKnownMovement().scale(4)).subtract(from).multiply(1, 0, 1);
			land = from.add(way.normalize().scale(Math.clamp(way.length() - 2.4, 2, 15)));
			for (int i = 0; i < 8 && !level.noCollision(this, getBoundingBox().move(land.subtract(from)).deflate(0.15).move(0, 0.3, 0)); i++) {
				land = land.lerp(from, 0.25);
			}
			land = new Vec3(land.x, ground(level, land).y, land.z);
			fx(Packets.FX_MARK, land, land.add(3.6, 0, 0), POUNCE_HIT - POUNCE_GO);
			struck.clear();
		} else if (actionTime > POUNCE_GO && actionTime <= POUNCE_HIT) {
			double k = (actionTime - POUNCE_GO) / (double) (POUNCE_HIT - POUNCE_GO);
			Vec3 p = from.lerp(land, k).add(0, Math.sin(Math.PI * k) * 2.6, 0);
			setDeltaMovement(Vec3.ZERO);
			setPos(p.x, p.y, p.z);
			if (actionTime == POUNCE_HIT) {
				fx(Packets.FX_SLAM, land, land, 4);
				for (Player q : players(level, land, 3.6)) {
					if (Math.abs(q.getY() - land.y) < 2.5 && struck.add(q.getUUID())) {
						strike(level, q, 200, 1.1, 0.45);
					}
				}
			}
		}
		finish(POUNCE_END, 14);
	}

	private void call(ServerLevel level, Vec3 at, LivingEntity t) {
		Vec3 g = ground(level, at);
		Hound h = new Hound(RiftMobs.HOUND, level);
		h.snapTo(g.x, g.y, g.z, yBodyRot, 0);
		if (!level.noCollision(h)) {
			h.snapTo(getX(), getY(), getZ(), yBodyRot, 0);
		}
		h.stage = stage;
		h.setPersistenceRequired();
		h.setTarget(t);
		level.addFreshEntity(h);
		fx(Packets.FX_SHATTER, g.add(0, 1, 0), g, 2);
		pack.add(h);
	}

	private final java.util.List<Hound> pack = new java.util.ArrayList<>();

	@Override
	public void remove(RemovalReason why) {
		super.remove(why);
		if (why == RemovalReason.DISCARDED) {
			gone(pack);
		}
	}
}
