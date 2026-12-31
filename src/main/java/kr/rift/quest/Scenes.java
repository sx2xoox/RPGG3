package kr.rift.quest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.mob.RiftMob;
import kr.rift.mob.RiftMobs;
import kr.rift.net.Packets;
import kr.rift.world.Nest;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** 의뢰 현장. 맡은 사람이 도착하면 침식체가 나오고, 함께 온 사람이 많으면 한 번에 더 많이 나온다. */
final class Scenes {
	static final double ENTER = 30, LEAVE = 56;
	private static final int BEAT = 14, ABANDON = 300, TRIES = 14;

	private static final class Scene {
		final Goal.Spot at;
		final List<RiftMob> alive = new ArrayList<>();
		int timer = 30, empty, made, stage = 1;

		Scene(Goal.Spot at) {
			this.at = at;
		}
	}

	private static final Map<Goal.Spot, Scene> SCENES = new HashMap<>();

	static void tick(ServerLevel level) {
		// 장소별로, 지금 그곳에서 싸워야 하는 사람과 남은 수
		Map<Goal.Spot, List<ServerPlayer>> here = new HashMap<>();
		Map<Goal.Spot, Integer> left = new HashMap<>();
		Map<Goal.Spot, List<String>> kinds = new HashMap<>();
		Contracts.each(level, (p, job, g) -> {
			if (g.type() == Goal.Type.KILL && g.at().far(p.getX(), p.getZ()) < (SCENES.containsKey(g.at()) ? LEAVE : ENTER)) {
				here.computeIfAbsent(g.at(), k -> new ArrayList<>()).add(p);
				left.merge(g.at(), g.count() - job.count, Math::max);
				kinds.put(g.at(), g.mobs());
			}
			return false;
		});
		here.keySet().forEach(at -> SCENES.computeIfAbsent(at, Scene::new));
		SCENES.values().removeIf(s -> {
			List<ServerPlayer> in = here.get(s.at);
			s.alive.removeIf(m -> !m.isAlive());
			s.empty = in == null ? s.empty + 1 : 0;
			if (in == null) {
				if (s.empty > ABANDON || s.alive.isEmpty()) {
					s.alive.forEach(Entity::discard);
					return true;
				}
				return false;
			}
			s.stage = in.stream().mapToInt(p -> Armory.of(p).stage).min().orElse(1);
			// 의뢰를 맡지 않은 친구도 옆에 있으면 사람 수에 넣는다
			int party = (int) level.players().stream().filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && s.at.far(p.getX(), p.getZ()) < LEAVE).count();
			int want = Math.min(left.get(s.at), Nest.scaled(4, party));
			if (--s.timer <= 0 && s.alive.size() < want) {
				s.timer = BEAT;
				List<String> k = kinds.get(s.at);
				spawn(level, s, k.get(s.made % k.size()), in);
			}
			return false;
		});
	}

	private static void spawn(ServerLevel level, Scene s, String name, List<ServerPlayer> in) {
		RiftMob m = RiftMobs.create(name, level);
		var r = level.getRandom();
		for (int i = 0; i < TRIES; i++) {
			double a = r.nextDouble() * Math.PI * 2, d = 7 + r.nextDouble() * 13;
			// 길은 십자로 나 있으니 축 쪽으로 치우쳐 고른다
			boolean along = r.nextBoolean();
			double x = s.at.x() + Math.cos(a) * (along ? d : 3), z = s.at.z() + Math.sin(a) * (along ? 3 : d);
			Vec3 at = new Vec3(x, s.at.y(), z);
			if (in.stream().anyMatch(p -> p.position().distanceTo(at) < 7) || level.getBlockState(BlockPos.containing(x, s.at.y() - 0.5, z)).isAir()) {
				continue;
			}
			Vec3 to = in.getFirst().position().subtract(at);
			float yaw = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
			m.snapTo(at.x, at.y + (name.equals("sentinel") ? 2.5 : 0), at.z, yaw, 0);
			m.setYBodyRot(yaw);
			if (!level.noCollision(m)) {
				continue;
			}
			m.stage = s.stage;
			level.addFreshEntity(m);
			s.alive.add(m);
			s.made++;
			Vec3 c = m.getBoundingBox().getCenter();
			Combat.fx(m, Packets.FX_SHATTER, c, c, 3);
			Combat.fx(m, Packets.FX_SLAM, at, at, 2);
			return;
		}
		m.discard();
	}

	static void clear() {
		SCENES.values().forEach(s -> s.alive.forEach(Entity::discard));
		SCENES.clear();
	}

	private Scenes() {
	}
}
