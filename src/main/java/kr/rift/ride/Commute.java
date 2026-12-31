package kr.rift.ride;

import java.util.List;
import kr.rift.world.CityGenerator;
import kr.rift.world.Metro;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** 지하철을 타는 규칙. 열린 문으로 걸어 들어가면 가장 가까운 빈자리에 앉는다. */
public final class Commute {
	public static void register() {
		MetroSeat.register();
		ServerTickEvents.END_SERVER_TICK.register(Commute::tick);
	}

	private static void tick(MinecraftServer server) {
		ServerLevel level = server.overworld();
		if (!(level.getChunkSource().getGenerator() instanceof CityGenerator)) {
			return;
		}
		for (ServerPlayer p : List.copyOf(level.players())) {
			if (p.isSpectator() || !p.isAlive() || p.getVehicle() instanceof MetroSeat) {
				continue;
			}
			Metro.Line l = Metro.line(p.getX(), p.getY(), p.getZ());
			double s = l == null ? 0 : l.across(p.getX(), p.getZ());
			// 승강장 문을 막 넘어섰을 때
			if (Math.abs(s) < Metro.EDGE - 0.1) {
				continue;
			}
			if (!board(level, p, l, l.dir(s > 0 ? 1 : -1)) && !p.isCreative()) {
				back(p, l, s);
			}
		}
	}

	private static boolean board(ServerLevel level, ServerPlayer p, Metro.Line l, int dir) {
		double a = l.along(p.getX(), p.getZ());
		int k = l.station(a);
		long now = level.getGameTime();
		if (k < 0 || Metro.doors(Metro.since(l, dir, k, now)) < 0.5) {
			return false;
		}
		long n = Metro.standing(l, dir, k, now);
		int best = -1;
		for (int i = 0; i < MetroSeat.SEATS; i++) {
			int seat = i;
			boolean taken = level.players().stream().anyMatch(o -> o.getVehicle() instanceof MetroSeat m && m.is(l, dir, n, seat));
			if (!taken && (best < 0 || Math.abs(l.stops.get(k).at() + MetroSeat.along(i) - a) < Math.abs(l.stops.get(k).at() + MetroSeat.along(best) - a))) {
				best = i;
			}
		}
		if (best < 0) {
			return false;
		}
		p.stopRiding();
		MetroSeat m = MetroSeat.create(level, l, dir, n, best);
		level.addFreshEntity(m);
		p.snapTo(m.getX(), m.getY(), m.getZ(), m.inward(), 0);
		p.connection.teleport(m.getX(), m.getY(), m.getZ(), m.inward(), 0);
		return p.startRiding(m, true, true);
	}

	/** 열차 없는 선로에 들어간 사람(달리던 열차에서 접속이 끊긴 경우 포함)은 가까운 승강장으로 옮긴다. */
	private static void back(ServerPlayer p, Metro.Line l, double s) {
		p.stopRiding();
		double a = l.along(p.getX(), p.getZ()), at = l.stops.get(l.nearest(a)).at(), to = Math.clamp(a, at - Metro.HALF + 2, at + Metro.HALF - 2);
		Vec3 v = new Vec3(l.x(to, Math.signum(s) * 3.6), l.floor + 1, l.z(to, Math.signum(s) * 3.6));
		p.teleportTo(v.x, v.y, v.z);
		p.resetFallDistance();
	}

	private Commute() {
	}
}
