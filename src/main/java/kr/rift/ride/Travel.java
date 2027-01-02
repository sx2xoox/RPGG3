package kr.rift.ride;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.combat.Combat;
import kr.rift.mob.RiftMob;
import kr.rift.net.Packets;
import kr.rift.run.Raid;
import kr.rift.world.CityGenerator;
import kr.rift.world.CityPlan;
import kr.rift.world.Metro;
import kr.rift.world.Subway;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** 지도에서 바로 가기. 한 번 가 본 역이면 요금을 내고 그 역 앞에 내린다. */
public final class Travel {
	/** 요금(원)과 제자리에서 기다리는 틱. */
	public static final int FARE = 1400, WAIT = 60;
	private static final double SEEN = 14;
	private static final AttachmentType<List<Integer>> KNOWN = AttachmentRegistry.create(Rift.id("stations"), b -> b.persistent(Codec.INT.listOf()).copyOnDeath().initializer(List::of));

	private record Trip(int station, Vec3 from, int left) {
	}

	private static final Map<UUID, Trip> TRIPS = new HashMap<>();

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Travel::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> TRIPS.remove(h.player.getUUID()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> sync(h.player));
		ServerPlayNetworking.registerGlobalReceiver(Packets.Go.TYPE, (p, ctx) -> start(ctx.player(), p.station()));
	}

	/** 역 번호: 노선 × 100 + 차례. */
	public static int id(Metro.Line l, int stop) {
		return l.index * 100 + stop;
	}

	public static boolean exists(int id) {
		return id >= 0 && id / 100 < Metro.LINES.size() && id % 100 < Metro.LINES.get(id / 100).stops.size();
	}

	public static String name(int id) {
		return Metro.LINES.get(id / 100).stops.get(id % 100).name() + "역";
	}

	/** 역 한가운데의 길 위 좌표. */
	public static double x(int id) {
		Metro.Line l = Metro.LINES.get(id / 100);
		return l.x(l.stops.get(id % 100).at(), 0);
	}

	public static double z(int id) {
		Metro.Line l = Metro.LINES.get(id / 100);
		return l.z(l.stops.get(id % 100).at(), 0);
	}

	public static List<Integer> all() {
		List<Integer> out = new ArrayList<>();
		for (Metro.Line l : Metro.LINES) {
			for (int k = 0; k < l.stops.size(); k++) {
				out.add(id(l, k));
			}
		}
		return out;
	}

	public static Set<Integer> known(ServerPlayer p) {
		return new HashSet<>(p.getAttachedOrCreate(KNOWN));
	}

	public static void sync(ServerPlayer p) {
		if (ServerPlayNetworking.canSend(p, Packets.Known.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Known(List.copyOf(known(p))));
		}
	}

	/** 지금 어디로도 바로 갈 수 없는 까닭. 갈 수 있으면 null. */
	public static String barred(ServerPlayer p) {
		if (Raid.carrying(p)) {
			return "밖으로 나가기 전에는 쓸 수 없습니다";
		}
		boolean hurt = p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 100;
		return hurt || !p.level().getEntitiesOfClass(RiftMob.class, p.getBoundingBox().inflate(24), Entity::isAlive).isEmpty() ? "침식체가 가까이 있어 갈 수 없습니다" : null;
	}

	private static void start(ServerPlayer p, int station) {
		if (!p.isAlive() || p.isSpectator() || !(p.level().getChunkSource().getGenerator() instanceof CityGenerator)) {
			return;
		}
		String no = !exists(station) || !known(p).contains(station) ? "아직 가 보지 않은 역입니다" : Garage.of(p).money < FARE ? "지하철 요금이 모자랍니다" : barred(p);
		if (no != null) {
			Garage.tip(p, no);
			return;
		}
		TRIPS.put(p.getUUID(), new Trip(station, p.position(), WAIT));
		Garage.tip(p, name(station) + "으로 갑니다. 잠시 움직이지 마세요");
	}

	private static void tick(MinecraftServer server) {
		ServerLevel level = server.overworld();
		if (!(level.getChunkSource().getGenerator() instanceof CityGenerator)) {
			return;
		}
		for (ServerPlayer p : List.copyOf(level.players())) {
			if (p.tickCount % 20 == 0 && p.isAlive() && !p.isSpectator()) {
				discover(p);
			}
			Trip t = TRIPS.get(p.getUUID());
			if (t == null) {
				continue;
			}
			String no = !p.isAlive() || p.position().distanceTo(t.from) > 1.2 ? "움직여서 가지 않았습니다" : barred(p);
			if (no != null) {
				TRIPS.remove(p.getUUID());
				Garage.tip(p, no);
			} else if (t.left > 1) {
				TRIPS.put(p.getUUID(), new Trip(t.station, t.from, t.left - 1));
			} else {
				TRIPS.remove(p.getUUID());
				arrive(level, p, t.station);
			}
		}
	}

	/** 역 안이나 출입구 바로 앞에 서면 가 본 역이 된다. */
	private static void discover(ServerPlayer p) {
		Metro.Line in = Metro.line(p.getX(), p.getY(), p.getZ());
		for (int id : all()) {
			Metro.Line l = Metro.LINES.get(id / 100);
			Metro.Stop s = l.stops.get(id % 100);
			boolean here = in == l && Math.abs(l.along(p.getX(), p.getZ()) - s.at()) <= Metro.HALF;
			if (!here && Math.abs(p.getY() - CityPlan.GROUND) < 6) {
				here = gates(id).stream().anyMatch(g -> Math.hypot(g.x() - p.getX(), g.z() - p.getZ()) < SEEN);
			}
			Set<Integer> known = known(p);
			if (here && known.add(id)) {
				p.setAttached(KNOWN, List.copyOf(known));
				sync(p);
				Garage.news(p, name(id) + " · 이제 지도에서 바로 올 수 있습니다");
			}
		}
	}

	private static List<Subway.Gate> gates(int id) {
		Metro.Line l = Metro.LINES.get(id / 100);
		double at = l.stops.get(id % 100).at();
		return Subway.gates().stream().filter(g -> g.line() == l && Math.abs(l.along(g.x(), g.z()) - at) < 60).toList();
	}

	private static void arrive(ServerLevel level, ServerPlayer p, int id) {
		Subway.Gate g = gates(id).getFirst();
		level.getChunk(BlockPos.containing(g.x(), CityPlan.GROUND, g.z()));
		Vec3 best = null;
		for (int dx = -7; dx <= 7; dx++) {
			for (int dz = -7; dz <= 7; dz++) {
				Vec3 at = new Vec3(Math.floor(g.x()) + dx + 0.5, CityPlan.GROUND + 1, Math.floor(g.z()) + dz + 0.5);
				BlockPos b = BlockPos.containing(at);
				double far = Math.hypot(at.x - g.x(), at.z - g.z());
				if (far < 2.5 || best != null && best.distanceTo(new Vec3(g.x(), at.y, g.z())) <= far || !level.getBlockState(b.below()).isCollisionShapeFullBlock(level, b.below())) {
					continue;
				}
				// 다리 너비의 빈자리이면서 차도가 아니어야 한다
				if (level.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at).deflate(1e-4))) {
					best = at;
				}
			}
		}
		if (best == null) {
			Garage.tip(p, "역 앞이 막혀 있어 갈 수 없습니다");
			return;
		}
		Garage.of(p).money -= FARE;
		Garage.sync(p);
		p.stopRiding();
		Combat.release(p);
		float yaw = (float) Math.toDegrees(Math.atan2(best.z - g.z(), best.x - g.x())) - 90;
		p.teleportTo(level, best.x, best.y, best.z, Set.of(), yaw, 0, true);
		p.resetFallDistance();
		Garage.tip(p, name(id) + "에 도착했습니다 · 요금 " + String.format("%,d원", FARE));
	}

	/** 시험용: 이 역을 가 본 것으로 친다. */
	public static void learn(ServerPlayer p, int id) {
		Set<Integer> k = known(p);
		k.add(id);
		p.setAttached(KNOWN, List.copyOf(k));
		sync(p);
	}

	private Travel() {
	}
}
