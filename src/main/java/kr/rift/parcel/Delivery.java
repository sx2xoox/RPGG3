package kr.rift.parcel;

import kr.rift.grow.Perk;
import kr.rift.grow.Training;
import kr.rift.Rift;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.mob.RiftMob;
import kr.rift.mob.RiftMobs;
import kr.rift.net.Packets;
import kr.rift.quest.Contracts;
import kr.rift.ride.Garage;
import kr.rift.ride.Vehicle;
import kr.rift.shop.Shop;
import kr.rift.world.CityPlan;
import kr.rift.world.Ruin;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** 배달 일: 주문을 만들고, 싣고 내리는 자리와 시간을 지켜본다. */
public final class Delivery {
	public static final int OPEN = 0, TAKE = 1, DROP = 2, HIT = 3;
	public static final int ORDERS = Dispatch.ORDERS;
	/** 이만큼 가까이 와서 멈추면 싣거나 내린다. */
	public static final double REACH = 6;
	private static final double SLOW = 0.35;
	/** 주문판이 바뀌는 시간과, 이보다 멀리 가면 새로 받는 거리. */
	private static final long FRESH = 8 * 60 * 1000;
	private static final double MOVED = 700;
	private static final AttachmentType<Route> ROUTE = AttachmentRegistry.create(Rift.id("route"), b -> b.persistent(Route.CODEC).copyOnDeath().initializer(Route::new));

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Parcel.TYPE, (p, ctx) -> act(ctx.player(), p.op(), p.n()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> sync(h.player));
		ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> sync(now));
		ServerTickEvents.END_SERVER_TICK.register(s -> s.getPlayerList().getPlayers().forEach(Delivery::tick));
	}

	public static Route of(ServerPlayer p) {
		return p.getAttachedOrCreate(ROUTE);
	}

	public static void sync(ServerPlayer p) {
		p.setAttached(ROUTE, of(p));
		if (ServerPlayNetworking.canSend(p, Packets.Parcels.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Parcels(Packets.still(Route.CODEC, of(p))));
		}
	}

	private static void act(ServerPlayer p, int op, int n) {
		Route r = of(p);
		switch (op) {
			case OPEN -> {
				long now = System.currentTimeMillis();
				if (r.board.size() < ORDERS || now - r.made > FRESH || r.board.getFirst().from().far(p.getX(), p.getZ()) > MOVED) {
					fill(p, r, now);
				}
				sync(p);
			}
			case TAKE -> {
				if (r.now == null && p.isAlive() && n >= 0 && n < r.board.size()) {
					r.take(n);
					Garage.tip(p, r.now.from().name() + "에서 짐을 받으세요");
					sync(p);
				}
			}
			case DROP -> {
				if (r.now != null) {
					r.end(0, System.currentTimeMillis());
					load(p, 0);
					sync(p);
				}
			}
			case HIT -> {
				if (r.now != null && r.loaded && p.getVehicle() instanceof Vehicle) {
					hurt(p, r, Math.clamp(n, 0, 100) * (r.now.cargo().is(Cargo.Trait.FRAGILE) ? 0.34F : 0.12F));
				}
			}
			default -> { }
		}
	}

	private static void hurt(ServerPlayer p, Route r, float by) {
		int n = Math.round(by);
		if (n <= 0) {
			return;
		}
		r.cond = Math.max(0, r.cond - n);
		if (r.cond == 0) {
			fail(p, r, "짐이 못 쓰게 됐습니다 · 주문이 취소되었습니다");
		}
		sync(p);
	}

	private static void fail(ServerPlayer p, Route r, String why) {
		r.end(0, System.currentTimeMillis());
		load(p, 0);
		Garage.tip(p, why);
	}

	/** 주문판을 채운다. 같은 물건이나 같은 도착지가 겹치지 않는다. */
	static void fill(ServerPlayer p, Route r, long now) {
		r.board.clear();
		r.board.addAll(Dispatch.orders(p.getX(), p.getZ(), p.getRandom()::nextInt));
		r.made = now;
	}

	private static void tick(ServerPlayer p) {
		Route r = of(p);
		if (r.now == null || !p.isAlive()) {
			return;
		}
		if (r.loaded) {
			r.left--;
			if (r.left < -Route.GRACE * 20) {
				fail(p, r, "너무 늦어 주문이 취소되었습니다");
				sync(p);
				return;
			}
			if (p.tickCount % 10 == 0) {
				load(p, r.now.cargo().is(Cargo.Trait.HEAVY) ? 2 : 1);
			}
			if (p.hurtTime == p.hurtDuration && p.hurtTime > 0 && p.getVehicle() == null) {
				hurt(p, r, r.now.cargo().is(Cargo.Trait.FRAGILE) ? 5 : 2);
				if (r.now == null) {
					return;
				}
			}
			double gone = r.now.from().far(p.getX(), p.getZ()), total = Math.hypot(r.now.from().x() - r.now.to().x(), r.now.from().z() - r.now.to().z());
			if (!r.met && r.now.cargo().is(Cargo.Trait.MANA) && gone > total * 0.35 && r.now.to().far(p.getX(), p.getZ()) > 90) {
				r.met = true;
				ambush(p);
			}
			if (r.left % 100 == 0) {
				sync(p);
			}
		}
		Order.Stop s = r.goal();
		Vec3 v = p.getVehicle() == null ? Vec3.ZERO : p.getRootVehicle().position().subtract(p.getRootVehicle().oldPosition());
		if (s.far(p.getX(), p.getZ()) > REACH || Math.abs(p.getY() - s.y()) > 5 || v.horizontalDistance() > SLOW) {
			return;
		}
		if (!r.loaded) {
			r.loaded = true;
			load(p, r.now.cargo().is(Cargo.Trait.HEAVY) ? 2 : 1);
			Combat.fx(p, Packets.FX_PARCEL, new Vec3(s.x(), s.y(), s.z()), p.position(), 0);
			Garage.tip(p, r.now.to().name() + (endsClosed(r.now.to().name()) ? "으로" : "로") + " 가져다주세요");
		} else {
			Order o = r.now;
			int won = Math.round(o.paid(r.cond, r.late()) * Combat.fighter(p).stats.perk(Perk.COURIER) / 100) * 100;
			r.end(won, System.currentTimeMillis());
			load(p, 0);
			Combat.fx(p, Packets.FX_PARCEL, new Vec3(s.x(), s.y(), s.z()), p.position(), 1);
			Shop.pay(p, won);
			Training.gain(p, won / 600);
			Armory.of(p).shards += o.shards();
			Armory.refresh(p);
			Garage.tip(p, String.format("배달을 마쳤습니다 · %,d원", won));
			Contracts.delivered(p);
			fill(p, r, System.currentTimeMillis());
		}
		sync(p);
	}

	private static boolean endsClosed(String s) {
		int last = (s.charAt(s.length() - 1) - '가') % 28;
		return last != 0 && last != 8;
	}

	/** 내 탈것에 짐칸을 얹거나 내린다. 0 없음, 1 짐, 2 무거운 짐. */
	private static void load(ServerPlayer p, int kind) {
		Vehicle v = Vehicle.driven(p) != null ? Vehicle.driven(p) : Garage.out(p);
		if (v != null) {
			v.load(kind);
		}
	}

	/** 새는 마력에 끌린 침식체가 앞길을 막는다. */
	private static void ambush(ServerPlayer p) {
		ServerLevel level = p.level();
		if (kr.rift.world.Site.at(p.position()) != null) {
			return;
		}
		float yaw = p.getRootVehicle().getYRot() * Mth.DEG_TO_RAD;
		Vec3 go = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
		int made = 0, want = 3;
		for (int i = 0; i < 40 && made < want; i++) {
			double d = 20 + p.getRandom().nextDouble() * 12, side = (p.getRandom().nextDouble() - 0.5) * 9;
			Vec3 at = new Vec3(p.getX() + go.x * d - go.z * side, CityPlan.GROUND + 1, p.getZ() + go.z * d + go.x * side);
			if (level.getBlockState(BlockPos.containing(at).below()).isAir()) {
				continue;
			}
			RiftMob m = RiftMobs.create(made == 2 ? "sentinel" : "hound", level);
			float face = p.getRootVehicle().getYRot() + 180;
			m.snapTo(at.x, at.y + (made == 2 ? 2.5 : 0), at.z, face, 0);
			m.setYBodyRot(face);
			if (!level.noCollision(m)) {
				m.discard();
				continue;
			}
			m.stage = Armory.of(p).stage;
			level.addFreshEntity(m);
			Vec3 c = m.getBoundingBox().getCenter();
			Combat.fx(m, Packets.FX_SHATTER, c, c, 3);
			made++;
		}
		if (made > 0) {
			Garage.tip(p, "새어 나온 마력에 침식체가 몰려왔습니다");
		}
	}

	private Delivery() {
	}
}
