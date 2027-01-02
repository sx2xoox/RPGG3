package kr.rift.test;

import java.util.List;
import kr.rift.client.ClientState;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Arm;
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

	private static void wear(ClientGameTestContext ctx, TestSingleplayerContext game, Arm g, Unique u) {
		Slot slot = g instanceof Gun ? Slot.RIFLE : Slot.BLADE;
		game.getServer().runOnServer(s -> {
			Armory.of(me(s)).worn.put(slot, new Gear(9100 + ((Enum<?>) g).ordinal() + (slot == Slot.BLADE ? 10 : 0), slot, g, 1, Grade.LEGEND, 0.5F, List.of(), u, 0, false));
			Armory.refresh(me(s));
		});
		Mobs.until(ctx, game, g.ko() + "을 든다", 70, p -> p.getInventory().getItem(slot.ordinal()).is(RiftItems.get(g.item())) && (!(g instanceof Gun n) || Combat.fighter(p).mag == n.mag));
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
		edges(ctx, game);
		game.getServer().runOnServer(s -> {
			var l = Armory.of(me(s));
			java.util.Random r = new java.util.Random(4);
			for (Gun g : Gun.values()) {
				l.add(kr.rift.gear.Loot.roll(9200 + g.ordinal(), Slot.RIFLE, g, 1, Grade.EPIC, r));
			}
			for (Arm g : kr.rift.gear.Edge.values()) {
				l.add(kr.rift.gear.Loot.roll(9210 + ((Enum<?>) g).ordinal(), Slot.BLADE, g, 1, Grade.EPIC, r));
			}
			Armory.refresh(me(s));
		});
		ctx.waitTicks(4);
		ctx.runOnClient(mc -> mc.gui.setScreen(new kr.rift.client.hud.GearScreen()));
		ctx.waitTicks(4);
		Loots.click(ctx, "bag.9201");
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "guns_gear");
		Loots.click(ctx, "bag.9211");
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "edge_gear1");
		Loots.click(ctx, "bag.9212");
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "edge_gear2");
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
	}

	private static boolean all(ServerPlayer p) {
		return !Mobs.mobs(p).isEmpty() && Mobs.mobs(p).stream().allMatch(m -> !m.isAlive() || m.getHealth() < m.getMaxHealth());
	}

	private static void edges(ClientGameTestContext ctx, TestSingleplayerContext game) {
		ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
		wear(ctx, game, kr.rift.gear.Edge.HAMMER, Unique.PILEDRIVER);
		targets(ctx, game, 1.6, 0.4);
		game.getServer().runOnServer(s -> me(s).teleportTo(6.5, 65, 23.5));
		ctx.runOnClient(mc -> mc.player.setXRot(28));
		ctx.waitTicks(12);
		Shots.snapNow(ctx, "edge_hammer");
		ctx.getInput().pressKey(o -> o.keyAttack);
		ctx.waitTicks(5);
		Shots.snapNow(ctx, "edge_hammer_up");
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "edge_hammer_smash");
		Mobs.until(ctx, game, "내려친 자리의 셋이 맞는다", 4, Guns::all);
		ctx.waitTicks(5);
		Shots.snapNow(ctx, "edge_hammer_after");
		ctx.waitTicks(20);
		wear(ctx, game, kr.rift.gear.Edge.HALBERD, Unique.FEEDER);
		targets(ctx, game, 2.2, 0);
		game.getServer().runOnServer(s -> me(s).teleportTo(6.5, 65, 24.5));
		ctx.runOnClient(mc -> mc.player.setXRot(10));
		ctx.waitTicks(12);
		Shots.snapNow(ctx, "edge_halberd");
		ctx.getInput().pressKey(o -> o.keyAttack);
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "edge_halberd_reap");
		Mobs.until(ctx, game, "한 번에 셋을 벤다", 4, Guns::all);
		ctx.waitTicks(14);
		ctx.getInput().pressKey(o -> o.keyAttack);
		ctx.waitTicks(16);
		targets(ctx, game, 2.6, 0);
		game.getServer().runOnServer(s -> me(s).teleportTo(6.5, 65, 26));
		ctx.waitTicks(4);
		ctx.getInput().pressKey(o -> o.keyAttack);
		ctx.waitTicks(3);
		Shots.snapNow(ctx, "edge_halberd_thrust");
		Mobs.until(ctx, game, "찌르기의 전격이 양옆으로 옮겨붙는다", 4, Guns::all);
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "edge_halberd_look");
		wear(ctx, game, kr.rift.gear.Edge.HAMMER, Unique.PILEDRIVER);
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "edge_hammer_look");
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
	}

	private Guns() {
	}
}
