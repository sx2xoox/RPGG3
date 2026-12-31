package kr.rift.client;

import kr.rift.block.RiftBlocks;
import kr.rift.client.fx.Effects;
import kr.rift.client.hud.Hud;
import kr.rift.client.render.CableRenderer;
import kr.rift.client.render.TargetRenderer;
import kr.rift.combat.TrainingTarget;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.WritableRegistry;

public final class RiftClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockEntityRenderers.register((WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, RiftBlocks.POLE, CableRenderer::new);
		EntityRenderers.register((WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER, TrainingTarget.TYPE, TargetRenderer::new);
		Keys.register();
		Effects.register();
		Hud.register();
	}
}
