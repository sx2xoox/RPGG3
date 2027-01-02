package kr.rift;

import kr.rift.block.RiftBlocks;
import kr.rift.combat.Combat;
import kr.rift.combat.TrainingTarget;
import kr.rift.gear.Armory;
import kr.rift.item.RiftItems;
import kr.rift.mob.RiftMobs;
import kr.rift.net.Packets;
import java.util.List;
import kr.rift.quest.Contracts;
import kr.rift.ride.Commute;
import kr.rift.ride.Garage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import kr.rift.shop.Shop;
import kr.rift.world.CityGenerator;
import kr.rift.world.Nest;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Rift implements ModInitializer {
	public static final String ID = "rift";
	public static final Logger LOG = LoggerFactory.getLogger("RIFT");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	@Override
	public void onInitialize() {
		RiftBlocks.register();
		RiftItems.register();
		TrainingTarget.register();
		RiftMobs.register();
		Packets.register();
		Combat.register();
		Nest.register();
		kr.rift.street.Street.register();
		kr.rift.world.Dock.register();
		kr.rift.world.Alarm.register();
		kr.rift.world.Hunt.register();
		Armory.register();
		kr.rift.grow.Training.register();
		kr.rift.codex.Codex.register();
		kr.rift.week.Weekly.register();
		Contracts.register();
		Garage.register();
		Shop.register();
		Commute.register();
		kr.rift.ride.FerrySeat.register();
		kr.rift.ride.Travel.register();
		kr.rift.home.Home.register();
		kr.rift.wear.Outfit.register();
		kr.rift.run.Raid.register();
		kr.rift.craft.Workshop.register();
		kr.rift.fish.Fishing.register();
		kr.rift.parcel.Delivery.register();
		kr.rift.social.Crews.register();
		kr.rift.social.Trades.register();
		kr.rift.social.Bazaar.register();
		// 도시에는 바닐라 생물이 저절로 나타나지 않는다
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			for (GameRule<Boolean> r : List.of(GameRules.SPAWN_MOBS, GameRules.SPAWN_PATROLS, GameRules.SPAWN_PHANTOMS, GameRules.SPAWN_WANDERING_TRADERS)) {
				s.getGameRules().set(r, false, s);
			}
		});
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("city"), CityGenerator.CODEC);
	}
}
