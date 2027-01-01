package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import kr.rift.client.ClientState;
import kr.rift.client.hud.GrowScreen;
import kr.rift.combat.Combat;
import kr.rift.grow.Growth;
import kr.rift.grow.Perk;
import kr.rift.grow.Training;
import kr.rift.ride.Garage;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** 경험치를 얻어 레벨을 올리고, 스킬을 익히고, 되돌린다. */
final class Grows {
	private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var in = ctx.getInput();
		server.runCommand("gamemode adventure @a");
		ctx.waitTicks(5);
		server.runOnServer(s -> {
			me(s).setHealth(5);
			Training.gain(me(s), Growth.need(1) + 5);
		});
		ctx.waitTicks(14);
		Shots.check(ctx, "레벨이 오른다", () -> Training.mine.level() == 2 && Training.mine.points() == 1 && ClientState.levelled > 0);
		Shots.check(ctx, "체력이 가득 찬다", () -> Minecraft.getInstance().player.getHealth() == Minecraft.getInstance().player.getMaxHealth());
		Shots.snapNow(ctx, "grow_level");
		in.pressKey(InputConstants.KEY_K);
		ctx.waitTicks(4);
		Shots.check(ctx, "K 로 성장 화면", () -> Minecraft.getInstance().gui.screen() instanceof GrowScreen);
		float rifle = ctx.computeOnClient(mc -> ClientState.stats.main(kr.rift.gear.Slot.RIFLE));
		Loots.click(ctx, "perk.SHOOTING");
		Loots.click(ctx, "learn");
		ctx.waitTicks(6);
		Shots.check(ctx, "소총 숙련을 익힌다", () -> Training.mine.rank(Perk.SHOOTING) == 1 && ClientState.stats.main(kr.rift.gear.Slot.RIFLE) > rifle);
		server.runOnServer(s -> Training.gain(me(s), 200000));
		ctx.waitTicks(6);
		for (Perk p : new Perk[] {Perk.SHOOTING, Perk.SHOOTING, Perk.AIM, Perk.AIM, Perk.FENCING}) {
			Loots.click(ctx, "perk." + p.name());
			Loots.click(ctx, "learn");
			ctx.waitTicks(4);
		}
		Loots.click(ctx, "perk.AIM");
		Shots.snapNow(ctx, "grow_fight");
		Loots.click(ctx, "tree.MOVE");
		Loots.click(ctx, "perk.LEGS");
		double walk = server.computeOnServer(s -> me(s).getAttributeValue(Attributes.MOVEMENT_SPEED));
		Loots.click(ctx, "learn");
		ctx.waitTicks(6);
		double faster = server.computeOnServer(s -> me(s).getAttributeValue(Attributes.MOVEMENT_SPEED));
		Shots.check(ctx, "걸음이 빨라진다", () -> faster > walk * 1.01);
		Shots.snapNow(ctx, "grow_move");
		Loots.click(ctx, "tree.AID");
		Loots.click(ctx, "perk.BODY");
		float health = server.computeOnServer(s -> me(s).getMaxHealth());
		Loots.click(ctx, "learn");
		ctx.waitTicks(6);
		float more = server.computeOnServer(s -> me(s).getMaxHealth());
		Shots.check(ctx, "체력이 늘어난다", () -> more > health);
		Shots.snapNow(ctx, "grow_aid");
		// 돈이 모자라면 되돌리지 못하고, 넉넉하면 점수가 돌아온다
		int points = Training.mine.points();
		server.runOnServer(s -> {
			Garage.of(me(s)).money = 1000;
			Garage.sync(me(s));
		});
		ctx.waitTicks(4);
		Shots.check(ctx, "돈이 모자라면 못 되돌린다", () -> kr.rift.client.hud.Screens.locate(Minecraft.getInstance().gui.screen(), "forget") == null);
		server.runOnServer(s -> {
			Garage.of(me(s)).money = Growth.RESET + 1000;
			Garage.sync(me(s));
		});
		ctx.waitTicks(4);
		Loots.click(ctx, "forget");
		Loots.click(ctx, "forget");
		ctx.waitTicks(6);
		Shots.check(ctx, "지원 갈래를 되돌린다", () -> Training.mine.rank(Perk.BODY) == 0 && Training.mine.points() == points + 1 && ClientState.purse.money == 1000);
		in.pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitTicks(3);
		server.runOnServer(s -> Combat.fighter(me(s)));
	}

	private Grows() {
	}
}
