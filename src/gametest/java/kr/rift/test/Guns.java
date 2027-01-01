package kr.rift.test;

import java.util.List;
import kr.rift.client.ClientState;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Gun;
import kr.rift.gear.Slot;
import kr.rift.gear.Unique;
import kr.rift.item.RiftItems;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/** 레일 저격총과 펄스 유탄발사기를 끼고 쏘아 본다. */
final class Guns {
	private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void wear(ClientGameTestContext ctx, TestSingleplayerContext game, Gun g, Unique u) {
		game.getServer().runOnServer(s -> {
			Armory.of(me(s)).worn.put(Slot.RIFLE, new Gear(9100 + g.ordinal(), Slot.RIFLE, g, 1, Grade.LEGEND, 0.5F, List.of(), u, 0, false));
			Armory.refresh(me(s));
		});
		Mobs.until(ctx, game, g.ko + "을 들고 장전한다", 70, p -> p.getMainHandItem().is(RiftItems.get(g.item)) && Combat.fighter(p).mag == g.mag);
		ctx.waitTicks(4);
	}

	private static void targets(ClientGameTestContext ctx, TestSingleplayerContext game, double side, double deep) {
		game.getServer().runCommand("execute as @p at @s run rift spawn hound 3");
		ctx.waitTicks(2);
		game.getServer().runOnServer(s -> {
			int i = 0;
			for (var m : Mobs.mobs(me(s))) {
				((Mob) m).setNoAi(true);
				m.snapTo(6.5 + (i - 1) * side, 65, 20.5 - i * deep, 0, 0);
				m.setHealth(m.getMaxHealth());
				i++;
			}
		});
		ctx.waitTicks(6);
	}

	static void run(ClientGameTestContext ctx, TestSingleplayerContext game) {
		game.getServer().runCommand("gamemode adventure @a");
		ctx.waitTicks(4);
		game.getServer().runOnServer(s -> Combat.armIfEmpty(me(s)));
		wear(ctx, game, Gun.RAIL, Unique.EXPRESS);
		targets(ctx, game, 0.25, 3);
		ctx.runOnClient(mc -> mc.player.setXRot(6));
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "guns_rail");
		ctx.getInput().holdKey(o -> o.keyUse);
		ctx.waitTicks(8);
		Shots.check(ctx, "조준경을 본다", () -> ClientState.scope > 0.9F);
		Shots.snapNow(ctx, "guns_scope");
		ctx.getInput().releaseKey(o -> o.keyUse);
		ctx.waitTicks(5);
		ctx.getInput().pressKey(o -> o.keyAttack);
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "guns_rail_fire");
		Mobs.until(ctx, game, "한 발로 셋을 꿰뚫는다", 2, p -> Mobs.mobs(p).stream().allMatch(m -> !m.isAlive() || m.getHealth() < m.getMaxHealth()) && Combat.fighter(p).mag == 3);
		ctx.waitTicks(20);
		wear(ctx, game, Gun.PULSE, Unique.PILEUP);
		targets(ctx, game, 1.7, 0.5);
		ctx.runOnClient(mc -> mc.player.setXRot(3));
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "guns_pulse");
		ctx.getInput().pressKey(o -> o.keyAttack);
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "guns_pulse_fly");
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "guns_pulse_blast");
		Mobs.until(ctx, game, "유탄 하나에 셋이 맞는다", 30, p -> Mobs.mobs(p).stream().allMatch(m -> !m.isAlive() || m.getHealth() < m.getMaxHealth()));
		game.getServer().runOnServer(s -> {
			var l = Armory.of(me(s));
			java.util.Random r = new java.util.Random(4);
			for (Gun g : Gun.values()) {
				l.add(kr.rift.gear.Loot.roll(9200 + g.ordinal(), Slot.RIFLE, g, 1, Grade.EPIC, r));
			}
			Armory.refresh(me(s));
		});
		ctx.waitTicks(4);
		ctx.runOnClient(mc -> mc.gui.setScreen(new kr.rift.client.hud.GearScreen()));
		ctx.waitTicks(4);
		Loots.click(ctx, "bag.9201");
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "guns_gear");
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
	}

	private Guns() {
	}
}
