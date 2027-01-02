package kr.rift.world;

import com.mojang.brigadier.Command;
import java.util.List;
import kr.rift.gear.Armory;
import kr.rift.mob.Elite;
import kr.rift.mob.RiftMobs;
import kr.rift.net.Packets;
import kr.rift.quest.Contracts;
import kr.rift.run.Raid;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * 정예 출현. 십몇 분에 한 번, 누군가의 걸어갈 만한 네거리에 정예 변이 하나가 자리를 잡는다.
 * 가까이 가면 나타나고, 십 분 동안 아무도 잡지 못하면 사라진다. 그동안 차는 그 길로 오지 않는다.
 */
public final class Hunt {
	public static final List<String> KINDS = List.of("hound_elite", "sentinel_elite", "bulwark_elite");
	/** 이 단계부터 나온다. */
	public static final int STAGE = 2;
	private static final int STAY = 12000, IDLE_OUT = 900;
	private static final double WAKE = 52, LEAVE = 96;

	private static int kind = -1, i, j, left, next, alone;
	private static Elite elite;
	private static Packets.Hunt sent = Packets.Hunt.NONE;

	private Hunt() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			reset();
			sent = Packets.Hunt.NONE;
			next = wait(s.overworld());
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> tick(s.overworld()));
		CommandRegistrationCallback.EVENT.register((d, access, env) -> {
			var hunt = Commands.literal("hunt");
			for (String n : KINDS) {
				hunt.then(Commands.literal(n).executes(c -> start(c.getSource().getLevel(), c.getSource().getPosition(), KINDS.indexOf(n)) ? Command.SINGLE_SUCCESS : 0));
			}
			d.register(Commands.literal("rift").requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(hunt));
		});
	}

	private static int wait(ServerLevel level) {
		return 14400 + level.getRandom().nextInt(9600);
	}

	private static void reset() {
		kind = -1;
		elite = null;
		alone = 0;
		Roads.hunted = null;
	}

	private static boolean fights(ServerPlayer p) {
		return p.isAlive() && !p.isCreative() && !p.isSpectator() && !Raid.carrying(p);
	}

	public static Vec3 center() {
		return new Vec3(Roads.x(i) + 0.5, Roads.Y, Roads.z(j) + 0.5);
	}

	/** (x, z) 둘레에 하나를 부른다. 이미 나와 있으면 false. */
	public static boolean start(ServerLevel level, Vec3 by, int which) {
		if (kind >= 0 || which < 0 || !(level.getChunkSource().getGenerator() instanceof CityGenerator)) {
			return false;
		}
		var r = new java.util.Random(level.getRandom().nextLong());
		for (int k = 0; k < 8; k++) {
			Places.Place at = Places.near(by.x, by.z, Places.Kind.CITY, r);
			i = Roads.near(at.x(), true);
			j = Roads.near(at.z(), false);
			boolean busy = Roads.shut != null && Math.abs(Roads.shut[0] - i) + Math.abs(Roads.shut[1] - j) < 3;
			if (!busy && Site.all().stream().noneMatch(s -> Math.hypot(s.mouth().x - at.x(), s.mouth().z - at.z()) < 70)) {
				kind = which;
				left = STAY;
				Roads.hunted = new int[] {i, j};
				tell(level, Places.junction(i, j).name() + "에 " + name() + Raid.subject(name()) + " 나타났습니다");
				return true;
			}
		}
		return false;
	}

	public static String name() {
		return switch (kind) {
			case 0 -> "정예 사냥개";
			case 1 -> "정예 가로등";
			default -> "정예 거인";
		};
	}

	private static void tell(ServerLevel level, String text) {
		level.players().stream().filter(p -> !Raid.carrying(p)).forEach(p -> Contracts.notice(p, text));
	}

	private static void tick(ServerLevel level) {
		if (!(level.getChunkSource().getGenerator() instanceof CityGenerator)) {
			return;
		}
		if (kind < 0) {
			if (--next <= 0) {
				next = 600;
				List<ServerPlayer> in = level.getPlayers(p -> fights(p) && Armory.of(p).stage >= STAGE);
				if (!in.isEmpty() && start(level, in.get(level.getRandom().nextInt(in.size())).position(), level.getRandom().nextInt(KINDS.size()))) {
					next = wait(level);
				}
			}
		} else {
			follow(level);
		}
		if (level.getGameTime() % 10 == 0) {
			send(level);
		}
	}

	private static void follow(ServerLevel level) {
		left--;
		List<ServerPlayer> near = level.getPlayers(p -> fights(p) && p.position().distanceTo(center()) < (elite == null ? WAKE : LEAVE));
		if (elite == null) {
			if (left <= 0) {
				tell(level, name() + Raid.subject(name()) + " 자취를 감췄습니다");
				reset();
			} else if (!near.isEmpty()) {
				wake(level, near);
			}
			return;
		}
		if (elite.isDeadOrDying()) {
			tell(level, Places.junction(i, j).name() + "의 " + name() + Raid.subject(name()) + " 쓰러졌습니다");
			reset();
			return;
		}
		// 싸우다 떠났으면 잠시 기다렸다가 거둔다. 다시 다가가면 온전한 몸으로 나온다
		alone = near.isEmpty() ? alone + 1 : 0;
		if (alone > IDLE_OUT || elite.isRemoved()) {
			elite.discard();
			elite = null;
			alone = 0;
		}
	}

	private static void wake(ServerLevel level, List<ServerPlayer> near) {
		if (!level.isLoaded(net.minecraft.core.BlockPos.containing(center()))) {
			return;
		}
		elite = (Elite) RiftMobs.create(KINDS.get(kind), level);
		Vec3 at = center(), to = near.getFirst().position();
		float yaw = (float) Math.toDegrees(Math.atan2(to.z - at.z, to.x - at.x)) - 90;
		elite.snapTo(at.x, at.y, at.z, yaw, 0);
		elite.setYBodyRot(yaw);
		elite.stage = Math.max(STAGE, near.stream().mapToInt(p -> Armory.of(p).stage).min().orElse(STAGE));
		var hp = elite.getAttribute(Attributes.MAX_HEALTH);
		hp.setBaseValue(hp.getBaseValue() * (1 + 0.6 * (near.size() - 1)));
		elite.setHealth(elite.getMaxHealth());
		elite.setPersistenceRequired();
		level.addFreshEntity(elite);
	}

	private static void send(ServerLevel level) {
		Packets.Hunt now = kind < 0 ? Packets.Hunt.NONE : new Packets.Hunt(kind, i, j, left / 20);
		// 남은 시간은 클라이언트가 세지 않아도 되게 1초마다 새로 보낸다
		boolean same = now.equals(sent);
		for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
			if ((!same || level.getGameTime() % 100 == 0) && ServerPlayNetworking.canSend(p, Packets.Hunt.TYPE)) {
				ServerPlayNetworking.send(p, now);
			}
		}
		sent = now;
	}

	// ---------------------------------------------------------------- 시험용

	public static Elite elite() {
		return elite;
	}

	public static void stop() {
		if (elite != null) {
			elite.discard();
		}
		reset();
	}
}
