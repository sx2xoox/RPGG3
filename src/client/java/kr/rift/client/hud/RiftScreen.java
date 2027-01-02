package kr.rift.client.hud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import kr.rift.client.ClientState;
import kr.rift.client.fx.Sounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** 직접 그리는 전체 화면의 바탕: 머리줄, 세 칸짜리 판, 단추. */
abstract class RiftScreen extends Screen {
	static final int TEXT = Hud.TEXT, DIM = 0xE0B4BEC6, FAINT = 0x90A8B4BE, LINE = 0x40B8C8D4, EDGE = 0x5098A8B4, GOOD = 0xFF6FD08C, BAD = 0xFFE8716A, GOLD = 0xFFF0A848, DARK = 0xFF10161C;
	static final int PANEL_TOP = 0xD81A232D, PANEL_LOW = 0xE0131A22;
	static final float X1 = 42, X2 = 346, X3 = 911, TOP = 106, BOTTOM = 720, RIGHT = 1302;
	static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

	/** 이번 프레임에 그린 누를 수 있는 곳. 그림과 판정이 같은 좌표를 쓴다. */
	protected record Spot(float x, float y, float w, float h, String name, Runnable act) {
		boolean has(float px, float py) {
			return px >= x && px < x + w && py >= y && py < y + h;
		}
	}

	private final List<Spot> spots = new ArrayList<>();
	protected float mx, my;
	protected Draw d;

	protected RiftScreen(Component title) {
		super(title);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		extractBlurredBackground(g);
		new Draw(g, minecraft, true).dim(0xA80D141C);
	}

	/** 매 프레임 그리기 전에 부른다. */
	protected void begin(GuiGraphicsExtractor g) {
		d = new Draw(g, minecraft, true);
		double gs = minecraft.getWindow().getGuiScale();
		mx = d.backX(minecraft.mouseHandler.getScaledXPos(minecraft.getWindow()) * gs);
		my = d.backY(minecraft.mouseHandler.getScaledYPos(minecraft.getWindow()) * gs);
		spots.clear();
	}

	/** 머리줄. 메신저, 장비, 상점, 파티, 배달을 오갈 수 있다. */
	protected void header(String here, String note) {
		d.text("RIFT", X1, 54, 22, true, TEXT);
		float x = X1 + d.width("RIFT", 22, true) + 14;
		d.fill(x, 39, x + 1, 56, LINE);
		d.fill(X1, 70, RIGHT, 71, LINE);
		x += 15;
		for (String tab : new String[] {"메신저", "장비", "성장", "도감", "주간", "지도", "상점", "파티", "배달"}) {
			boolean on = tab.equals(here);
			float w = d.width(tab, 18, true);
			d.text(tab, x, 54, 18, true, on ? TEXT : over(x - 8, 34, w + 16, 34) ? DIM : FAINT);
			if (on) {
				d.fill(x - 2, 69, x + w + 2, 71.5F, Hud.MP);
			} else {
				spot(x - 8, 34, w + 16, 34, "tab." + tab, () -> {
					minecraft.gui.setScreen(switch (tab) {
						case "장비" -> new GearScreen();
						case "성장" -> new GrowScreen();
						case "도감" -> new CodexScreen();
						case "주간" -> new WeekScreen();
						case "지도" -> new MapScreen();
						case "상점" -> new ShopScreen();
						case "배달" -> new DeliveryScreen();
						case "파티" -> new CrewScreen(CrewScreen.Tab.TRADE);
						default -> new MessengerScreen();
					});
					Sounds.own("tick");
				});
			}
			if (tab.equals("메신저") && ClientState.mail.unread() > 0) {
				d.icon(Hud.icon("diamond"), x + w + 3, 37, 9, Hud.MP);
			}
			x += w + 26;
		}
		float w = d.right(LocalTime.now().format(CLOCK), RIGHT, 53, 14, true, TEXT);
		d.right(note, RIGHT - w - 16, 53, 14, false, DIM);
	}

	protected void frame(float x, float right, String title, String count) {
		d.panel(x, TOP, right - x, BOTTOM - TOP, 6, PANEL_TOP, PANEL_LOW, EDGE);
		d.text(title, x + 17, 137, 18, true, TEXT);
		if (count != null) {
			d.text(count, x + 27 + d.width(title, 18, true), 137, 18, false, DIM);
		}
		d.fill(x + 17, 169, right - 17, 170, LINE);
	}

	/** tone 0 보통, 1 주요(흰색), 2 위험(붉은색), 3 강화(주황). */
	protected void button(float x, float y, float w, float h, String name, String label, int tone, boolean can, Runnable act) {
		boolean hover = can && over(x, y, w, h);
		int fill = tone == 1 ? hover ? 0xFFFFFFFF : 0xFFE4E9EC : tone == 2 ? hover ? 0xD0702C30 : 0xB04A2226 : tone == 3 ? hover ? 0xD0745022 : 0xB04E3A1E : hover ? 0xD0344250 : 0xB0202A34;
		int edge = tone == 1 ? 0xFFFFFFFF : tone == 2 ? 0xC0C8544E : tone == 3 ? 0xD0D8923C : EDGE, text = tone == 1 ? DARK : tone == 2 ? 0xFFF39A92 : tone == 3 ? 0xFFF6BE6C : TEXT;
		if (!can) {
			fill = 0x80202A34;
			edge = 0x40889AA8;
			text = FAINT;
		}
		d.panel(x, y, w, h, 3, fill, fill, edge);
		d.center(label, x + w / 2, y + h / 2 + 5, tone == 0 ? 13 : 14, true, text);
		if (can) {
			spot(x, y, w, h, name, act);
		}
	}

	protected List<String> wrap(String t, float w, float size) {
		List<String> out = new ArrayList<>();
		String line = "";
		for (String word : t.split(" ")) {
			String next = line.isEmpty() ? word : line + " " + word;
			if (!line.isEmpty() && d.width(next, size, false) > w) {
				out.add(line);
				next = word;
			}
			line = next;
		}
		out.add(line);
		return out;
	}

	/** 그 사람의 얼굴. */
	protected void face(java.util.UUID id, float x, float y, float size, int color) {
		net.minecraft.client.multiplayer.PlayerInfo i = minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(id);
		d.panel(x, y, size, size, 4, 0xFF1B2731, 0xFF1B2731, 0x607890A0);
		net.minecraft.resources.Identifier skin = (i != null ? i.getSkin() : net.minecraft.client.resources.DefaultPlayerSkin.get(id)).body().texturePath();
		float in = 4, s = size - 8;
		d.part(skin, x + in, y + in, s, s, 8 / 64F, 8 / 64F, 16 / 64F, 16 / 64F);
		d.part(skin, x + in, y + in, s, s, 40 / 64F, 8 / 64F, 48 / 64F, 16 / 64F);
		if (color != 0) {
			d.fill(x + in, y + in, x + in + s, y + in + s, color);
		}
	}

	/** 판 네 귀퉁이의 꺾인 선. */
	protected void corners(float x, float y, float w, float h, float l, int c) {
		for (int i = 0; i < 4; i++) {
			float cx = i % 2 == 0 ? x : x + w, cy = i < 2 ? y : y + h, sx = i % 2 == 0 ? 0 : -l, sy = i < 2 ? 0 : -l;
			d.fill(cx + sx, cy - 0.6F, cx + sx + l, cy + 0.6F, c);
			d.fill(cx - 0.6F, cy + sy, cx + 0.6F, cy + sy + l, c);
		}
	}

	protected boolean over(float x, float y, float w, float h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	protected void spot(float x, float y, float w, float h, String name, Runnable act) {
		spots.add(new Spot(x, y, w, h, name, act));
	}

	protected Spot at(MouseButtonEvent e) {
		if (d == null) {
			return null;
		}
		double gs = Minecraft.getInstance().getWindow().getGuiScale();
		float x = d.backX(e.x() * gs), y = d.backY(e.y() * gs);
		return spots.stream().filter(s -> s.has(x, y)).findFirst().orElse(null);
	}

	/** 시험에서 단추를 찾는 데 쓴다. 창 픽셀 좌표를 돌려준다. */
	public double[] locate(String name) {
		Spot s = spots.stream().filter(o -> o.name.equals(name)).findFirst().orElse(null);
		return s == null ? null : d.onWindow(s.x + s.w / 2, s.y + s.h / 2);
	}
}
