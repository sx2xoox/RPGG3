package kr.rift;

import kr.rift.block.RiftBlocks;
import kr.rift.combat.Combat;
import kr.rift.combat.TrainingTarget;
import kr.rift.gear.Armory;
import kr.rift.item.RiftItems;
import kr.rift.mob.RiftMobs;
import kr.rift.net.Packets;
import kr.rift.quest.Contracts;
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
		Armory.register();
		Contracts.register();
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("city"), CityGenerator.CODEC);
	}
}
