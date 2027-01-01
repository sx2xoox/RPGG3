package kr.rift.client.hud;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import java.util.stream.Stream;
import kr.rift.Rift;
import kr.rift.client.Keys;
import kr.rift.client.Prefs;
import kr.rift.client.fx.Sounds;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

/** 일시정지와 설정. 바꾼 값은 바로 적용되고, 화면을 나갈 때 저장된다. */
public final class PauseMenu extends RiftScreen {
	private enum Tab {
		GENERAL("설정", "gear", "자주 바꾸는 것"), KEYS("조작 키", "keys", "바꿀 키를 누른 다음 새 키를 누릅니다"), AUDIO("소리", "sound", "종류별 크기"), VIDEO("화면", "screen", "보이는 거리와 화질");

		final String ko, icon, note;

		Tab(String ko, String icon, String note) {
			this.ko = ko;
			this.icon = icon;
			this.note = note;
		}
	}

	/** 한 줄. choices 가 없으면 끌어서 맞추는 막대, 있으면 고르는 단추다. 값은 막대 0~1, 단추 0,1,2… */
	private record Row(String id, String name, String[] choices, DoubleSupplier get, DoubleConsumer set, Supplier<String> label, double reset) {
	}

	private static final float L0 = 42, L1 = 390, R0 = 416, R1 = 1302, TOP = 106, BOTTOM = 720, BAR0 = 856, BAR1 = 1196;
	private static final String[] TOGGLE = {"끄기", "켜기"};
	private Tab tab = Tab.GENERAL;
	private KeyMapping binding;
	private Row held;
	private int sure;

	/** 타이틀에서 열었으면 돌아갈 화면. 그때는 설정만 보인다. */
	private final Screen back;

	public PauseMenu() {
		this(null);
	}

	public PauseMenu(Screen back) {
		super(Component.literal(back == null ? "일시정지" : "설정"));
		this.back = back;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		if (back != null) {
			new Draw(g, minecraft).photo(Rift.id("textures/gui/view/title.png"), 1.03F, 0, 0);
		}
		super.extractBackground(g);
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(back);
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}

	@Override
	public void tick() {
		sure = Math.max(0, sure - 1);
	}

	@Override
	public void removed() {
		minecraft.options.save();
		Prefs.save();
	}

	private static Row slide(String id, String name, OptionInstance<Double> o, double reset, double shown) {
		return new Row(id, name, null, o::get, o::set, () -> shown == 10 ? String.format("%.1f", o.get() * 10) : String.valueOf(Math.round(o.get() * shown)), reset);
	}

	private static Row toggle(String id, String name, OptionInstance<Boolean> o, boolean reset) {
		return new Row(id, name, TOGGLE, () -> o.get() ? 1 : 0, v -> o.set(v > 0.5), null, reset ? 1 : 0);
	}

	private static Row range(String id, String name, OptionInstance<Integer> o, int lo, int hi, int step, int reset, java.util.function.IntFunction<String> label) {
		return new Row(id, name, null, () -> Math.clamp((o.get() - lo) / (double) (hi - lo), 0, 1), v -> {
			int to = lo + (int) Math.round(v * (hi - lo) / step) * step;
			if (to != o.get()) {
				o.set(to);
			}
		}, () -> label.apply(o.get()), (reset - lo) / (double) (hi - lo));
	}

	private static Row sound(String name, SoundSource s, double reset) {
		return slide(s.getName(), name, Minecraft.getInstance().options.getSoundSourceOptionInstance(s), reset, 100);
	}

	private List<Row> rows() {
		Options o = minecraft.options;
		Prefs p = Prefs.get();
		return switch (tab) {
			case GENERAL -> List.of(
				sound("전체 음량", SoundSource.MASTER, 1),
				slide("sensitivity", "마우스 감도", o.sensitivity(), 0.5, 10),
				new Row("hud", "HUD 진하기", null, () -> (p.hud - 0.3) / 0.7, v -> p.hud = (float) (0.3 + 0.7 * v), () -> Math.round(p.hud * 100) + "%", 1),
				range("fov", "시야각", o.fov(), 30, 110, 1, 70, v -> v + "°"),
				new Row("shake", "충격 때 화면 흔들림", null, () -> p.shake, v -> p.shake = (float) v, () -> Math.round(p.shake * 100) + "%", 1),
				toggle("bob", "걸을 때 화면 흔들림", o.bobView(), true));
			case AUDIO -> List.of(sound("전체 음량", SoundSource.MASTER, 1), sound("무기와 탈것", SoundSource.PLAYERS, 1), sound("침식체", SoundSource.HOSTILE, 1), sound("배경 음악", SoundSource.MUSIC, 1), sound("발소리와 문", SoundSource.BLOCKS, 1), sound("비와 바람", SoundSource.WEATHER, 1));
			case VIDEO -> List.of(
				new Row("preset", "그래픽", new String[] {"빠르게", "보통", "좋게"}, () -> o.graphicsPreset().get().ordinal(), v -> o.graphicsPreset().set(GraphicsPreset.values()[(int) v]), null, 1),
				range("distance", "보이는 거리", o.renderDistance(), 6, 32, 1, 12, v -> v * 16 + "m"),
				range("fps", "최대 프레임", o.framerateLimit(), 30, 260, 10, 120, v -> v >= 260 ? "제한 없음" : String.valueOf(v)),
				slide("gamma", "밝기", o.gamma(), 0.5, 100),
				toggle("vsync", "수직 동기화", o.enableVsync(), true),
				toggle("fullscreen", "전체 화면", o.fullscreen(), false));
			case KEYS -> List.of();
		};
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		if (held != null) {
			pull(mx);
		}
		float w = d.width("RIFT", 22, true);
		d.text("RIFT", X1, 54, 22, true, TEXT);
		d.fill(X1 + w + 14, 39, X1 + w + 15, 56, LINE);
		String head = getTitle().getString();
		d.text(head, X1 + w + 29, 54, 18, true, TEXT);
		d.fill(X1, 70, RIGHT, 71, LINE);
		d.fill(X1, 70, X1 + 8, 72, DIM);
		d.fill(RIGHT - 8, 70, RIGHT, 72, DIM);
		d.right(java.time.LocalTime.now().format(CLOCK), RIGHT, 53, 14, true, TEXT);
		plate(L0, L1);
		plate(R0, R1);
		d.text(head, L0 + 17, 143, 22, true, TEXT);
		d.text(back != null ? "바꾼 값은 바로 적용됩니다" : minecraft.isPaused() ? "게임이 멈춰 있습니다" : "게임은 계속 진행됩니다", L0 + 17, 167, 13, false, DIM);
		rule(L0 + 17, L1 - 17, 187);
		item(205, "play", back != null ? "타이틀로" : "계속하기", "resume", false, 0, this::onClose);
		float y = 271;
		for (Tab t : Tab.values()) {
			item(y, t.icon, t.ko, "tab." + t.name(), t == tab, 0, () -> {
				tab = t;
				binding = null;
			});
			y += 66.3F;
		}
		if (back == null) {
			item(582, "home", "시작 지점으로 가기", "home", false, 0, () -> {
				Keys.send(kr.rift.combat.Combat.HOME);
				onClose();
			});
			item(648, "exit", sure > 0 ? "한 번 더 누르면 나갑니다" : "게임 나가기", "exit", false, 2, () -> {
				if (sure == 0) {
					sure = 60;
				} else {
					minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
				}
			});
		}
		d.text(tab.ko, R0 + 18, 143, 22, true, TEXT);
		d.text(tab.note, R0 + 18, 167, 13, false, DIM);
		rule(R0 + 18, R1 - 18, 187);
		if (tab == Tab.KEYS) {
			keys();
		} else {
			y = 205;
			for (Row r : rows()) {
				row(r, y);
				y += 68;
			}
		}
		rule(R0 + 18, R1 - 18, 651);
		foot(R0 + 18, "R", "기본값으로", "reset", false, this::reset);
		foot(R0 + 18 + 158, null, "마인크래프트 설정", "vanilla", false, () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options)));
		foot(-R1 + 18, "ESC", "저장하고 돌아가기", "back", true, this::onClose);
	}

	private void plate(float x0, float x1) {
		d.panel(x0, TOP, x1 - x0, BOTTOM - TOP + 1, 7, PANEL_TOP, PANEL_LOW, 0x707890A0);
		corners(x0, TOP, x1 - x0, BOTTOM - TOP + 1, 12, 0xFF6FD3E6);
	}

	private void rule(float x0, float x1, float y) {
		d.fill(x0, y, x1, y + 1, LINE);
		d.fill(x0, y, x0 + 11, y + 1.6F, DIM);
		d.fill(x1 - 11, y, x1, y + 1.6F, DIM);
	}

	private void item(float y, String icon, String label, String name, boolean on, int tone, Runnable act) {
		float x = L0 + 17, w = L1 - L0 - 34, h = 54.5F;
		boolean hover = over(x, y, w, h);
		if (on) {
			glow(x, y, w, h);
		}
		int fill = tone == 2 ? hover ? 0xA0582830 : 0x80402028 : on ? 0xB0204552 : hover ? 0xB02C3946 : 0x901F2934;
		d.panel(x, y, w, h, 5, fill, fill, tone == 2 ? 0xA0A04850 : on ? 0xFF3FC8E0 : 0x607890A0);
		if (on) {
			d.fill(x, y + 2, x + 4.5F, y + h - 2, 0xFF4CD8F0);
		}
		int c = tone == 2 ? 0xFFEE8088 : on ? 0xFF4CD8F0 : 0xFFAAB5BE;
		d.icon(Hud.icon("menu_" + icon), x + 16, y + 15.5F, 24, c);
		d.text(label, x + 50, y + 33.5F, 18, true, TEXT);
		spot(x, y, w, h, name, () -> {
			act.run();
			Sounds.own("tick");
		});
	}

	/** 고른 것 둘레에 옅게 번지는 빛. */
	private void glow(float x, float y, float w, float h) {
		for (int i = 3; i > 0; i--) {
			d.panel(x - i * 2, y - i * 2, w + i * 4, h + i * 4, 5 + i * 2, 0, 0, (i == 3 ? 0x12 : i == 2 ? 0x20 : 0x34) << 24 | 0x3FC8E0);
		}
	}

	private void row(Row r, float y) {
		float x = R0 + 18, w = R1 - R0 - 36;
		boolean hover = over(x, y, w, 57) || held == r;
		d.panel(x, y, w, 57, 5, hover ? 0x70324252 : 0x58283442, hover ? 0x70324252 : 0x58283442, 0x507890A0);
		d.text(r.name, x + 17, y + 35, 18, true, TEXT);
		if (r.choices != null) {
			float cw = 415F / Math.max(3, r.choices.length), cx = R1 - 32 - cw * r.choices.length;
			d.panel(cx, y + 13, cw * r.choices.length, 32, 4, 0x80121A22, 0x80121A22, 0x707890A0);
			int now = (int) Math.round(r.get.getAsDouble());
			for (int i = 0; i < r.choices.length; i++) {
				float bx = cx + i * cw;
				int v = i;
				if (i == now) {
					d.panel(bx, y + 13, cw, 32, 4, 0xC0245866, 0xC0245866, 0xFF4CD8F0);
				} else if (i > 0 && i - 1 != now) {
					d.fill(bx, y + 21, bx + 1, y + 37, LINE);
				}
				d.center(r.choices[i], bx + cw / 2, y + 34, 14, i == now, i == now ? 0xFF8CE8F8 : over(bx, y + 13, cw, 32) ? TEXT : DIM);
				spot(bx, y + 13, cw, 32, r.id + "." + i, () -> {
					r.set.accept(v);
					Sounds.own("tick");
				});
			}
			return;
		}
		float at = (float) Math.clamp(r.get.getAsDouble(), 0, 1), px = BAR0 + (BAR1 - BAR0) * at;
		d.panel(BAR0 - 2, y + 24.5F, BAR1 - BAR0 + 4, 9, 4, 0xA0303C48, 0xA0303C48, 0x607890A0);
		d.panel(BAR0 - 2, y + 22.5F, px - BAR0 + 4, 13, 6, 0x303FC8E0, 0x303FC8E0, 0);
		d.panel(BAR0, y + 26, Math.max(4, px - BAR0), 6, 3, 0xFF2FB4D6, 0xFF2FB4D6, 0);
		d.panel(px - 5, y + 18, 10, 22, 3, 0xFF7FE6F8, 0xFF5CD0E8, 0);
		d.right(r.label.get(), R1 - 35, y + 35, 18, false, 0xFFC8D0D6);
		spot(BAR0 - 8, y + 10, BAR1 - BAR0 + 16, 38, r.id, () -> {
			held = r;
			pull(mx);
		});
	}

	private void pull(float x) {
		held.set.accept(Math.clamp((x - BAR0) / (BAR1 - BAR0), 0, 1));
	}

	/** 아래 단추. x 가 음수면 오른쪽 끝을 그 자리에 맞춘다. */
	private void foot(float x, String key, String label, String name, boolean main, Runnable act) {
		float kw = key == null ? 0 : d.width(key, 12, true) + 14, w = (key == null ? 24 : kw + 29) + d.width(label, 14, true);
		if (x < 0) {
			x = -x - w;
		}
		if (main) {
			glow(x, 669, w, 34);
		}
		boolean hover = over(x, 669, w, 34);
		d.panel(x, 669, w, 34, 5, main ? hover ? 0xE0307080 : 0xD0245866 : hover ? 0xB02C3946 : 0x901F2934, main ? 0xD0245866 : 0x901F2934, main ? 0xFF4CD8F0 : 0x707890A0);
		if (key != null) {
			d.panel(x + 12, 677, kw, 18, 3, main ? 0xFFBFEFF8 : 0xFF9AA6B0, main ? 0xFFBFEFF8 : 0xFF9AA6B0, 0);
			d.center(key, x + 12 + kw / 2, 690.5F, 12, true, DARK);
		}
		d.text(label, x + (key == null ? 12 : kw + 19), 691, 14, true, main ? TEXT : 0xFFC8D0D6);
		spot(x, 669, w, 34, name, () -> {
			act.run();
			Sounds.own("tick");
		});
	}

	private record Bind(String name, KeyMapping key) {
	}

	private List<Bind> binds() {
		Options o = minecraft.options;
		List<Bind> out = new ArrayList<>(List.of(new Bind("앞으로", o.keyUp), new Bind("뒤로", o.keyDown), new Bind("왼쪽으로", o.keyLeft), new Bind("오른쪽으로", o.keyRight), new Bind("점프", o.keyJump), new Bind("웅크리기 · 내리기", o.keyShift), new Bind("공격", o.keyAttack), new Bind("채팅", o.keyChat)));
		Keys.all().forEach(k -> out.add(new Bind(Component.translatable(k.getName()).getString(), k)));
		return out;
	}

	private void keys() {
		List<Bind> all = binds();
		float w = 417, h = 32;
		int rows = (all.size() + 1) / 2;
		float step = Math.min(38, 436F / rows);
		for (int i = 0; i < all.size(); i++) {
			Bind b = all.get(i);
			float x = R0 + 18 + i / rows * (w + 16), y = 204 + i % rows * step;
			boolean on = binding == b.key, twice = all.stream().anyMatch(o -> o != b && !o.key.isUnbound() && o.key.same(b.key));
			d.panel(x, y, w, h, 4, over(x, y, w, h) || on ? 0x70324252 : 0x58283442, 0x58283442, on ? 0xFF4CD8F0 : 0x407890A0);
			d.text(b.name, x + 12, y + 21, 14, true, TEXT);
			String key = on ? "새 키를 누르세요" : b.key.getTranslatedKeyMessage().getString().toUpperCase();
			float kw = Math.max(34, d.width(key, 12, true) + 16);
			d.panel(x + w - kw - 8, y + 6, kw, 20, 3, on ? 0xFF4CD8F0 : twice ? 0xFF6A2E30 : 0xFF3A4652, on ? 0xFF4CD8F0 : twice ? 0xFF6A2E30 : 0xFF3A4652, 0);
			d.center(key, x + w - 8 - kw / 2, y + 20.5F, 12, true, on ? DARK : twice ? 0xFFF8B0A8 : TEXT);
			if (twice && !on) {
				d.right("겹침", x + w - kw - 16, y + 20.5F, 12, false, BAD);
			}
			spot(x, y, w, h, "key." + b.key.getName(), () -> {
				binding = b.key;
				Sounds.own("tick");
			});
		}
	}

	private void bind(InputConstants.Key k) {
		binding.setKey(k);
		KeyMapping.resetMapping();
		binding = null;
		Sounds.own("equip");
	}

	private void reset() {
		if (tab == Tab.KEYS) {
			binds().forEach(b -> b.key.setKey(b.key.getDefaultKey()));
			KeyMapping.resetMapping();
		} else {
			rows().forEach(r -> r.set.accept(r.reset));
		}
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (binding != null) {
			if (e.isEscape()) {
				binding = null;
			} else {
				bind(InputConstants.getKey(e));
			}
			return true;
		}
		if (e.key() == InputConstants.KEY_R) {
			reset();
			Sounds.own("tick");
			return true;
		}
		return super.keyPressed(e);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		if (binding != null) {
			bind(InputConstants.Type.MOUSE.getOrCreate(e.button()));
			return true;
		}
		Spot s = at(e);
		if (s != null && e.isLeftMouse()) {
			s.act().run();
			return true;
		}
		return super.mouseClicked(e, twice);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (held != null) {
			pull(d.backX(e.x() * minecraft.getWindow().getGuiScale()));
			held = null;
			Sounds.own("tick");
			return true;
		}
		return super.mouseReleased(e);
	}
}
