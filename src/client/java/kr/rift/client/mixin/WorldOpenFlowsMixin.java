package kr.rift.client.mixin;

import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 우리 도시는 늘 직접 만든 지형이라, 이어 할 때마다 나오는 "실험적인 세계" 경고를 건너뛴다. */
@Mixin(WorldOpenFlows.class)
abstract class WorldOpenFlowsMixin {
	@Inject(method = "askForBackup", at = @At("HEAD"), cancellable = true)
	private void rift$open(LevelStorageSource.LevelStorageAccess world, boolean old, Runnable go, Runnable no, CallbackInfo ci) {
		if (!old && world.getLevelId().startsWith("rift_")) {
			go.run();
			ci.cancel();
		}
	}
}
