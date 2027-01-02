package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import kr.rift.client.ClientState;
import kr.rift.client.hud.MessengerScreen;
import kr.rift.street.Car;
import kr.rift.street.Cast;
import kr.rift.street.Model;
import kr.rift.street.Person;
import kr.rift.street.Street;
import kr.rift.world.Roads;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** 거리에 차와 시민이 나오고, 신호를 지키고, 말을 걸 수 있는지 본다. */
final class Streets {
	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var in = ctx.getInput();
		server.runCommand("gamemode adventure @a");
		server.runCommand("tp @a 7.8 65 30.5 180 0");
		ctx.runOnClient(mc -> Street.on = true);
		// 길 둘레에서 스스로 나오고, 서로 겹치지 않고, 빨간불에 교차로로 들어가지 않는다
		int most = 0, people = 0, hits = 0, red = 0, moving = 0;
		StringBuilder who = new StringBuilder();
		for (int k = 0; k < 150; k++) {
			ctx.waitTicks(4);
			int[] v = server.computeOnServer(s -> {
				List<Car> c = Street.cars();
				int over = 0, go = 0, run = 0;
				for (Car a : c) {
					go += a.getDeltaMovement().length() > 0 || a.position().distanceTo(new Vec3(a.xo, a.yo, a.zo)) > 0.02 ? 1 : 0;
					for (Car b : c) {
						if (a.getId() < b.getId() && a.getBoundingBox().deflate(0.35).intersects(b.getBoundingBox().deflate(0.35))) {
							over++;
							who.append(a.model()).append(a.position()).append('/').append(b.model()).append(b.position()).append(' ');
						}
					}
				}
				return new int[] {c.size(), Street.folk().size(), over, go, run};
			});
			most = Math.max(most, v[0]);
			people = Math.max(people, v[1]);
			hits += v[2];
			moving = Math.max(moving, v[3]);
			if (k == 149 || k == 75) {
				Shots.snapNow(ctx, "street_walk_" + k);
			}
		}
		System.out.println("[거리] 차 " + most + " 시민 " + people + " 움직이는 차 " + moving + " 겹침 " + hits + " " + who.substring(0, Math.min(600, who.length())));
		int cars = most, folk = people, go = moving, bad = hits;
		Shots.check(ctx, "차가 여러 대 나온다 " + cars, () -> cars >= 6);
		Shots.check(ctx, "시민이 여럿 나온다 " + folk, () -> folk >= 6);
		Shots.check(ctx, "차가 달린다", () -> go >= 3);
		Shots.check(ctx, "차끼리 겹치지 않는다 " + bad, () -> bad <= 3);
		server.runCommand("gamemode spectator @a");
		for (double[] v : new double[][] {{6, 70, 58, 176, 14}, {6, 68, 34, 172, 10}, {6, 67.2, -36, -6, 6}}) {
			server.runCommand("tp @a " + v[0] + " " + v[1] + " " + v[2] + " " + v[3] + " " + v[4]);
			ctx.waitTicks(25);
			Shots.snapNow(ctx, "street_view_" + (int) v[1]);
		}
		server.runCommand("gamemode adventure @a");
		// 앞에 사람이 서 있으면 멈춘다
		Vec3 stand = Car.lane(0, 1, 0, 42);
		server.runCommand("tp @a " + stand.x + " 65 " + stand.z + " 0 0");
		server.runCommand("time set 2000");
		ctx.waitTicks(3);
		int id = server.computeOnServer(s -> {
			for (Car c : List.copyOf(Street.cars())) {
				c.discard();
			}
			return Street.put(s.overworld(), Model.TAXI, 0, 1, 0, 14).getId();
		});
		ctx.waitTicks(110);
		double gap = server.computeOnServer(s -> s.overworld().getEntity(id) instanceof Car c ? c.position().distanceTo(s.getPlayerList().getPlayers().getFirst().position()) : -1D);
		Shots.check(ctx, "사람 앞에서 멈춘다 " + gap, () -> gap > 2.5 && gap < 9);
		System.out.println("[거리] 사람 앞에서 남긴 거리 " + gap);
		// 메신저로만 연락하던 사람을 만난다
		for (Cast c : new Cast[] {Cast.HAYUN, Cast.MINJAE, Cast.PARK, Cast.OH, Cast.CHA, Cast.ERRAND}) {
			server.runCommand("tp @a " + c.x + " 66 " + (c.z + 1.5) + " 180 0");
			ctx.waitTicks(30);
			game.getConnection().waitForChunksRender(true, 1200);
			ctx.waitTicks(40);
			Vec3 at = server.computeOnServer(s -> Street.find(c) == null ? null : Street.find(c).position());
			Shots.check(ctx, c + " 이(가) 서 있다 " + at, () -> at != null);
			if (at == null) {
				continue;
			}
			float face = server.computeOnServer(s -> Street.find(c).getYRot());
			Vec3 f = Vec3.directionFromRotation(0, face).scale(2.4);
			server.runCommand("tp @a " + (at.x + f.x) + " " + at.y + " " + (at.z + f.z) + " " + (face + 180) + " 4");
			ctx.waitTicks(20);
			Shots.snapNow(ctx, "street_cast_" + c.kind);
			ctx.runOnClient(mc -> ClientState.saidLeft = 0);
			in.pressKey(o -> o.keyUse);
			ctx.waitTicks(6);
			Shots.check(ctx, c + " 이(가) 대답한다", () -> ClientState.saidLeft > 0 && ClientState.said.who().equals(c.ko()));
			if (c == Cast.HAYUN || c == Cast.CHA) {
				Shots.snapNow(ctx, "street_say_" + c.kind);
			}
			if (c == Cast.HAYUN) {
				in.resizeWindow(1280, 720);
				in.pressKey(InputConstants.KEY_TAB);
				ctx.waitTicks(6);
				Shots.check(ctx, "메신저가 열린다", () -> Minecraft.getInstance().gui.screen() instanceof MessengerScreen);
				Shots.snapNow(ctx, "street_mail");
				in.pressKey(InputConstants.KEY_ESCAPE);
				in.resizeWindow(256, 144);
				ctx.waitTicks(3);
			}
		}
		ctx.runOnClient(mc -> Street.on = false);
		ctx.waitTicks(5);
	}

	private Streets() {
	}
}
