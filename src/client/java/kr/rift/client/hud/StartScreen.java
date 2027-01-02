package kr.rift.client.hud;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import kr.rift.Rift;
import kr.rift.client.Prefs;
import kr.rift.client.fx.Sounds;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.storage.LevelSummary;

/** 첫 화면. 서버에 들어가거나 혼자 쓰는 도시를 연다. 접속이 끊겼을 때도 이 화면으로 돌아와 까닭을 보여 준다. */
public final class StartScreen extends TitleScreen {
	private static final float X0 = 157, X1 = 364, MID = 260.5F;
	private static final int CYAN = 0xFF6FD3EE, DIM = RiftScreen.DIM, TEXT = Hud.TEXT;
	private static final Pattern ADDRESS = Pattern.compile("[A-Za-z0-9.\\-:_]");
	private static final String VERSION = FabricLoader.getInstance().getModContainer("rift").orElseThrow().getMetadata().getVersion().getFriendlyString();

	private final List<RiftScreen.Spot> spots = new ArrayList<>();
	private final ServerStatusPinger pinger = new ServerStatusPinger();
	private final String why, reason;
	private boolean closed, play, typing;
	private String doomed = "";
	private int chosen;
	private List<LevelSummary> cities = List.of();
	private volatile ServerData server;
	private Draw d;
	private float mx, my, px, py;

	public StartScreen(String why, String reason) {
		this.why = why;
		this.reason = reason;
		closed = why == null;
	}

	/** 접속하지 못했거나 끊긴 뒤. 통신 오류는 사람이 읽을 말로 바꾸고, 서버가 적어 보낸 까닭은 그대로 보인다. */
	public static StartScreen after(Component title, Component reason) {
		String key = title.getContents() instanceof TranslatableContents t ? t.getKey() : "", why = reason.getContents() instanceof TranslatableContents t ? t.getKey() : "", raw = reason.getString(), low = raw.toLowerCase(java.util.Locale.ROOT);
		String said = why.equals("disconnect.genericReason") || low.contains("refused") || low.contains("timed out")
			? low.contains("timed out") ? "서버가 대답하지 않습니다. 잠시 뒤에 다시 접속하세요." : "서버가 꺼져 있거나 주소가 다릅니다."
			: why.equals("disconnect.endOfStream") || why.equals("multiplayer.disconnect.server_shutdown") ? "서버가 문을 닫았습니다." : raw;
		return new StartScreen(key.startsWith("connect.failed") ? "서버에 접속하지 못했습니다" : "연결이 끊겼습니다", said);
	}

	@Override
	protected void init() {
		refresh();
		ping();
	}

	private void refresh() {
		try {
			var store = minecraft.getLevelSource();
			store.loadLevelSummaries(store.findLevelCandidates()).thenAcceptAsync(l -> cities = l.stream().filter(s -> !s.isDisabled()).sorted().toList(), minecraft);
		} catch (RuntimeException e) {
			Rift.LOG.warn("저장된 도시를 읽지 못했다", e);
		}
	}

	private void ping() {
		String to = Prefs.get().server;
		if (!ServerAddress.isValidAddress(to)) {
			server = null;
			return;
		}
		ServerData s = new ServerData("RIFT", to, ServerData.Type.OTHER);
		s.setState(ServerData.State.PINGING);
		server = s;
		Thread.ofVirtual().start(() -> {
			try {
				pinger.pingServer(s, () -> { }, () -> s.setState(ServerData.State.SUCCESSFUL), EventLoopGroupHolder.remote(minecraft.options.useNativeTransport()));
			} catch (Exception e) {
				s.setState(ServerData.State.UNREACHABLE);
			}
		});
	}

	@Override
	public void tick() {
		pinger.tick();
	}

	@Override
	public void removed() {
		pinger.removeAll();
		Prefs.save();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		d = new Draw(g, minecraft, true);
		double gs = minecraft.getWindow().getGuiScale();
		mx = d.backX(minecraft.mouseHandler.getScaledXPos(minecraft.getWindow()) * gs);
		my = d.backY(minecraft.mouseHandler.getScaledYPos(minecraft.getWindow()) * gs);
		spots.clear();
		// 마우스를 따라 배경이 아주 조금 밀린다
		px += (Math.clamp(mx / Draw.W - 0.5F, -0.5F, 0.5F) - px) * 0.06F;
		py += (Math.clamp(my / Draw.H - 0.5F, -0.5F, 0.5F) - py) * 0.06F;
		new Draw(g, minecraft).photo(Rift.id("textures/gui/view/title.png"), 1.03F, -px * 0.02F, -py * 0.02F);
		d.panel(123, 105, 276, 545, 8, 0xE0222D39, 0xEC161E27, 0xA0607688);
		frame(133, 115, 256, 525);
		d.icon(Hud.icon("emblem"), 222, 138, 77, 0xFFA9B6C2);
		d.image(Hud.icon("wordmark_glow"), 157 - 26, 239 - 26, 207 + 52, 52.3F + 52, 0x905CCBE6);
		Arrival.mark(d, 157, 239, 52.3F, 0xFFE9F6FA);
		d.center("현대 도시 오픈월드 RPG", MID, 313, 14, false, DIM);
		d.fill(X0, 330, X1, 331, 0x50A8B8C4);
		if (play) {
			choose();
		} else {
			menu();
		}
		d.fill(X0, 585, X1, 586, 0x50A8B8C4);
		d.center("버전 " + VERSION, MID, 615, 14, false, 0xFFC4CED6);
		status();
		notice();
	}

	/** 판 안쪽의 가는 틀. 네 귀퉁이만 조금 밝다. */
	private void frame(float x, float y, float w, float h) {
		d.fill(x, y, x + w, y + 1, 0x28A8B8C4);
		d.fill(x, y + h, x + w, y + h + 1, 0x28A8B8C4);
		d.fill(x, y, x + 1, y + h, 0x28A8B8C4);
		d.fill(x + w, y, x + w + 1, y + h, 0x28A8B8C4);
		for (int i = 0; i < 4; i++) {
			float cx = i % 2 == 0 ? x : x + w - 21, cy = i < 2 ? y : y + h, ex = i % 2 == 0 ? x : x + w, ey = i < 2 ? y : y + h - 21;
			d.fill(cx, cy, cx + 22, cy + 1, 0xC0A8B8C4);
			d.fill(ex, ey, ex + 1, ey + 22, 0xC0A8B8C4);
		}
	}

	private void menu() {
		boolean go = Prefs.get().online ? server != null : !cities.isEmpty();
		item(0, 362, "시작하기", "start", true, () -> {
			play = true;
			doomed = "";
		});
		item(1, 411, "이어하기", "continue", go, () -> {
			if (Prefs.get().online) {
				connect();
			} else {
				open(cities.getFirst().getLevelId());
			}
		});
		item(2, 461, "설정", "settings", true, () -> minecraft.gui.setScreen(new PauseMenu(this)));
		item(3, 510, "나가기", "quit", true, minecraft::stop);
	}

	private void item(int i, float y, String label, String name, boolean can, Runnable act) {
		if (can && over(X0, y, X1 - X0, 39)) {
			chosen = i;
		}
		boolean on = can && chosen == i;
		if (on) {
			for (int k = 3; k > 0; k--) {
				d.panel(X0 - k * 2, y - k * 2, X1 - X0 + k * 4, 39 + k * 4, 5 + k * 2, 0, 0, (k == 3 ? 0x14 : k == 2 ? 0x24 : 0x40) << 24 | 0x3FC8E0);
			}
			d.fill(X0 - 5, y + 9, X0 - 3, y + 30, CYAN);
			d.fill(X1 + 3, y + 9, X1 + 5, y + 30, CYAN);
		}
		d.panel(X0, y, X1 - X0, 39, 5, on ? 0xC8285A6A : 0x80323F4C, on ? 0xC8204854 : 0x80283440, on ? CYAN : 0x707890A0);
		d.center(label, MID, y + 25.5F, 17, true, can ? TEXT : 0x60B4BEC6);
		if (can) {
			spot(X0, y, X1 - X0, 39, name, act);
		}
	}

	/** 서버 주소를 적거나 혼자 쓰는 도시를 고른다. */
	private void choose() {
		String to = Prefs.get().server;
		boolean good = ServerAddress.isValidAddress(to);
		d.text("서버", X0, 357, 13, true, DIM);
		d.panel(X0, 365, 147, 33, 4, 0xC0121A22, 0xC0121A22, typing ? CYAN : 0x707890A0);
		String shown = to;
		while (d.width(shown, 13, false) > 126) {
			shown = shown.substring(1);
		}
		d.text(to.isEmpty() && !typing ? "주소를 적으세요" : shown, X0 + 10, 386, 13, false, to.isEmpty() ? RiftScreen.FAINT : TEXT);
		if (typing && System.currentTimeMillis() / 500 % 2 == 0) {
			float cx = X0 + 11 + d.width(shown, 13, false);
			d.fill(cx, 374, cx + 1, 390, CYAN);
		}
		spot(X0, 365, 147, 33, "address", () -> typing = true);
		small(X0 + 153, 365, 54, 33, "접속", "connect", good, this::connect);
		d.text("혼자 하기", X0, 423, 13, true, DIM);
		for (int i = 0; i < Math.min(3, cities.size()); i++) {
			LevelSummary s = cities.get(i);
			String id = s.getLevelId();
			float y = 431 + i * 34;
			boolean sure = doomed.equals(id);
			d.panel(X0, y, X1 - X0, 30, 4, over(X0, y, 172, 30) ? 0xA0344250 : 0x80283440, 0x80283440, 0x607890A0);
			String name = s.getLevelName();
			while (d.width(name, 13, true) > 82) {
				name = name.substring(0, name.length() - 1);
			}
			d.text(name, X0 + 10, y + 20, 13, true, TEXT);
			d.right(sure ? "정말 지울까요" : ago(s.getLastPlayed()), X1 - 34, y + 19.5F, 12, false, sure ? RiftScreen.BAD : DIM);
			d.center("×", X1 - 15, y + 20.5F, 15, true, sure || over(X1 - 30, y, 30, 30) ? RiftScreen.BAD : RiftScreen.FAINT);
			spot(X1 - 30, y, 30, 30, "delete." + i, () -> {
				if (sure) {
					delete(id);
				} else {
					doomed = id;
				}
			});
			spot(X0, y, X1 - X0 - 30, 30, "city." + i, () -> open(id));
		}
		if (cities.isEmpty()) {
			d.text("아직 만든 도시가 없습니다", X0, 452, 13, false, RiftScreen.FAINT);
		}
		small(X0, 539, 136, 34, "새 도시 만들기", "create", true, this::create);
		small(X0 + 142, 539, 65, 34, "뒤로", "back", true, () -> play = false);
	}

	private void small(float x, float y, float w, float h, String label, String name, boolean can, Runnable act) {
		boolean on = can && over(x, y, w, h);
		d.panel(x, y, w, h, 4, on ? 0xC8285A6A : 0xA0323F4C, on ? 0xC8204854 : 0xA0283440, on ? CYAN : 0x707890A0);
		d.center(label, x + w / 2, y + h / 2 + 5, 13, true, can ? TEXT : 0x60B4BEC6);
		if (can) {
			spot(x, y, w, h, name, act);
		}
	}

	private static String ago(long at) {
		long min = Math.max(0, (System.currentTimeMillis() - at) / 60000);
		return min < 1 ? "방금" : min < 60 ? min + "분 전" : min < 1440 ? min / 60 + "시간 전" : min / 1440 + "일 전";
	}

	/** 오른쪽 아래의 서버 상태. 주소가 없으면 보이지 않는다. */
	private void status() {
		ServerData s = server;
		if (s == null) {
			return;
		}
		String t = switch (s.state()) {
			case INITIAL, PINGING -> "서버 확인 중";
			case UNREACHABLE -> "서버에 연결할 수 없음";
			case INCOMPATIBLE -> "서버와 버전이 다름";
			case SUCCESSFUL -> "서버 열림" + (s.players == null ? "" : " · " + s.players.online() + "명");
		};
		int c = s.state() == ServerData.State.SUCCESSFUL ? 0xFF4CD8F0 : s.state() == ServerData.State.PINGING ? 0xFF9AA6B0 : RiftScreen.BAD;
		float w = d.width(t, 13, false) + 36;
		d.panel(1326 - w, 714, w, 25, 5, 0xD8202A34, 0xD8182029, 0x607890A0);
		d.panel(1326 - w + 10, 723, 7, 7, 3.5F, c, c, 0);
		d.text(t, 1326 - w + 24, 731.5F, 13, false, 0xFFC8D2DA);
	}

	/** 접속이 끊긴 까닭. */
	private void notice() {
		if (closed) {
			return;
		}
		List<String> lines = reason.lines().filter(l -> !l.isBlank()).limit(3).toList();
		float h = 84 + lines.size() * 20, y = 650 - h;
		d.panel(419, y, 380, h, 7, 0xF0222D39, 0xF0161E27, 0x90A85A54);
		d.fill(419, y + 8, 422, y + h - 8, RiftScreen.BAD);
		d.text(why, 440, y + 29, 16, true, TEXT);
		float ly = y + 53;
		for (String l : lines) {
			String t = l;
			while (d.width(t, 13, false) > 335) {
				t = t.substring(0, t.length() - 1);
			}
			d.text(t, 440, ly, 13, false, DIM);
			ly += 20;
		}
		small(701, y + h - 41, 82, 28, "닫기", "close", true, () -> closed = true);
		if (ServerAddress.isValidAddress(Prefs.get().server)) {
			small(599, y + h - 41, 96, 28, "다시 접속", "again", true, this::connect);
		}
	}

	private void connect() {
		String to = Prefs.get().server;
		if (!ServerAddress.isValidAddress(to)) {
			return;
		}
		Prefs.get().online = true;
		ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(to), new ServerData("RIFT", to, ServerData.Type.OTHER), false, null);
	}

	private void open(String id) {
		Prefs.get().online = false;
		minecraft.createWorldOpenFlows().openWorld(id, () -> minecraft.gui.setScreen(this));
	}

	private void create() {
		Prefs p = Prefs.get();
		p.online = false;
		p.zone = "";
		p.stage = 1;
		int n = 1;
		while (minecraft.getLevelSource().levelExists("rift_" + n)) {
			n++;
		}
		var set = new LevelSettings("내 도시 " + n, GameType.ADVENTURE, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), false, WorldDataConfiguration.DEFAULT);
		var key = ResourceKey.create(Registries.WORLD_PRESET, Identifier.parse("rift:city"));
		minecraft.createWorldOpenFlows().createFreshLevel("rift_" + n, set, WorldOptions.defaultWithRandomSeed(), a -> a.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(key).value().createWorldDimensions(), this);
	}

	private void delete(String id) {
		try (var a = minecraft.getLevelSource().createAccess(id)) {
			a.deleteLevel();
		} catch (java.io.IOException e) {
			Rift.LOG.warn("도시를 지우지 못했다", e);
		}
		doomed = "";
		refresh();
	}

	private boolean over(float x, float y, float w, float h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void spot(float x, float y, float w, float h, String name, Runnable act) {
		spots.add(new RiftScreen.Spot(x, y, w, h, name, act));
	}

	private boolean press(String name) {
		for (RiftScreen.Spot s : spots) {
			if (s.name().equals(name)) {
				Sounds.own("tick");
				s.act().run();
				return true;
			}
		}
		return false;
	}

	double[] locate(String name) {
		return spots.stream().filter(s -> s.name().equals(name)).findFirst().map(s -> d.onWindow(s.x() + s.w() / 2, s.y() + s.h() / 2)).orElse(null);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		if (d == null || !e.isLeftMouse()) {
			return false;
		}
		typing = false;
		double gs = Minecraft.getInstance().getWindow().getGuiScale();
		float x = d.backX(e.x() * gs), y = d.backY(e.y() * gs);
		for (RiftScreen.Spot s : List.copyOf(spots)) {
			if (s.has(x, y)) {
				return press(s.name());
			}
		}
		return false;
	}

	@Override
	public boolean charTyped(CharacterEvent e) {
		Prefs p = Prefs.get();
		if (typing && p.server.length() < 80 && ADDRESS.matcher(e.codepointAsString()).matches()) {
			p.server += e.codepointAsString();
			return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		Prefs p = Prefs.get();
		if (typing) {
			if (e.isPaste()) {
				String clip = minecraft.keyboardHandler.getClipboard().strip();
				p.server = clip.chars().mapToObj(Character::toString).filter(c -> ADDRESS.matcher(c).matches()).limit(80).collect(java.util.stream.Collectors.joining());
			} else if (e.key() == InputConstants.KEY_BACKSPACE && !p.server.isEmpty()) {
				p.server = e.hasControlDown() ? "" : p.server.substring(0, p.server.length() - 1);
			} else if (e.isConfirmation()) {
				press("connect");
			} else if (e.isEscape()) {
				typing = false;
				ping();
			}
			return true;
		}
		if (e.isEscape()) {
			play = false;
			closed = true;
			return true;
		}
		if (play) {
			return false;
		}
		if (e.isUp() || e.isDown()) {
			chosen = Math.floorMod(chosen + (e.isDown() ? 1 : -1), 4);
			return true;
		}
		return e.isConfirmation() && press(List.of("start", "continue", "settings", "quit").get(chosen));
	}
}
