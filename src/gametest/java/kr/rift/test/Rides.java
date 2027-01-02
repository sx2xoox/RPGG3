package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import kr.rift.client.ClientState;
import kr.rift.client.fx.Line;
import kr.rift.client.fx.Sounds;
import kr.rift.combat.Combat;
import kr.rift.combat.Skill;
import kr.rift.ride.Garage;
import kr.rift.ride.Ride;
import kr.rift.ride.Vehicle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** 탈것과 와이어를 진짜 키 입력으로 써 본다. */
final class Rides {
	private static ServerPlayer me(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void face(ClientGameTestContext ctx, Vec3 at) {
		ctx.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, at));
	}

	/** 카메라만 돌려 옆모습을 찍는다. */
	private static void turn(ClientGameTestContext ctx, float yaw, float pitch) {
		ctx.runOnClient(mc -> {
			mc.player.setYRot(yaw);
			mc.player.setXRot(pitch);
		});
	}

	private static void board(ClientGameTestContext ctx, TestSingleplayerContext game) {
		Vec3 at = game.getServer().computeOnServer(s -> Garage.out(me(s)).position());
		face(ctx, at.add(0, 0.7, 0));
		ctx.waitTicks(2);
		ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		Mobs.until(ctx, game, "오른쪽 클릭으로 탄다", 10, p -> Vehicle.driven(p) != null);
		ctx.waitTicks(3);
	}

	static void ride(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var in = ctx.getInput();
		server.runCommand("gamemode adventure @a");
		server.runCommand("tp @p 14 65 0.5 270 8");
		// 역 앞이라 곧 가 본 역 안내가 뜬다. 그것이 지나간 뒤에 시작한다
		ctx.waitTicks(110);
		in.pressKey(InputConstants.KEY_H);
		ctx.waitTicks(4);
		Shots.check(ctx, "없을 때는 안내만 뜬다", () -> ClientState.tip.contains("없습니다"));
		server.runOnServer(s -> Garage.give(me(s), Ride.BIKE));
		ctx.waitTicks(3);
		Shots.check(ctx, "바이크를 받았다", () -> ClientState.purse.rides.contains(Ride.BIKE) && ClientState.tip.contains("H"));
		in.pressKey(InputConstants.KEY_H);
		Mobs.until(ctx, game, "H 로 부른다", 5, p -> Garage.out(p) != null);
		ctx.waitTicks(8);
		Shots.snapNow(ctx, "ride_called");
		board(ctx, game);
		Shots.check(ctx, "3인칭으로 바뀐다", () -> net.minecraft.client.Minecraft.getInstance().options.getCameraType() == CameraType.THIRD_PERSON_BACK);
		ctx.waitTicks(5);
		turn(ctx, 0, 6);
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "ride_side");
		turn(ctx, 235, 12);
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "ride_rear");
		// 앞으로 달린다
		double x0 = server.computeOnServer(s -> me(s).getX());
		ctx.runOnClient(mc -> {
			Vehicle v = Vehicle.driven(mc.player);
			v.setYRot(270);
			v.setPos(16, v.getY(), 0.5);
			mc.player.setYRot(270);
			mc.player.setXRot(10);
		});
		in.holdKey(InputConstants.KEY_W);
		ctx.waitTicks(40);
		Shots.check(ctx, "속도가 붙는다", () -> Vehicle.driven(net.minecraft.client.Minecraft.getInstance().player).speed > 0.9);
		Shots.snapNow(ctx, "ride_run");
		in.pressKey(InputConstants.KEY_Q);
		Mobs.until(ctx, game, "Q 로 가속한다", 6, p -> Vehicle.driven(p) != null && Vehicle.driven(p).boosting());
		ctx.waitTicks(10);
		Shots.snapNow(ctx, "ride_boost");
		Shots.check(ctx, "가속하면 더 빠르다", () -> Vehicle.driven(net.minecraft.client.Minecraft.getInstance().player).speed > 1.45);
		Mobs.until(ctx, game, "서버에서도 멀리 갔다", 5, p -> p.getX() > 60);
		in.releaseKey(InputConstants.KEY_W);
		in.holdKey(InputConstants.KEY_SPACE);
		in.holdKey(InputConstants.KEY_D);
		ctx.waitTicks(9);
		Shots.snapNow(ctx, "ride_drift");
		in.releaseKey(InputConstants.KEY_D);
		ctx.waitTicks(70);
		in.releaseKey(InputConstants.KEY_SPACE);
		Shots.check(ctx, "멈춘다", () -> Math.abs(Vehicle.driven(net.minecraft.client.Minecraft.getInstance().player).speed) < 0.1);
		in.holdKey(InputConstants.KEY_LSHIFT);
		Mobs.until(ctx, game, "내린다", 6, p -> !p.isPassenger());
		in.releaseKey(InputConstants.KEY_LSHIFT);
		ctx.waitTicks(4);
		Shots.check(ctx, "내리면 1인칭으로 돌아온다", () -> net.minecraft.client.Minecraft.getInstance().options.getCameraType() == CameraType.FIRST_PERSON);
		in.pressKey(InputConstants.KEY_H);
		Mobs.until(ctx, game, "옆에서 H 를 누르면 돌려보낸다", 8, p -> Garage.out(p) == null);

		for (Ride r : new Ride[] {Ride.SEDAN, Ride.SUV}) {
			server.runCommand("tp @p 14 65 0.5 270 8");
			ctx.waitTicks(12);
			server.runCommand("execute as @p at @s run rift ride " + r.id());
			ctx.waitTicks(5);
			board(ctx, game);
			turn(ctx, 235, 12);
			ctx.waitTicks(5);
			Shots.snapNow(ctx, "ride_" + r.id());
			if (r == Ride.SEDAN) {
				// 사냥개를 들이받는다
				ctx.runOnClient(mc -> {
					Vehicle v = Vehicle.driven(mc.player);
					v.setYRot(270);
					v.setPos(16, v.getY(), 0.5);
					mc.player.setYRot(270);
				});
				ctx.waitTicks(2);
				server.runOnServer(s -> {
					var m = kr.rift.mob.RiftMobs.create("hound", s.overworld());
					m.snapTo(38, 65, 0.5, 90, 0);
					m.setNoAi(true);
					s.overworld().addFreshEntity(m);
				});
				in.holdKey(InputConstants.KEY_W);
				Mobs.until(ctx, game, "들이받으면 피해를 준다", 60, p -> p.level().getEntitiesOfClass(kr.rift.mob.RiftMob.class, p.getBoundingBox().inflate(60)).stream().anyMatch(m -> m.getHealth() < m.getMaxHealth()));
				ctx.waitTicks(3);
				Shots.snapNow(ctx, "ride_ram");
				// 건물로 돌진해도 벽을 뚫지 않는다
				in.holdKey(InputConstants.KEY_D);
				ctx.waitTicks(70);
				in.releaseKey(InputConstants.KEY_D);
				in.releaseKey(InputConstants.KEY_W);
				Shots.check(ctx, "부딪히는 소리", () -> Sounds.PLAYED.getOrDefault("crash", 0) + Sounds.PLAYED.getOrDefault("bump", 0) > 0);
				Mobs.until(ctx, game, "벽 안에 끼지 않는다", 1, p -> p.level().noCollision(Vehicle.driven(p)));
				Shots.snapNow(ctx, "ride_wall");
				server.runOnServer(s -> Mobs.mobs(me(s)).forEach(net.minecraft.world.entity.Entity::discard));
			}
			server.runOnServer(s -> me(s).stopRiding());
			ctx.waitTicks(4);
		}
	}

	static void wire(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var in = ctx.getInput();
		server.runCommand("gamemode adventure @a");
		server.runCommand("execute as @p at @s run rift train");
		server.runOnServer(s -> me(s).setHealth(me(s).getMaxHealth()));
		server.runCommand("tp @p 20 65 0.5 270 0");
		ctx.waitTicks(20);
		// 길에서 가까운 건물의 옥상 턱을 찾는다
		Vec3 roof = server.computeOnServer(s -> {
			var level = me(s).level();
			Vec3 eye = me(s).getEyePosition();
			for (int pitch = -12; pitch > -60; pitch--) {
				for (int yaw = 285; yaw < 345; yaw++) {
					var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(Vec3.directionFromRotation(pitch, yaw).scale(48)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, me(s)));
					if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS && !level.getBlockState(hit.getBlockPos()).is(net.minecraft.tags.BlockTags.LEAVES)) {
						var line = kr.rift.combat.Wire.line(level, hit);
						if (line.land() && line.goal().y > 74) {
							System.out.println("[시험] 걸 곳 " + line + " " + level.getBlockState(hit.getBlockPos()));
							return line.hook();
						}
					}
				}
			}
			return null;
		});
		System.out.println("[시험] 옥상 " + roof);
		face(ctx, roof);
		ctx.waitTicks(2);
		in.pressKey(InputConstants.KEY_C);
		ctx.waitTicks(3);
		Shots.check(ctx, "줄이 걸렸다", Line::pulling);
		Shots.snapNow(ctx, "wire_shot");
		ctx.waitTicks(7);
		Shots.snapNow(ctx, "wire_fly");
		Mobs.until(ctx, game, "옥상에 올라섰다", 90, p -> p.onGround() && p.getY() > roof.y - 0.6);
		Mobs.until(ctx, game, "체력은 그대로", 1, p -> p.getHealth() == p.getMaxHealth());
		ctx.waitTicks(4);
		Shots.check(ctx, "줄을 놓았다", () -> !Line.pulling());
		Shots.check(ctx, "마나와 재사용 시간", () -> ClientState.now.cooldown()[Skill.WIRE.ordinal()] >= 0 && Sounds.PLAYED.getOrDefault("wire", 0) > 0);
		turn(ctx, 200, 15);
		ctx.waitTicks(20);
		Shots.snapNow(ctx, "wire_roof");
		// 허공에 쏘면 마나를 쓰지 않는다
		turn(ctx, 200, -80);
		ctx.waitTicks(22);
		in.pressKey(InputConstants.KEY_C);
		ctx.waitTicks(4);
		Shots.check(ctx, "허공에는 걸리지 않는다", () -> !Line.pulling() && Sounds.PLAYED.getOrDefault("wire_miss", 0) > 0);
		// 옥상에서 길 건너로 건너가다 손을 놓으면 떨어져도 다치지 않는다
		face(ctx, new Vec3(roof.x + 4, roof.y - 8, -9.5));
		ctx.waitTicks(12);
		in.pressKey(InputConstants.KEY_C);
		ctx.waitTicks(10);
		in.pressKey(InputConstants.KEY_C);
		Mobs.until(ctx, game, "줄을 놓고 내려왔다", 120, p -> p.onGround() && !Combat.wired(p));
		Mobs.until(ctx, game, "떨어진 피해가 없다", 1, p -> p.getHealth() == p.getMaxHealth());
		Mobs.until(ctx, game, "무기가 손에 돌아왔다", 5, p -> p.getMainHandItem().get(net.minecraft.core.component.DataComponents.ITEM_MODEL).getPath().equals("mana_rifle"));
		tower(ctx, game);
	}

	/** 시안처럼 높은 곳에서 건너편 기지국 철탑에 건다. */
	private static void tower(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		Vec3[] at = server.computeOnServer(s -> {
			var level = me(s).level();
			net.minecraft.core.BlockPos me = me(s).blockPosition();
			for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(me.offset(-90, 12, -90), me.offset(90, 40, 90))) {
				if (!level.isLoaded(q) || !net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(q).getBlock()).getPath().equals("tower_2")) {
					continue;
				}
				Vec3 to = Vec3.atCenterOf(q);
				for (int a = 0; a < 360; a += 15) {
					Vec3 from = to.add(Math.cos(Math.toRadians(a)) * 32, 1, Math.sin(Math.toRadians(a)) * 32);
					var hit = level.clip(new net.minecraft.world.level.ClipContext(from.add(0, 1.62, 0), to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, me(s)));
					if (level.isLoaded(net.minecraft.core.BlockPos.containing(from)) && hit.getBlockPos().equals(q)) {
						return new Vec3[] {from, to};
					}
				}
			}
			return null;
		});
		System.out.println("[시험] 철탑 " + java.util.Arrays.toString(at));
		server.runOnServer(s -> me(s).setNoGravity(true));
		server.runCommand("tp @p " + at[0].x + " " + at[0].y + " " + at[0].z);
		ctx.waitTicks(30);
		face(ctx, at[1]);
		ctx.waitTicks(4);
		ctx.getInput().pressKey(InputConstants.KEY_C);
		ctx.waitTicks(4);
		Shots.check(ctx, "철탑에 걸렸다", Line::pulling);
		Shots.snapNow(ctx, "wire_tower");
		ctx.waitTicks(5);
		Shots.snapNow(ctx, "wire_tower2");
		server.runOnServer(s -> me(s).setNoGravity(false));
		Mobs.until(ctx, game, "철탑에 닿은 뒤 놓인다", 90, p -> !Combat.wired(p));
	}

	private Rides() {
	}
}
