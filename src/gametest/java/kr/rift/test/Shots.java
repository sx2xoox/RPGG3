package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import kr.rift.client.ClientState;
import kr.rift.combat.TrainingTarget;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

/** 실제 클라이언트에서 정해진 지점의 화면을 찍는다. -Drift.shots=이름,이름 으로 고른다. */
public final class Shots implements FabricClientGameTest {
	private record Shot(String name, double x, double y, double z, float yaw, float pitch, int time) {
	}

	private static final List<Shot> ALL = List.of(
		// 타이틀과 로딩에 쓰는 배경. 찍은 뒤 tools/assets/views.py 로 옮긴다
		new Shot("view_title_a", 73.5, 67.4, 74, 205, -12, 12900),
		new Shot("view_title_b", 64, 69, 76, 208, -8, 12900),
		new Shot("view_title_c", 70, 72, 82, 200, -6, 12900),
		new Shot("view_downtown", 9.5, 68.5, 9.5, 135, -5, 12900),
		new Shot("view_apt", 704, 72, 122, 100, -8, 12900),
		new Shot("view_market", -572, 66.8, 32, 270, -3, 12900),
		new Shot("view_river", 44, 66, 748, 60, -7, 12900),
		new Shot("view_port", -2206, 80, -40, 215, 4, 12900),
		new Shot("view_ruin", 316, 51, 191.5, 264, 2, 12900),
		new Shot("mobs", 0.5, 65, 13, 180, 0, 6000),
		new Shot("crew", 18, 65, 0.5, 90, 0, 12900),
		new Shot("fish", -109, 62, 744, 0, 0, 13300),
		new Shot("dock", kr.rift.world.Dock.HORN.getX() - 3.5, 65, kr.rift.world.Dock.HORN.getZ() + 0.5, 270, 4, 12700),
		new Shot("grow", 18, 65, 0.5, 90, 0, 12900),
		new Shot("home", 18, 65, 0.5, 90, 0, 13600),
		new Shot("street", 7.8, 65, 22.5, 180, 0, 2000),
		new Shot("outfit", 18, 65, 0.5, 90, 0, 6000),
		new Shot("map", 18, 65, 0.5, 90, 0, 12900),
		new Shot("parcel", 20.5, 65, 4.5, 270, 0, 13300),
		new Shot("craft", -541.5, 64.6, 3.5, 0, -2, 12900),
		new Shot("menu", 18, 65, 0.5, 90, 0, 12900),
		new Shot("alarm", 11, 66, 11, 135, -12, 13600),
		new Shot("guns", 6.5, 65, 30.5, 180, 0, 6000),
		new Shot("codex", 9.5, 65, 9.5, 135, 2, 15500),
		new Shot("weekly", 9.5, 65, 9.5, 135, 2, 15500),
		new Shot("rain", 9.5, 65, 9.5, 135, 2, 15500),
		new Shot("mall_look", 251.5, 65, 205.5, 0, 0, 5000),
		new Shot("mall_run", 251.5, 65, 198.5, 0, 0, 5000),
		new Shot("sky_look", -1590.5, 66, -1670.5, 135, 0, 5000),
		new Shot("sky_run", -1590.5, 66, -1670.5, 135, 0, 5000),
		new Shot("tunnel_look", 2222.5, 65, -191.5, -90, 0, 5000),
		new Shot("tunnel_run", 2222.5, 65, -191.5, -90, 0, 5000),
		new Shot("raid_out", 311.5, 65, 185.5, 90, 0, 12900),
		new Shot("raid_boss", 311.5, 65, 185.5, 90, 0, 12900),
		new Shot("raid_fail", 311.5, 65, 185.5, 90, 0, 12900),
		new Shot("below", 0.5, 65, 13, 180, -4, 12900),
		new Shot("below_crawler", 18, 65, 0.5, 90, 0, 12900),
		new Shot("below_dynamo", 18, 65, 0.5, 90, 0, 12900),
		new Shot("below_dozer", 18, 65, 0.5, 90, 0, 12900),
		new Shot("below_lasttrain", 22, 65, 0.5, 90, 0, 12900),
		new Shot("water_ski", -250, 66, 760, 180, 0, 12700),
		new Shot("water_ferry_run", -250, 66, 760, 180, 0, 12700),
		new Shot("park_look", 684.5, 65, -711.5, 180, 0, 13100),
		new Shot("park_run", 684.5, 65, -707.5, 180, 0, 13100),
		new Shot("elite_look", 0.5, 65, 15, 180, -8, 13100),
		new Shot("elite_hunt", 0.5, 65, 13, 180, -4, 13100),
		new Shot("elite_alpha", 18, 65, 0.5, 90, 0, 13100),
		new Shot("elite_lamp", 18, 65, 0.5, 90, 0, 13100),
		new Shot("elite_golem", 18, 65, 0.5, 90, 0, 13100),
		new Shot("elite_teller", 18, 65, 0.5, 90, 0, 13100),
		new Shot("hunt_hound", 18, 65, 0.5, 90, 0, 12900),
		new Shot("hunt_sentinel", 18, 65, 0.5, 90, 0, 12900),
		new Shot("hunt_bulwark", 18, 65, 0.5, 90, 0, 12900),
		new Shot("boss", 20, 65, 0.5, 90, 0, 12900),
		new Shot("rift", 73.5, 66.6, 74, 222, -13, 12900),
		new Shot("rift_near", 94.5, 65.6, 68, 170, -28, 12900),
		new Shot("rift_road", 70, 70, 74, 232, 22, 12900),
		new Shot("rift_far", 58, 66, 66, 262, -4, 12900),
		new Shot("nest", 78, 65, 70.5, 250, 0, 12900),
		new Shot("arms", 18, 65, 0.5, 90, 0, 12900),
		new Shot("loot", 18, 65, 0.5, 90, 0, 12900),
		new Shot("ride", 18, 65, 0.5, 90, 0, 12900),
		new Shot("poster", 40, 66, 62, 280, -8, 12900),
		new Shot("metro", 18, 65, 0.5, 90, 0, 12900),
		new Shot("subway", 18, 65, 0.5, 90, 0, 12900),
		new Shot("ruin_a", 298, 66, 198, 210, -6, 12900),
		new Shot("ruin_b", 381, 67, 188, 60, 4, 12900),
		new Shot("ruin_c", 326, 58, 191, 270, 0, 12900),
		new Shot("ruin_d", 362, 58, 193, 80, 2, 12900),
		new Shot("ruin_e", 316, 51, 191.5, 264, 2, 12900),
		new Shot("ruin_f", 362, 52, 202, 108, 12, 12900),
		new Shot("ruin_g", 380, 51, 192, 270, 14, 12900),
		new Shot("ruin_h", 398, 39, 191.5, 270, -8, 12900),
		new Shot("ruin_i", 470, 42, 180, 68, -10, 12900),
		new Shot("ruin_j", 430, 41, 176, 300, -10, 12900),
		new Shot("ruin_k", 434, 52.6, 212.5, 262, 8, 12900),
		new Shot("ruin_l", 384, 58, 212.5, 270, 0, 12900),
		new Shot("ruin_m", 309, 51, 191.5, 90, 0, 12900),
		new Shot("ruin_n", 347, 58, 206, 300, 5, 12900),
		new Shot("shop", 18, 65, 0.5, 90, 0, 12900),
		new Shot("wire", 18, 65, 0.5, 90, 0, 12900),
		new Shot("fight", 18, 65, 0.5, 90, 0, 12900),
		new Shot("corner", 8.5, 66.5, 8.5, 135, -7, 12900),
		new Shot("store", 0.5, 65, 0.5, 138, -4, 12900),
		new Shot("alley", 14, 65.1, 32.5, 270, 0, 12900),
		new Shot("bus", 18, 65, 0.5, 300, -3, 12900),
		new Shot("street", 1, 65, 46, 180, -4, 12900),
		new Shot("walk", 40.5, 65, 7.5, 98, -4, 12900),
		new Shot("aerial", 46, 100, 46, 135, 32, 12500),
		new Shot("quest", 0.5, 65, 0.5, 180, 0, 12900),
		new Shot("survey", 0.5, 65, 0.5, 0, 0, 6000),
		new Shot("apt", 690, 84, 210, 150, 12, 12900),
		new Shot("apt_yard", 700, 70, 118, 100, -2, 12900),
		new Shot("market", -572, 66.5, 32, 270, -2, 12900),
		new Shot("market_road", -583, 71, 4, 320, 4, 12900),
		new Shot("old", -760, 74, 60, 130, 14, 12900),
		new Shot("river", 44, 64, 748, 60, -6, 12900),
		new Shot("river_low", 116, 67, 742, 38, 8, 12900),
		new Shot("river_arch", 560, 84, 700, 320, 8, 12900),
		new Shot("deck", 2, 76, 780, 0, -10, 12900),
		new Shot("port", -2206, 84, -40, 215, 8, 12900),
		new Shot("port_yard", -2190, 66, 60, 200, -6, 12900),
		new Shot("shed", -2060, 66, 20, 250, -4, 12900),
		new Shot("plant", -1560, 120, 100, 220, 30, 12900),
		new Shot("hill", -1500, 100, -1700, 180, 10, 12900),
		new Shot("town_south", 300, 110, 1300, 220, 22, 12900),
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
		if (names.contains("bake")) {
			ctx.runOnClient(mc -> Bake.run());
			return;
		}
		if (names.contains("title")) {
			Titles.run(ctx);
			if (names.size() == 1) {
				return;
			}
		}
		TestWorldSave save;
		try (TestSingleplayerContext game = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(ui -> {
			var preset = ui.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(ResourceKey.create(Registries.WORLD_PRESET, Identifier.parse("rift:city")));
			ui.setWorldType(new WorldCreationUiState.WorldTypeEntry(preset));
			ui.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
		}).create()) {
			var server = game.getServer();
			server.runCommand("gamerule minecraft:advance_time false");
			server.runCommand("gamerule minecraft:advance_weather false");
			server.runCommand("gamerule minecraft:send_command_feedback false");
			save = game.getWorldSave();
			// 다른 시험이 길 위에서 싸우는 동안에는 차와 시민을 내보내지 않는다
			kr.rift.street.Street.on = false;
			for (Shot s : shots) {
				server.runCommand("time set " + s.time);
				server.runCommand("gamemode spectator @a");
				server.runCommand("tp @a " + s.x + " " + s.y + " " + s.z + " " + s.yaw + " " + s.pitch);
				ctx.waitTicks(10);
				game.getConnection().waitForChunksRender(true, 1200);
				System.out.println("[촬영] " + s.name + " 청크 준비됨");
				if (s.name.startsWith("view_")) {
					ctx.runOnClient(mc -> mc.options.renderDistance().set(8));
					ctx.waitTicks(200);
					ctx.getInput().resizeWindow(1920, 1080);
					ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
					ctx.waitTicks(3);
					ctx.takeScreenshot(TestScreenshotOptions.of(s.name).disableCounterPrefix());
					ctx.getInput().resizeWindow(256, 144);
					ctx.runOnClient(mc -> mc.options.renderDistance().set(6));
					continue;
				}
				if (s.name.equals("survey")) {
					survey(game);
					continue;
				}
				if (s.name.equals("quest")) {
					Quests.run(ctx, game);
					continue;
				}
				if (s.name.equals("ride")) {
					Rides.ride(ctx, game);
					continue;
				}
				if (s.name.equals("poster")) {
					poster(ctx, game);
					continue;
				}
				if (s.name.equals("metro")) {
					Transits.look(ctx, game);
					continue;
				}
				if (s.name.equals("subway")) {
					Transits.ride(ctx, game);
					continue;
				}
				if (s.name.equals("shop")) {
					Deals.run(ctx, game);
					continue;
				}
				if (s.name.equals("wire")) {
					Rides.wire(ctx, game);
					continue;
				}
				if (s.name.equals("arms")) {
					Loots.arms(ctx, game);
					continue;
				}
				if (s.name.equals("loot")) {
					Loots.loot(ctx, game);
					continue;
				}
				if (s.name.startsWith("fight")) {
					fight(ctx, game, s.name);
					continue;
				}
				if (s.name.equals("mobs")) {
					Mobs.gallery(ctx, game);
					continue;
				}
				if (s.name.equals("nest")) {
					Mobs.nest(ctx, game);
					continue;
				}
				if (s.name.equals("crew")) {
					Guests.run(ctx, game);
					continue;
				}
				if (s.name.equals("fish")) {
					Anglers.run(ctx, game);
					continue;
				}
				if (s.name.equals("dock")) {
					Docks.run(ctx, game);
					continue;
				}
				if (s.name.equals("parcel")) {
					Parcels.run(ctx, game);
					continue;
				}
				if (s.name.equals("craft")) {
					Crafts.run(ctx, game);
					continue;
				}
				if (s.name.equals("grow")) {
					Grows.run(ctx, game);
					continue;
				}
				if (s.name.equals("home")) {
					Homes.run(ctx, game);
					continue;
				}
				if (s.name.equals("street")) {
					Streets.run(ctx, game);
					continue;
				}
				if (s.name.equals("outfit")) {
					Outfits.run(ctx, game);
					continue;
				}
				if (s.name.equals("map")) {
					Maps.run(ctx, game);
					continue;
				}
				if (s.name.equals("menu")) {
					Menus.run(ctx, game);
					continue;
				}
				if (s.name.equals("alarm")) {
					Alarms.run(ctx, game);
					continue;
				}
				if (s.name.equals("codex")) {
					Codexes.run(ctx, game);
					continue;
				}
				if (s.name.equals("weekly")) {
					Weeks.run(ctx, game);
					continue;
				}
				if (s.name.equals("rain")) {
					Rains.run(ctx, game);
					continue;
				}
				if (s.name.equals("guns")) {
					Guns.run(ctx, game);
				}
				if (s.name.startsWith("water")) {
					Waters w = new Waters(ctx, game);
					if (s.name.equals("water_ski")) {
						w.ski();
					} else {
						w.ferry();
					}
				}
				if (s.name.startsWith("raid") || s.name.startsWith("mall") || s.name.startsWith("tunnel") || s.name.startsWith("sky") || s.name.startsWith("park")) {
					Raids.run(ctx, game, s.name);
					continue;
				}
				if (s.name.equals("below")) {
					Mobs.below(ctx, game);
					continue;
				}
				if (s.name.startsWith("below_")) {
					Mobs.below(ctx, game, s.name);
					continue;
				}
				if (s.name.startsWith("elite_")) {
					Elites.run(ctx, game, s.name);
					continue;
				}
				if (s.name.startsWith("hunt") || s.name.equals("boss")) {
					Mobs.hunt(ctx, game, s.name);
					continue;
				}
				ctx.getInput().resizeWindow(1280, 720);
				ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
				ctx.waitTicks(3);
				ctx.takeScreenshot(TestScreenshotOptions.of(s.name).disableCounterPrefix());
				ctx.getInput().resizeWindow(256, 144);
			}
		}
		if (names.contains("loot")) {
			try (TestSingleplayerContext game = save.open()) {
				Loots.reopened(ctx, game);
			}
		}
	}

	/** 생성기만 직접 돌려 월드 전체에서 고르게 뽑은 청크를 지어 보고, 빈 땅과 걸린 시간을 확인한다. */
	private static void survey(TestSingleplayerContext game) {
		game.getServer().runOnServer(server -> {
			var level = server.overworld();
			List<Long> times = new ArrayList<>();
			// 간격 7 은 도로 격자(4.5 × 4 칸)와 어긋나서 필지의 모든 자리를 고루 밟는다
			for (int cx = -156; cx < 156; cx += 7) {
				for (int cz = -156; cz < 156; cz += 7) {
					var chunk = new net.minecraft.world.level.chunk.ProtoChunk(new net.minecraft.world.level.ChunkPos(cx, cz), net.minecraft.world.level.chunk.UpgradeData.EMPTY, level, level.palettedContainerFactory(), null);
					long t = System.nanoTime();
					kr.rift.world.CityPlan.build(new kr.rift.world.Canvas(chunk));
					times.add(System.nanoTime() - t);
					var pos = new net.minecraft.core.BlockPos.MutableBlockPos();
					for (int k = 0; k < 256; k++) {
						int y = 319;
						while (y > 0 && chunk.getBlockState(pos.set(cx * 16 + k % 16, y, cz * 16 + k / 16)).isAir()) {
							y--;
						}
						if (y < 59) {
							throw new AssertionError("땅이 비었다: " + pos + " 높이 " + y);
						}
					}
				}
			}
			int n = times.size();
			times.subList(0, 100).clear();        // 처음 백 개는 JIT 예열
			times.sort(null);
			double mean = times.stream().mapToLong(Long::longValue).average().orElseThrow() / 1e6;
			double p99 = times.get(times.size() * 99 / 100) / 1e6;
			System.out.println(String.format("[시험] 청크 %d개, 평균 %.1fms, 99%% %.1fms, 최대 %.1fms", n, mean, p99, times.getLast() / 1e6));
			if (mean > 10 || p99 > 50) {
				throw new AssertionError("청크 생성이 느리다");
			}
			// 의뢰 장소는 모두 서 있을 수 있는 자리여야 한다
			java.util.Random r = new java.util.Random(11);
			for (var c : kr.rift.quest.Script.all()) {
				for (int k = 0; k < (c.errand() ? 12 : 1); k++) {
					var p = c.fixed() != null ? c.fixed() : kr.rift.world.Places.near(r.nextInt(3000) - 1500, r.nextInt(3000) - 1500, c.kind(), r);
					for (var g : c.mission(p).goals()) {
						for (var at : g.points()) {
							if (g.type() == kr.rift.quest.Goal.Type.NEST) {
								continue;
							}
							int x = (int) Math.floor(at.x()), z = (int) Math.floor(at.z());
							var chunk = new net.minecraft.world.level.chunk.ProtoChunk(new net.minecraft.world.level.ChunkPos(x >> 4, z >> 4), net.minecraft.world.level.chunk.UpgradeData.EMPTY, level, level.palettedContainerFactory(), null);
							kr.rift.world.CityPlan.build(new kr.rift.world.Canvas(chunk));
							int floor = (int) Math.floor(at.y()) - 1;     // 강가처럼 도로보다 낮은 자리도 있다
							for (int y = floor; y < floor + 3; y++) {
								var pos = new net.minecraft.core.BlockPos(x, y, z);
								boolean solid = !chunk.getBlockState(pos).getCollisionShape(chunk, pos).isEmpty();
								if (solid != (y == floor)) {
									throw new AssertionError(c.id() + " 의 " + g.text() + " 자리가 막혔다: " + pos + " " + chunk.getBlockState(pos));
								}
							}
						}
					}
				}
			}
			System.out.println("[시험] 통과: 월드 생성과 의뢰 장소");
		});
	}

	/** 진짜 키 입력으로 싸워 보고, 서버 상태가 규칙대로 바뀌는지 확인하며 장면을 찍는다. */
	private static void fight(ClientGameTestContext ctx, TestSingleplayerContext game, String name) {
		var in = ctx.getInput();
		game.getServer().runCommand("gamemode adventure @a");
		game.getServer().runCommand("execute as @p at @s run rift train");
		ctx.waitTicks(20);
		snapNow(ctx, name + "_idle");
		check(ctx, "표적 3개", () -> ClientState.now.goalMax() == 3 && ClientState.now.mag() == 24);
		aim(ctx, 1);
		in.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(8);
		snapNow(ctx, name + "_rifle");
		for (int i = 0; i < 6; i++) {
			aim(ctx, 1);
			ctx.waitTicks(5);
		}
		in.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		check(ctx, "탄약이 줄었다", () -> ClientState.now.mag() < 24);
		check(ctx, "과부하가 쌓였다", () -> ClientState.now.overload() > 0);
		check(ctx, "표적을 쓰러뜨렸다", () -> ClientState.now.goal() >= 1);
		in.pressKey(InputConstants.KEY_R);
		ctx.waitTicks(4);
		check(ctx, "장전 중", () -> ClientState.now.reload() > 0);
		ctx.waitTicks(40);
		check(ctx, "장전 완료", () -> ClientState.now.mag() == 24 && ClientState.now.reserve() < 96);
		game.getServer().runCommand("execute as @p at @s run rift train");
		ctx.waitTicks(20);
		aim(ctx, 1);
		in.pressKey(InputConstants.KEY_F);
		ctx.waitTicks(2);
		snapNow(ctx, name + "_shock");
		check(ctx, "전격탄 마나 소모", () -> ClientState.now.mana() < 70);
		in.pressKey(InputConstants.KEY_E);
		ctx.waitTicks(3);
		snapNow(ctx, name + "_ward");
		check(ctx, "결계 켜짐, 보관함은 안 열림", () -> ClientState.now.ward() > 0 && Minecraft.getInstance().gui.screen() == null);
		in.pressKey(InputConstants.KEY_2);
		ctx.waitTicks(12);
		in.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(2);
		snapNow(ctx, name + "_blade");
		in.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
	}

	static void aim(ClientGameTestContext ctx, int i) {
		ctx.runOnClient(mc -> {
			var list = mc.level.getEntitiesOfClass(TrainingTarget.class, mc.player.getBoundingBox().inflate(40), e -> e.isAlive());
			list.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(mc.player)));
			mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, list.get(Math.min(i, list.size() - 1)).position().add(0, 1.45, 0));
		});
	}

	static void check(ClientGameTestContext ctx, String what, java.util.function.BooleanSupplier ok) {
		boolean pass = ctx.computeOnClient(mc -> ok.getAsBoolean());
		System.out.println("[확인] " + (pass ? "통과 " : "실패 ") + what + " " + ClientState.now);
		if (!pass) {
			throw new AssertionError(what);
		}
	}

	/** 런처 배경으로 쓰는 침식 거리의 큰 사진. tools/launcher/art.py 가 다듬는다. */
	private static void poster(ClientGameTestContext ctx, TestSingleplayerContext game) {
		ctx.runOnClient(mc -> mc.options.fov().set(50));
		var server = game.getServer();
		server.runCommand("time set 108900");     // 그믐: 길 끝에 달이 뜨지 않는다
		server.runCommand("tp @a 69 65 60 268 -12");
		ctx.waitTicks(10);
		game.getConnection().waitForChunksRender(true, 1200);
		ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
		ctx.waitTicks(2);
		ctx.takeScreenshot(TestScreenshotOptions.of("poster").disableCounterPrefix().withSize(2560, 1440));
		ctx.runOnClient(mc -> mc.options.fov().set(75));
	}

	static void snapNow(ClientGameTestContext ctx, String name) {
		ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
		ctx.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720));
	}
}
