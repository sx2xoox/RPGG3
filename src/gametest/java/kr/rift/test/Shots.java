package kr.rift.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

/** 실제 클라이언트에서 정해진 지점의 화면을 찍는다. -Drift.shots=이름,이름 으로 고른다. */
public final class Shots implements FabricClientGameTest {
	private record Shot(String name, double x, double y, double z, float yaw, float pitch, int time) {
	}

	private static final List<Shot> ALL = List.of(
		new Shot("corner", 8.5, 66.5, 8.5, 135, -7, 12900),
		new Shot("store", 0.5, 65, 0.5, 138, -4, 12900),
		new Shot("alley", 14, 65.1, 32.5, 270, 0, 12900),
		new Shot("bus", 18, 65, 0.5, 300, -3, 12900),
		new Shot("street", 1, 65, 46, 180, -4, 12900),
		new Shot("walk", 40.5, 65, 7.5, 98, -4, 12900),
		new Shot("aerial", 46, 100, 46, 135, 32, 12500),
		new Shot("day", 8.5, 66.5, 8.5, 135, -7, 6000));

	@Override
	public void runTest(ClientGameTestContext ctx) {
		String want = System.getProperty("rift.shots", "corner");
		Set<String> names = Set.of(want.split(","));
		List<Shot> shots = new ArrayList<>(ALL.stream().filter(s -> names.contains(s.name)).toList());
		ctx.runOnClient(mc -> {
			mc.options.renderDistance().set(Integer.getInteger("rift.dist", 6));
			mc.options.simulationDistance().set(5);
			mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
			mc.options.fov().set(75);
		});
		ctx.getInput().resizeWindow(256, 144);     // CPU 렌더링이라 로딩 중에는 작게
		try (TestSingleplayerContext game = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(ui -> {
			var preset = ui.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(ResourceKey.create(Registries.WORLD_PRESET, Identifier.parse("rift:city")));
			ui.setWorldType(new WorldCreationUiState.WorldTypeEntry(preset));
			ui.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
		}).create()) {
			var server = game.getServer();
			server.runCommand("gamerule minecraft:advance_time false");
			server.runCommand("gamerule minecraft:advance_weather false");
			server.runCommand("gamerule minecraft:send_command_feedback false");
			for (Shot s : shots) {
				server.runCommand("time set " + s.time);
				server.runCommand("gamemode spectator @a");
				server.runCommand("tp @a " + s.x + " " + s.y + " " + s.z + " " + s.yaw + " " + s.pitch);
				ctx.waitTicks(10);
				game.getConnection().waitForChunksRender(true, 1200);
				System.out.println("[촬영] " + s.name + " 청크 준비됨");
				ctx.getInput().resizeWindow(1280, 720);
				ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
				ctx.waitTicks(3);
				ctx.takeScreenshot(TestScreenshotOptions.of(s.name).disableCounterPrefix());
				ctx.getInput().resizeWindow(256, 144);
			}
		}
	}
}
