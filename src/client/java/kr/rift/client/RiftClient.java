package kr.rift.client;

import kr.rift.block.RiftBlocks;
import kr.rift.client.fx.Effects;
import kr.rift.client.hud.Hud;
import kr.rift.client.render.CableRenderer;
import kr.rift.client.render.DroneRenderer;
import kr.rift.client.render.LootRenderer;
import kr.rift.client.render.MeshRenderer;
import kr.rift.client.render.TargetRenderer;
import kr.rift.client.mob.Motions;
import kr.rift.client.mob.RiftMobRenderer;
import kr.rift.combat.Drone;
import kr.rift.combat.TrainingTarget;
import kr.rift.gear.LootDrop;
import kr.rift.mob.RiftMob;
import kr.rift.client.ride.Trains;
import kr.rift.client.ride.VehicleRenderer;
import kr.rift.ride.Ride;
import kr.rift.ride.MetroSeat;
import kr.rift.ride.Vehicle;
import net.minecraft.client.renderer.entity.NoopRenderer;
import kr.rift.mob.RiftMobs;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import kr.rift.client.hud.Arrival;
import net.minecraft.core.WritableRegistry;
import net.minecraft.world.entity.EntityType;

public final class RiftClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockEntityRenderers.register((WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, RiftBlocks.POLE, CableRenderer::new);
		BlockEntityRenderers.register((WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, RiftBlocks.MESH, MeshRenderer::new);
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, TrainingTarget.TYPE, TargetRenderer::new);
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, LootDrop.TYPE, LootRenderer::new);
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, Drone.TYPE, DroneRenderer::new);
		mob(RiftMobs.HOUND, "hound", Motions::hound, 0.8F, false);
		mob(RiftMobs.SENTINEL, "sentinel", Motions::sentinel, 0.6F, false);
		mob(RiftMobs.BULWARK, "bulwark", Motions::bulwark, 1.2F, false);
		mob(RiftMobs.COLOSSUS, "colossus", Motions::colossus, 2.6F, true);
		mob(RiftMobs.CRAWLER, "crawler", Motions::crawler, 1.2F, false);
		mob(RiftMobs.DYNAMO, "dynamo", Motions::dynamo, 1.6F, false);
		mob(RiftMobs.DOZER, "dozer", Motions::dozer, 2.2F, false);
		mob(RiftMobs.LASTTRAIN, "lasttrain", Motions::lastTrain, 2.8F, true);
		mob(RiftMobs.WRECK, "wreck", Motions::wreck, 4.4F, true);
		mob(RiftMobs.MANAGER, "manager", Motions::manager, 2.6F, true);
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, RiftMobs.ARCHON, ctx -> new RiftMobRenderer<>(ctx, "archon", Motions::archon, 5, false, 1.5F));
		mob(RiftMobs.TELLER, "teller", Motions::teller, 3.2F, false);
		mob(RiftMobs.ALPHA, "hound_elite", Motions::alpha, 2, false);
		mob(RiftMobs.LAMPPOST, "sentinel_elite", Motions::lamppost, 1.6F, false);
		mob(RiftMobs.GOLEM, "bulwark_elite", Motions::golem, 2.8F, false);
		mob(RiftMobs.JELLY, "jelly", Motions::jelly, 0.6F, false);
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, RiftMobs.TITAN, ctx -> new RiftMobRenderer<>(ctx, "titan", Motions::titan, 7, false, 2.7F));
		for (Ride r : Ride.values()) {
			EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, Vehicle.type(r), ctx -> new VehicleRenderer(ctx, r));
		}
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, kr.rift.street.Street.CAR, kr.rift.client.street.CarRenderer::new);
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, kr.rift.street.Street.PERSON, kr.rift.client.street.PersonRenderer::new);
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, MetroSeat.TYPE, NoopRenderer::new);
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, kr.rift.ride.FerrySeat.TYPE, NoopRenderer::new);
		Trains.register();
		kr.rift.client.ride.Boats.register();
		Keys.register();
		Effects.register();
		Hud.register();
		ClientTickEvents.END_CLIENT_TICK.register(mc -> Arrival.note());
		// 바닐라의 화면 테두리 그늘은 쓰지 않는다. 피격 표시는 HUD 가 직접 그린다
		HudElementRegistry.removeElement(VanillaHudElements.MISC_OVERLAYS);
	}

	private static <T extends RiftMob> void mob(EntityType<T> type, String name, RiftMobRenderer.Motion motion, float shadow, boolean phases) {
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, type, ctx -> new RiftMobRenderer<>(ctx, name, motion, shadow, phases, 1));
	}
}
