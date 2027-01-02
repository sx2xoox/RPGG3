package kr.rift.client.hud;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import kr.rift.client.ClientState;
import kr.rift.client.fx.Sounds;
import kr.rift.net.Packets;
import kr.rift.parcel.Cargo;
import kr.rift.parcel.Delivery;
import kr.rift.parcel.Order;
import kr.rift.parcel.Route;
import kr.rift.ride.Ride;
import kr.rift.ride.Vehicle;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 배달 주문을 고르는 화면. 세워 둔 바이크가 왼쪽에 그대로 보인다. */
public final class DeliveryScreen extends RiftScreen {
	private static final float L = 912, R = 1301, CX = 928, CW = 357;
	private static final float[] CY = {184, 304, 423, 542};

	public enum Tab {
		OPEN("가능한 주문"), NOW("진행 중"), PAST("기록");

		final String ko;

		Tab(String ko) {
			this.ko = ko;
		}
	}

	/** 화면을 열었을 때의 시점. */
	public record View(Vec3 at, float yaw, float pitch) {
	}

	private Tab tab = ClientState.route.now != null ? Tab.NOW : Tab.OPEN;
	private int selected;

	public DeliveryScreen() {
		super(Component.literal("배달"));
		send(Delivery.OPEN, 0);
	}

	private static void send(int op, int n) {
		if (ClientPlayNetworking.canSend(Packets.Parcel.TYPE)) {
			ClientPlayNetworking.send(new Packets.Parcel(op, n));
		}
	}

	private static Vehicle bike() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return null;
		}
		if (mc.player.getVehicle() instanceof Vehicle v) {
			return v;
		}
		return mc.level.getEntitiesOfClass(Vehicle.class, mc.player.getBoundingBox().inflate(14), v -> v.getPassengers().isEmpty()).stream().min(java.util.Comparator.comparingDouble(v -> v.distanceToSqr(mc.player))).orElse(null);
	}

	/** 배달 화면이 비추고 있는 탈것인가. 짐칸을 미리 얹어 보인다. */
	public static boolean shows(Vehicle v) {
		return Minecraft.getInstance().gui.screen() instanceof DeliveryScreen && bike() == v;
	}

	/** 탈것의 왼쪽 앞에서 비스듬히 본다. 벽에 막히면 반대쪽, 둘 다 막히면 원래 시점. */
	public static View view(float partial) {
		Minecraft mc = Minecraft.getInstance();
		Vehicle v = mc.gui.screen() instanceof DeliveryScreen ? bike() : null;
		if (v == null) {
			return null;
		}
		float yaw = Mth.rotLerp(partial, v.yRotO, v.getYRot()) * Mth.DEG_TO_RAD, far = v.ride == Ride.BIKE ? 1 : 2;
		Vec3 f = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)), left = new Vec3(f.z, 0, -f.x), base = v.getPosition(partial).add(0, 0.85 * far, 0);
		for (int side = 1; side >= -1; side -= 2) {
			Vec3 at = base.add(left.scale(side * 2.45 * far)).add(f.scale(1.35 * far)).add(0, 0.5 * far, 0), to = base.subtract(at);
			if (mc.level.clip(new ClipContext(base, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, v)).getType() != HitResult.Type.MISS) {
				continue;
			}
			// 오른쪽 판에 가리지 않게 조금 오른쪽을 본다
			float look = (float) Math.toDegrees(Math.atan2(-to.x, to.z)) + 15;
			return new View(at, look, 5);
		}
		return null;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		// 거리와 바이크가 그대로 보인다
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s != null && e.isLeftMouse()) {
			s.act().run();
			return true;
		}
		return super.mouseClicked(e, twice);
	}

	@Override
	public void tick() {
		if (minecraft.player == null || !minecraft.player.isAlive()) {
			onClose();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		Draw all = new Draw(g, minecraft);
		all.dim(0x28101820);
		for (int i = 0; i < 12; i++) {
			d.fill(-400, i * 9, 1744, i * 9 + 9, (0xA0 - i * 0xD) << 24 | 0x0D141C);
		}
		d.text("RIFT", X1, 54, 22, true, TEXT);
		float x = X1 + d.width("RIFT", 22, true) + 14;
		d.fill(x, 39, x + 1, 56, LINE);
		d.text("배달", x + 15, 54, 18, true, TEXT);
		x = 262;
		d.fill(X1, 70, RIGHT, 71, LINE);
		for (Tab t : Tab.values()) {
			float w = d.width(t.ko, 16, true);
			d.text(t.ko, x, 53, 16, true, t == tab ? TEXT : over(x - 8, 34, w + 16, 34) ? TEXT : DIM);
			if (t == tab) {
				d.fill(x - 5, 69, x + w + 5, 71.5F, Hud.MP);
			}
			if (t == Tab.NOW && ClientState.route.now != null) {
				d.icon(Hud.icon("diamond"), x + w + 3, 37, 9, Hud.MP);
			}
			spot(x - 8, 34, w + 16, 34, "tab." + t, () -> {
				tab = t;
				Sounds.own("tick");
			});
			x += w + 30;
		}
		float w = d.right(String.format("%,d원", ClientState.purse.money), RIGHT, 53, 16, true, TEXT);
		d.right(java.time.LocalTime.now().format(CLOCK), RIGHT - w - 18, 53, 14, false, DIM);
		d.panel(L, TOP, R - L, 740 - TOP, 6, PANEL_TOP, 0xF0131A22, EDGE);
		switch (tab) {
			case OPEN -> open();
			case NOW -> now();
			case PAST -> past();
		}
		if (bike() == null && ClientState.purse.rides.contains(Ride.BIKE) && !minecraft.player.isPassenger()) {
			button(X1, 679, 150, 30, "bike", "바이크 부르기", 0, true, () -> {
				ClientPlayNetworking.send(new Packets.Call(Ride.BIKE.ordinal()));
				Sounds.own("tick");
			});
		}
	}

	private void title(String t, String sub) {
		d.text(t, CX, 136, 18, true, TEXT);
		d.text(sub, CX, 155, 12.5F, false, DIM);
		d.fill(CX, 168, CX + CW, 169, LINE);
	}

	private void open() {
		List<Order> list = ClientState.route.board;
		title("배달 주문", list.isEmpty() ? "주문을 찾고 있습니다" : "가까운 곳에서 들어온 주문 " + list.size() + "건");
		selected = Math.clamp(selected, 0, Math.max(0, list.size() - 1));
		for (int i = 0; i < Math.min(4, list.size()); i++) {
			int n = i;
			card(list.get(i), CY[i], i == selected, over(CX, CY[i], CW, 109));
			spot(CX, CY[i], CW, 109, "order." + i, () -> {
				selected = n;
				Sounds.own("tick");
			});
		}
		d.fill(CX, 664, CX + CW, 665, LINE);
		boolean busy = ClientState.route.now != null;
		wide("take", busy ? "지금 하는 배달부터 마쳐 주세요" : "주문 받기", !busy && !list.isEmpty(), () -> {
			send(Delivery.TAKE, selected);
			Sounds.own("send");
			onClose();
		});
		if (!list.isEmpty()) {
			List<Cargo.Trait> t = list.get(selected).cargo().traits;
			d.center(t.isEmpty() ? "특별히 조심할 것은 없습니다" : String.join(" · ", t.stream().map(o -> o.note).toList()), CX + CW / 2, 727, 12.5F, false, DIM);
		}
	}

	/** 시안의 청록 단추. */
	private void wide(String name, String label, boolean can, Runnable act) {
		boolean hover = can && over(CX, 679, CW, 28);
		if (can) {
			for (int i = 4; i > 0; i--) {
				d.panel(CX - i, 679 - i, CW + i * 2, 28 + i * 2, 4 + i, 0, 0, (hover ? 0x40 : 0x20) / i << 24 | 0x5FE0EE);
			}
		}
		d.panel(CX, 679, CW, 28, 4, can ? hover ? 0xFF8CF0FA : 0xFF62D8E6 : 0x80202A34, can ? hover ? 0xFF74E6F2 : 0xFF50C6D6 : 0x80202A34, can ? 0xFFA0F2FA : 0x40889AA8);
		d.center(label, CX + CW / 2, 698, 15, true, can ? DARK : FAINT);
		if (can) {
			spot(CX, 679, CW, 28, name, act);
		}
	}

	private void card(Order o, float y, boolean on, boolean hover) {
		if (on) {
			for (int i = 4; i > 0; i--) {
				d.panel(CX - i, y - i, CW + i * 2, 109 + i * 2, 6 + i, 0, 0, 0x38 / i << 24 | 0x5FE0EE);
			}
		}
		d.panel(CX, y, CW, 109, 6, on ? 0xD8204450 : 0xC0222D38, on ? 0xD8183038 : 0xC01A232C, on ? 0xFF6FE0EC : hover ? 0xA0B8C8D4 : 0x708FA2B0);
		float x = CX + 11;
		d.text(o.cargo().ko, x, y + 23, 16, true, TEXT);
		pair("경로", o.from().name() + " → " + o.to().name(), x, y + 42, TEXT);
		float w = pair("거리", String.format("%.1fkm", o.meters() / 1000F), x, y + 60, TEXT);
		d.fill(x + w + 9, y + 50, x + w + 10, y + 61, LINE);
		w += 19 + pair("시간", Alerts.clock(o.seconds() * 20), x + w + 19, y + 60, TEXT);
		d.icon(Hud.icon("timer"), x + w + 5, y + 48, 14, DIM);
		if (o.cargo().traits.isEmpty()) {
			pair("짐", "보통", x, y + 78, TEXT);
		} else {
			float at = x + d.width("짐", 13, false) + 6;
			d.text("짐", x, y + 78, 13, false, DIM);
			for (Cargo.Trait t : o.cargo().traits) {
				String s = "[" + t.ko + "]";
				d.text(s, at, y + 78, 13, true, t.color);
				at += d.width(s, 13, true) + 7;
			}
		}
		w = pair("보수", String.format("%,d원", o.won()), x, y + 97, TEXT);
		d.text("+ 파편 " + o.shards(), x + w + 7, y + 97, 13, false, DIM);
		ends(CX + CW - 96, y + 91);
	}

	private float pair(String k, String v, float x, float y, int c) {
		d.text(k, x, y, 13, false, DIM);
		float w = d.width(k, 13, false) + 6;
		d.text(v, x + w, y, 13, true, c);
		return w + d.width(v, 13, true);
	}

	/** A 에서 B 로 가는 작은 그림. */
	private void ends(float x, float y) {
		for (int i = 0; i < 2; i++) {
			float cx = x + i * 78;
			d.icon(Hud.icon("dot"), cx - 9, y - 9, 18, 0xFF5CD2E0);
			d.center(i == 0 ? "A" : "B", cx, y + 4.5F, 12, true, DARK);
		}
		d.icon(Hud.icon("dot"), x + 11.5F, y - 3.5F, 7, 0xFF5CD2E0);
		d.line(x + 16, y, x + 64, y, 1.4F, 0xC05CD2E0);
		d.line(x + 59, y - 4, x + 64, y, 1.4F, 0xC05CD2E0);
		d.line(x + 59, y + 4, x + 64, y, 1.4F, 0xC05CD2E0);
	}

	private void now() {
		Route r = ClientState.route;
		title("진행 중인 배달", r.now == null ? "받은 주문이 없습니다" : r.loaded ? "짐을 싣고 가는 중" : "짐을 받으러 가는 중");
		if (r.now == null) {
			d.center("가능한 주문에서 하나를 골라 보세요", CX + CW / 2, 420, 14, false, FAINT);
			return;
		}
		card(r.now, CY[0], true, false);
		String[] steps = {r.now.from().name() + "에서 받기", r.now.to().name() + "에 내리기"};
		for (int i = 0; i < 2; i++) {
			boolean done = i == 0 && r.loaded, here = i == (r.loaded ? 1 : 0);
			float y = 338 + i * 44;
			d.icon(Hud.icon("dot"), CX + 4, y - 11, 16, done ? GOOD : here ? Hud.MP : 0x60A8B4BE);
			if (i == 0) {
				d.fill(CX + 11.3F, y + 8, CX + 12.7F, y + 32, LINE);
			}
			d.text(steps[i], CX + 30, y + 2, 15, here, here ? TEXT : DIM);
			d.right(done ? "마침" : here ? Alerts.way(minecraft.player, Alerts.parcel()) : "", CX + CW, y + 2, 13, false, done ? GOOD : DIM);
		}
		bar(428, "남은 시간", r.left < 0 ? "늦음 " + r.late() + "초" : Alerts.clock(r.left), r.left / 20F / r.now.seconds(), r.left < 0 ? BAD : Hud.MP);
		bar(480, "짐 상태", r.cond + "%", r.cond / 100F, r.cond < 50 ? BAD : GOOD);
		d.text("지금 도착하면", CX, 548, 14, false, DIM);
		d.right(String.format("%,d원", r.now.paid(r.cond, r.late())), CX + CW, 549, 20, true, TEXT);
		float y = 584;
		for (Cargo.Trait t : r.now.cargo().traits) {
			d.text(t.ko, CX, y, 13, true, t.color);
			d.text(t.note, CX + 90, y, 13, false, DIM);
			y += 22;
		}
		d.fill(CX, 664, CX + CW, 665, LINE);
		button(CX, 679, CW, 28, "drop", "주문 포기하기", 2, true, () -> {
			send(Delivery.DROP, 0);
			tab = Tab.OPEN;
			Sounds.own("tick");
		});
	}

	private void bar(float y, String k, String v, float f, int c) {
		d.text(k, CX, y, 14, false, DIM);
		d.right(v, CX + CW, y, 15, true, c == BAD ? BAD : TEXT);
		d.fill(CX, y + 9, CX + CW, y + 13, Hud.TRACK);
		d.fill(CX, y + 9, CX + CW * Math.clamp(f, 0, 1), y + 13, c);
	}

	private void past() {
		Route r = ClientState.route;
		title("배달 기록", String.format("마친 배달 %,d건 · 번 돈 %,d원", r.done, r.earned));
		if (r.past.isEmpty()) {
			d.center("아직 기록이 없습니다", CX + CW / 2, 420, 14, false, FAINT);
		}
		SimpleDateFormat f = new SimpleDateFormat("M월 d일 HH:mm");
		for (int i = 0; i < Math.min(9, r.past.size()); i++) {
			Route.Past p = r.past.get(i);
			float y = 184 + i * 60;
			d.panel(CX, y, CW, 53, 5, 0xA0222D38, 0xA01A232C, 0x508FA2B0);
			d.text(p.order().cargo().ko, CX + 12, y + 22, 14, true, p.ok() ? TEXT : DIM);
			d.text(p.order().to().name() + " · " + f.format(new Date(p.when())), CX + 12, y + 41, 12.5F, false, DIM);
			d.right(p.ok() ? String.format("%,d원", p.won()) : "못 마침", CX + CW - 12, y + 22, 14, true, p.ok() ? GOOD : BAD);
			if (p.ok()) {
				d.right("짐 상태 " + p.cond() + "%", CX + CW - 12, y + 41, 12.5F, false, DIM);
			}
		}
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (e.key() >= '1' && e.key() <= '4' && tab == Tab.OPEN) {
			selected = e.key() - '1';
			Sounds.own("tick");
			return true;
		}
		return super.keyPressed(e);
	}
}
