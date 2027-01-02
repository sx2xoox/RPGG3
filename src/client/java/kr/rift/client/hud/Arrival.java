package kr.rift.client.hud;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.Prefs;
import kr.rift.world.Zones;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

/** 도시에 들어가는 동안의 화면과 게임이 켜지는 화면. */
public final class Arrival {
	private static final List<String> TIPS = List.of(
		"옥상 턱에 와이어를 걸면 바로 위로 올라섭니다", "결계는 맞기 직전에 켜면 피해 없이 받아칩니다", "과부하가 80%를 넘으면 모든 공격이 강해집니다",
		"질주하는 처음 잠깐은 공격이 스쳐 지나갑니다", "방벽 거인은 등의 핵이 약점입니다", "신호등이 빨간불이면 움직이지 마세요", "폐역에서 쓰러지면 가장 값진 두 개만 남습니다",
		"깨지기 쉬운 짐은 천천히 달려야 제값을 받습니다", "강물고기는 밤에 더 비싼 것이 뭅니다", "안 쓰는 장비는 분해해서 파편으로 바꾸세요", "좌초선의 사슬은 뛰어넘을 수 있습니다",
		"지하철은 문이 열렸을 때 걸어서 타면 됩니다", "옆에서 함께 싸운 사람도 자기 몫의 전리품을 받습니다", "근접 공격은 장전을 끊고 바로 나갑니다");
	private static int[][] rows;
	private static float shown;
	private static long last;
	private static String tip = TIPS.getFirst();

	/** 로딩이 아닌 화면이 그려지고 있다. 다음 로딩은 처음부터 센다. */
	public static void idle() {
		if (Minecraft.getInstance().gui.overlay() == null) {
			shown = 0;
		}
	}

	/** 지금 있는 곳을 적어 둔다. 다음에 들어갈 때 그 동네가 먼저 보인다. */
	public static void note() {
		var p = Minecraft.getInstance().player;
		if (p != null && p.tickCount % 100 == 0) {
			Prefs.get().zone = p.getY() < 58 ? "RUIN" : Zones.at(p.getX(), p.getZ()).name();
			Prefs.get().stage = Math.max(1, ClientState.now.stage());
			var s = Minecraft.getInstance().getCurrentServer();
			Prefs.get().online = s != null;
			if (s != null) {
				Prefs.get().server = s.ip;
			}
		}
	}

	private static String view(String zone) {
		return switch (zone) {
			case "APT" -> "apt";
			case "OLDTOWN" -> "market";
			case "RIVER" -> "river";
			case "PORT", "INDUSTRY", "SEA" -> "port";
			case "RUIN" -> "ruin";
			default -> "downtown";
		};
	}

	private static String name(String zone) {
		if (zone.equals("RUIN")) {
			return "지하";
		}
		try {
			return zone.isEmpty() ? "도심" : Zones.Zone.valueOf(zone).label;
		} catch (IllegalArgumentException e) {
			return "도심";
		}
	}

	/** 마인크래프트가 그때그때 띄우는 안내. 저장하고 나가는 중인지만 가린다. */
	public static void message(GuiGraphicsExtractor g, Component c) {
		String key = c.getContents() instanceof TranslatableContents t ? t.getKey() : "";
		boolean out = key.startsWith("menu.saving") || key.contains("disconnect");
		draw(g, out ? 1 : 0.1F, out ? "저장하고 나가는 중" : "도시를 준비하는 중");
	}

	public static void draw(GuiGraphicsExtractor g, float progress, String what) {
		Minecraft mc = Minecraft.getInstance();
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - last) / 1e9F);
		if (shown == 0) {
			tip = TIPS.get((int) Math.floorMod(now / 1000, TIPS.size()));
		}
		last = now;
		shown = Math.max(shown, Math.min(1, shown + Math.max(0.002F, (progress - shown) * 4 * dt)));
		shown = Math.min(shown, Math.max(progress + 0.04F, 0.02F));
		String zone = Prefs.get().zone;
		Draw all = new Draw(g, mc), d = new Draw(g, mc, true);
		all.photo(Rift.id("textures/gui/view/" + view(zone) + ".png"), 1.03F, 0, 0);
		all.dim(0x38080D14);
		for (int i = 0; i < 24; i++) {
			d.band(480 + i * 11.5F, 11.5F, (int) (0xB8 * Math.pow(i / 23.0, 1.4)) << 24 | 0x080D14);
		}
		mark(d, 42, 36, 19, 0xFFE8EEF2);
		String title = name(zone);
		d.text(title, 66, 628, 32, true, Hud.TEXT);
		float w = d.width(title, 32, true);
		String chip = "침식 " + Prefs.get().stage + "단계";
		float cw = d.width(chip, 14, true) + 18;
		d.panel(80 + w, 606, cw, 23, 4, 0xC0204552, 0xC01A3844, 0x6060C8DC);
		d.text(chip, 89 + w, 622.5F, 14, true, 0xFF7FDDEC);
		d.panel(55, 641, 1234, 60, 7, 0xD01A232D, 0xD8131A22, 0x8090A4B4);
		d.text(what, 72, 669, 16, false, Hud.TEXT);
		d.text(Math.round(shown * 100) + "%", 84 + d.width(what, 16, false), 669, 16, true, 0xFF9FE6F2);
		d.fill(72, 682, 1205, 686, 0x50889AA8);
		d.fill(72, 680, 72 + 1133 * shown, 688, 0x3050C8E6);
		d.fill(72, 682, 72 + 1133 * shown, 686, 0xFF6FD3EE);
		d.fill(1221, 653, 1222, 690, 0x40B8C8D4);
		float pulse = 0.65F + 0.35F * (float) Math.sin(now / 4e8);
		d.icon(Hud.icon("hex"), 1235, 651, 40, Math.round(255 * pulse) << 24 | 0x6FD3EE);
		d.center(tip, 672, 730, 15, false, 0xE0B4BEC6);
	}

	/** 글자표. h 는 높이. */
	static void mark(Draw d, float x, float y, float h, int color) {
		d.image(Hud.icon("wordmark"), x, y, h * 3.96F, h, color);
	}

	/** 게임을 켤 때와 리소스를 다시 읽을 때. */
	public static void boot(GuiGraphicsExtractor g, float progress, float alpha) {
		Draw d = new Draw(g, Minecraft.getInstance(), true);
		int a = Math.round(alpha * 255) << 24;
		d.dim(a | 0x0C1219);
		if (rows == null) {
			rows = read();
		}
		float h = 84, u = h / rows.length, x = 672 - h * 1.98F, y = 318;
		for (int i = 0; i < rows.length; i++) {
			for (int k = 0; k < rows[i].length; k += 2) {
				d.fill(x + rows[i][k] * u, y + i * u, x + rows[i][k + 1] * u, y + (i + 1) * u, a | 0xE6ECF0);
			}
		}
		d.fill(x, 446, x + h * 3.96F, 449, Math.round(alpha * 70) << 24 | 0x889AA8);
		d.fill(x, 446, x + h * 3.96F * progress, 449, a | 0x6FD3EE);
	}

	private static int[][] read() {
		try (var in = new BufferedReader(new InputStreamReader(Arrival.class.getResourceAsStream("/rift_mark.txt"), StandardCharsets.UTF_8))) {
			return in.lines().map(l -> java.util.Arrays.stream(l.split(" ")).filter(s -> !s.isEmpty()).mapToInt(Integer::parseInt).toArray()).toArray(int[][]::new);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private Arrival() {
	}
}
