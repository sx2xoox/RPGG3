package kr.rift.client.hud;

import java.util.List;
import kr.rift.client.fx.Sounds;
import kr.rift.home.Home;
import kr.rift.net.Packets;
import kr.rift.world.Flats;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** 공동 현관의 인터폰. 들어갈 수 있는 집이 한 줄씩 나온다. */
public final class DoorScreen extends RiftScreen {
	private static final float W = 430, ROW = 58;
	private static final int MOST = 6;
	private final List<Packets.Door> doors;
	private int from;

	public DoorScreen(List<Packets.Door> doors) {
		super(Component.literal("인터폰"));
		this.doors = doors;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		int n = Math.clamp(doors.size(), 1, MOST);
		float h = 84 + n * ROW, x = (1344 - W) / 2, y = (756 - h) / 2, right = x + W - 20;
		d.panel(x, y, W, h, 6, PANEL_TOP, PANEL_LOW, EDGE);
		corners(x + 6, y + 6, W - 12, h - 12, 12, 0x90B8C8D4);
		d.text("인터폰", x + 20, y + 38, 20, true, TEXT);
		d.right("들어갈 집을 고르세요", right, y + 37, 13, false, DIM);
		d.fill(x + 20, y + 54, right, y + 55, LINE);
		if (doors.isEmpty()) {
			d.center("지금 들어갈 수 있는 집이 없습니다", x + W / 2, y + 92, 14, false, DIM);
		}
		from = Math.clamp(from, 0, Math.max(0, doors.size() - MOST));
		for (int i = 0; i < Math.min(MOST, doors.size()); i++) {
			Packets.Door o = doors.get(from + i);
			float ry = y + 66 + i * ROW;
			d.panel(x + 20, ry, W - 40, ROW - 8, 4, 0x90202A34, 0x90182028, o.mine() ? Hud.MP & 0x90FFFFFF : EDGE);
			d.icon(Hud.icon("home"), x + 32, ry + 14, 22, o.mine() ? Hud.MP : DIM);
			d.text(o.mine() ? "내 집" : o.owner() + "의 집", x + 66, ry + 22, 15, true, TEXT);
			d.text(Flats.all().get(o.flat()).name(), x + 66, ry + 40, 12, false, DIM);
			button(right - 98, ry + 11, 86, 28, "enter." + o.flat(), "들어가기", o.mine() ? 1 : 0, true, () -> {
				HomeScreen.send(Home.ENTER, o.flat(), "equip");
				onClose();
			});
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s != null && e.isLeftMouse()) {
			s.act().run();
			return true;
		}
		return super.mouseClicked(e, twice);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dx, double dy) {
		from -= (int) Math.signum(dy);
		Sounds.own("tick");
		return true;
	}
}
