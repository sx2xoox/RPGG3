package kr.rift.client.hud;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import kr.rift.Rift;
import kr.rift.client.ClientState;
import kr.rift.client.Keys;
import kr.rift.client.Prefs;
import kr.rift.client.fx.Sounds;
import kr.rift.home.Home;
import kr.rift.net.Packets;
import kr.rift.quest.Contact;
import kr.rift.quest.Contracts;
import kr.rift.quest.Goal;
import kr.rift.quest.Job;
import kr.rift.ride.Travel;
import kr.rift.world.CityPlan;
import kr.rift.world.Dock;
import kr.rift.world.Flats;
import kr.rift.world.Metro;
import kr.rift.world.Nest;
import kr.rift.world.Mall;
import kr.rift.world.Sky;
import kr.rift.world.Tunnel;
import kr.rift.world.Ruin;
import kr.rift.world.Zones;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** 전체 지도. 끌어서 옮기고 휠로 당긴다. 누른 곳의 설명이 오른쪽 아래에 나온다. */
public final class MapScreen extends RiftScreen {
	private static final float MX = 42, MY = 106, MW = 929, MH = 614, PX = 995, PR = 1302, IN = 1012, OUT = 1285;
	private static final float NEAR = 1.4F, FAR = 5.6F;
	private static final int CYAN = 0xFF5FD4EC, AMBER = 0xFFF0A03C, RED = 0xFFE5564C, CHIP = 0xD0161F27;
	/** 구운 그림 한 장이 덮는 범위의 절반. */
	private static final int HALF = 2560;
	/** 내 집 표시의 역 번호 자리. */
	private static final int HOME = -2;
	private static final String[] RISK = {"", "안전", "낮음", "보통", "높음", "매우 높음"};

	private enum Layer {
		ZONE("구역"), METRO("지하철과 유람선"), JOB("의뢰"), BOSS("보스"), GO("빠른 이동");

		final String ko;

		Layer(String ko) {
			this.ko = ko;
		}
	}

	/** 지도에 찍히는 것 하나. kind 는 켜고 끄는 묶음. */
	private record Mark(Layer kind, double x, double z, String name, Contact who, int station, int risk, String note) {
	}

	/** 구역 이름을 적을 자리. size 는 칸 수. */
	private record Label(Zones.Zone zone, double x, double z, int size) {
	}

	private static List<Label> labels;
	private static double cx, cz;
	private static float scale = 3.2F;
	private double px, pz;
	private boolean drag, moved;
	private Mark picked;
	/** 고른 땅과 그 구역의 테두리. */
	private double atX, atZ;
	private final List<int[]> rim = new ArrayList<>();
	private Zones.Zone zone;

	public MapScreen() {
		super(Component.literal("지도"));
	}

	@Override
	protected void init() {
		LocalPlayer p = minecraft.player;
		if (zone == null && p != null) {
			cx = p.getX();
			cz = p.getZ();
			pick(cx, cz);
		}
	}

	// ── 자리 계산 ─────────────────────────────────────────────

	private float sx(double x) {
		return (float) (MX + MW / 2 + (x - cx) / scale);
	}

	private float sy(double z) {
		return (float) (MY + MH / 2 + (z - cz) / scale);
	}

	private double wx(float x) {
		return cx + (x - MX - MW / 2) * scale;
	}

	private double wz(float y) {
		return cz + (y - MY - MH / 2) * scale;
	}

	private static boolean inside(float x, float y, float pad) {
		return x > MX + pad && x < MX + MW - pad && y > MY + pad && y < MY + MH - pad;
	}

	private void hold() {
		// 지도 밖의 빈 곳이 보이지 않게 가장자리에서 멈춘다
		double ex = Math.max(0, HALF - MW / 2 * scale), ez = Math.max(0, HALF - MH / 2 * scale);
		cx = Math.clamp(cx, -ex, ex);
		cz = Math.clamp(cz, -ez, ez);
	}

	// ── 무엇이 어디에 ─────────────────────────────────────────

	private static List<Label> labels() {
		if (labels != null) {
			return labels;
		}
		List<Label> out = new ArrayList<>();
		int i0 = -35, i1 = 35, j0 = -39, j1 = 39, w = i1 - i0 + 1, h = j1 - j0 + 1;
		boolean[][] seen = new boolean[w][h];
		for (int i = 0; i < w; i++) {
			for (int j = 0; j < h; j++) {
				if (seen[i][j]) {
					continue;
				}
				Zones.Zone z = Zones.cell(i + i0, j + j0);
				List<int[]> all = new ArrayList<>();
				ArrayDeque<int[]> open = new ArrayDeque<>(List.of(new int[] {i, j}));
				seen[i][j] = true;
				while (!open.isEmpty()) {
					int[] n = open.poll();
					all.add(n);
					for (int[] s : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
						int a = n[0] + s[0], b = n[1] + s[1];
						if (a >= 0 && b >= 0 && a < w && b < h && !seen[a][b] && Zones.cell(a + i0, b + j0) == z) {
							seen[a][b] = true;
							open.add(new int[] {a, b});
						}
					}
				}
				if (all.size() < 14) {
					continue;
				}
				// 가장자리에서 가장 먼 칸에 적는다
				int[] best = all.getFirst();
				double far = -1;
				for (int[] n : all) {
					double d = 99;
					for (int a = -9; a <= 9; a++) {
						for (int b = -9; b <= 9; b++) {
							if (Zones.cell(n[0] + i0 + a, n[1] + j0 + b) != z) {
								d = Math.min(d, Math.max(Math.abs(a), Math.abs(b) * 1.6));
							}
						}
					}
					d -= Math.hypot(n[0] + i0, n[1] + j0) * 0.01;
					if (d > far) {
						far = d;
						best = n;
					}
				}
				out.add(new Label(z, (best[0] + i0 + 0.5) * CityPlan.PX, (best[1] + j0 + 0.5) * CityPlan.PZ, all.size()));
			}
		}
		out.sort((a, b) -> b.size - a.size);
		return labels = List.copyOf(out);
	}

	private List<Mark> marks() {
		List<Mark> out = new ArrayList<>();
		for (int id : Travel.all()) {
			out.add(new Mark(ClientState.stations.contains(id) ? Layer.GO : Layer.METRO, Travel.x(id), Travel.z(id), Travel.name(id), null, id, 0, ""));
		}
		out.add(new Mark(Layer.BOSS, Nest.CENTER.x, Nest.CENTER.z, "침식 거리", null, -1, 3, "균열에서 침식체가 네 차례 몰려나옵니다. 마지막에 교차로의 거인이 일어섭니다. 쓰러뜨리면 침식 단계가 오릅니다."));
		out.add(new Mark(Layer.BOSS, Ruin.MOUTH.x, Ruin.MOUTH.z, "폐역", null, -1, 4, "12분 안에 챙길 것을 챙겨 나와야 합니다. 쓰러지면 가방의 대부분을 두고 나옵니다. 깊은 곳에서 막차가 달립니다."));
		out.add(new Mark(Layer.BOSS, Mall.MOUTH.x, Mall.MOUTH.z, "백화점", null, -1, 4, "문 닫은 새마루백화점입니다. 12분 안에 나와야 합니다. 비상 배전반 세 개를 올리면 4층 행사장에서 지배인이 깨어납니다."));
		out.add(new Mark(Layer.BOSS, Tunnel.MOUTH.x, Tunnel.MOUTH.z, "갈마재터널", null, -1, 4, "동쪽 산지의 막힌 고속도로 터널입니다. 12분 안에 나와야 합니다. 비상 배전반 세 개를 올리면 환기탑 승강기가 움직입니다."));
		out.add(new Mark(Layer.BOSS, kr.rift.world.Park.MOUTH.x, kr.rift.world.Park.MOUTH.z, "무지개동산", null, -1, 4, "문 닫은 놀이공원입니다. 12분 안에 나와야 합니다. 비상 배전반 세 개를 올리면 관람차 앞 광장에서 매표원이 일어섭니다."));
		out.add(new Mark(Layer.BOSS, Sky.MOUTH.x, Sky.MOUTH.z, "하늘 교차로", null, -1, 5, "북서쪽 산지 위로 네거리가 통째로 떠올라 있습니다. 침식 " + Sky.STAGE + "단계부터 길모퉁이의 석판을 타고 올라갑니다. 그 위에 군주가 있습니다."));
		out.add(new Mark(Layer.BOSS, Dock.CENTER.x, Dock.CENTER.z, "좌초선", null, -1, 5, "항만 부두에 얹힌 화물선입니다. 경적을 울리면 깨어납니다. 여럿이 가는 것이 좋습니다."));
		for (kr.rift.world.Ferry.Pier p : kr.rift.world.Ferry.PIERS) {
			out.add(new Mark(Layer.METRO, p.x(), p.edge() - 6, p.name(), null, -1, 0, "한강 유람선이 섭니다. 배다리 앞에 서 있으면 탑니다. 뱃삯은 " + String.format("%,d", kr.rift.world.Ferry.FARE) + "원입니다."));
		}
		if (Siege.on()) {
			out.add(new Mark(Layer.BOSS, Siege.site().x, Siege.site().z, "도시 침식 경보", null, -1, 2, Siege.name() + "에서 균열이 열렸습니다. 침식체가 세 차례 나오고, 마지막에 바위거인이 길 끝에 섭니다."));
		}
		if (Prey.on()) {
			out.add(new Mark(Layer.BOSS, Prey.site().x, Prey.site().z, Prey.name(), null, -1, 2, Prey.place() + "에 자리를 잡았습니다. " + kr.rift.run.Raid.clock(ClientState.hunt.left() * 20) + " 뒤에 사라집니다. 좋은 등급의 장비를 반드시 떨어뜨립니다."));
		}
		if (ClientState.den.flat >= 0) {
			Flats.Flat f = Flats.all().get(ClientState.den.flat);
			out.add(new Mark(Layer.GO, f.doorX(), f.doorZ(), "내 집", null, HOME, 1, f.name() + "입니다. " + (ClientState.den.seen ? "지도에서 바로 갈 수 있습니다. 요금은 없습니다." : "공동 현관의 인터폰을 누르고 들어갑니다. 한 번 들어가 보면 지도에서 바로 갈 수 있습니다.")));
		}
		for (Map.Entry<Contact, Job> e : ClientState.mail.jobs.entrySet()) {
			Goal g = e.getValue().goal();
			if (g != null && g.at() != null) {
				out.add(new Mark(Layer.JOB, g.at().x(), g.at().z(), e.getValue().mission().title(), e.getKey(), -1, 0, g.text()));
			}
		}
		return out;
	}

	private static boolean shown(Layer l) {
		return (Prefs.get().map & 1 << l.ordinal()) == 0;
	}

	private static boolean named(Layer l) {
		return (Prefs.get().map & 1 << l.ordinal() + 8) == 0;
	}

	private static void flip(int bit) {
		Prefs.get().map ^= 1 << bit;
		Prefs.save();
		Sounds.own("tick");
	}

	private static boolean visible(Mark m) {
		return m.station >= 0 ? shown(Layer.METRO) || m.kind == Layer.GO && shown(Layer.GO) : shown(m.kind);
	}

	private void pick(double x, double z) {
		picked = null;
		atX = Math.clamp(x, -Zones.LIMIT, Zones.LIMIT);
		atZ = Math.clamp(z, -Zones.LIMIT, Zones.LIMIT);
		int i = Math.floorDiv((int) Math.floor(atX), CityPlan.PX), j = Math.floorDiv((int) Math.floor(atZ), CityPlan.PZ);
		zone = Zones.cell(i, j);
		rim.clear();
		ArrayDeque<Long> open = new ArrayDeque<>();
		java.util.Set<Long> seen = new java.util.HashSet<>();
		open.add(BlockKey.of(i, j));
		seen.add(BlockKey.of(i, j));
		int lim = 42;
		while (!open.isEmpty()) {
			long k = open.poll();
			int a = BlockKey.i(k), b = BlockKey.j(k);
			for (int s = 0; s < 4; s++) {
				int na = a + (s == 0 ? 1 : s == 1 ? -1 : 0), nb = b + (s == 2 ? 1 : s == 3 ? -1 : 0);
				if (Math.abs(na) > lim || Math.abs(nb) > lim) {
					continue;
				}
				if (Zones.cell(na, nb) != zone) {
					int x0 = s == 0 ? a + 1 : a, z0 = s == 2 ? b + 1 : b;
					rim.add(s < 2 ? new int[] {x0, b, x0, b + 1} : new int[] {a, z0, a + 1, z0});
				} else if (seen.add(BlockKey.of(na, nb))) {
					open.add(BlockKey.of(na, nb));
				}
			}
		}
	}

	private static final class BlockKey {
		static long of(int i, int j) {
			return (long) i << 32 | j & 0xffffffffL;
		}

		static int i(long k) {
			return (int) (k >> 32);
		}

		static int j(long k) {
			return (int) k;
		}
	}

	// ── 그리기 ────────────────────────────────────────────────

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		begin(g);
		header("지도", String.format("%,d원", ClientState.purse.money));
		List<Mark> marks = marks();
		if (picked != null) {
			// 그새 끝난 의뢰면 고른 것을 놓는다
			Mark was = picked;
			picked = marks.stream().filter(m -> m.station == was.station && m.who == was.who && m.name.equals(was.name)).findFirst().orElse(null);
		}
		map(marks);
		legend();
		info(marks);
	}

	private void map(List<Mark> marks) {
		d.fill(MX, MY, MX + MW, MY + MH, 0xFF1B252C);
		d.clip(MX, MY, MX + MW, MY + MH);
		base();
		if (shown(Layer.ZONE)) {
			for (int[] r : rim) {
				float x0 = sx(r[0] * CityPlan.PX), y0 = sy(r[1] * CityPlan.PZ), x1 = sx(r[2] * CityPlan.PX), y1 = sy(r[3] * CityPlan.PZ);
				if (x1 >= MX && x0 <= MX + MW && y1 >= MY && y0 <= MY + MH) {
					d.fill(x0 - 0.7F, y0 - 0.7F, x1 + 0.7F, y1 + 0.7F, 0x905FD4EC);
				}
			}
		}
		if (shown(Layer.METRO)) {
			lines();
		}
		for (Mark m : marks) {
			if (m.station >= 0 && visible(m)) {
				station(m);
			}
		}
		if (shown(Layer.ZONE) && named(Layer.ZONE)) {
			names();
		}
		for (Mark m : marks) {
			if (m.station < 0 && visible(m)) {
				mark(m);
			}
		}
		people();
		if (picked == null) {
			float x = sx(atX), y = sy(atZ);
			corners(x - 8, y - 8, 16, 16, 5, TEXT);
		}
		compass(MX + MW - 42, MY + MH - 40);
		ruler(MX + MW - 190, MY + MH - 24);
		d.unclip();
		corner();
	}

	/** 바탕 그림. 작게 볼수록 길을 굵게 추린 그림을 쓴다. */
	private void base() {
		double gs = d.onWindow(1, 0)[0] - d.onWindow(0, 0)[0], per = scale / gs;      // 화면 한 점이 몇 블록인가
		int lod = per > 5.5 ? 2 : per > 2.7 ? 1 : 0;
		sheet(Rift.id("textures/gui/map/city_" + lod + ".png"), -HALF, -HALF, HALF * 2);
	}

	/** 월드 (x, z) 에서 한 변이 size 인 그림을 지도 안에 들어오는 만큼만 그린다. */
	private void sheet(Identifier tex, double x, double z, double size) {
		double x0 = Math.max(x, wx(MX)), z0 = Math.max(z, wz(MY)), x1 = Math.min(x + size, wx(MX + MW)), z1 = Math.min(z + size, wz(MY + MH));
		if (x1 > x0 && z1 > z0) {
			d.part(tex, sx(x0), sy(z0), (float) (x1 - x0) / scale, (float) (z1 - z0) / scale, (float) ((x0 - x) / size), (float) ((z0 - z) / size), (float) ((x1 - x) / size), (float) ((z1 - z) / size));
		}
	}

	private void lines() {
		for (Metro.Line l : Metro.LINES) {
			double a = l.stops.getFirst().at(), b = l.stops.getLast().at();
			float x0 = sx(l.x(a, 0)), y0 = sy(l.z(a, 0)), x1 = sx(l.x(b, 0)), y1 = sy(l.z(b, 0));
			int c = tone(l);
			d.line(x0, y0, x1, y1, 5.5F, 0x90101820);
			d.line(x0, y0, x1, y1, 3.2F, c);
			// 역과 역 사이에 노선 번호를 적어 둔다
			for (int k = 1; k < l.stops.size(); k += 3) {
				double m = (l.stops.get(k).at() + l.stops.get(k - 1).at()) / 2;
				float x = sx(l.x(m, 0)), y = sy(l.z(m, 0));
				if (inside(x, y, -10)) {
					d.panel(x - 7.5F, y - 7.5F, 15, 15, 7.5F, c, c, 0);
					d.center(String.valueOf(l.index + 1), x, y + 4, 11, true, 0xFFFFFFFF);
				}
			}
		}
	}

	/** 어두운 바탕에서 읽히게 노선 색을 조금 밝힌다. */
	private static int tone(Metro.Line l) {
		int c = 0;
		for (int s = 16; s >= 0; s -= 8) {
			c |= Math.min(255, Math.round((l.color >> s & 255) * 1.12F + 24)) << s;
		}
		return 0xFF000000 | c;
	}

	private void station(Mark m) {
		float x = sx(m.x), y = sy(m.z);
		if (!inside(x, y, -20)) {
			return;
		}
		boolean known = m.kind == Layer.GO, on = m.equals(picked), cross = Travel.all().stream().filter(o -> Travel.name(o).equals(m.name)).count() > 1;
		// 갈아타는 역은 두 노선이 한 점에 겹친다. 이름은 한 번만 적는다
		boolean first = Travel.all().stream().filter(o -> Travel.name(o).equals(m.name)).findFirst().orElse(-1) == m.station;
		int c = tone(Metro.LINES.get(m.station / 100));
		if (on) {
			d.icon(Hud.icon("dot"), x - 20, y - 20, 40, 0x605FD4EC);
		}
		d.panel(x - 6.5F, y - 6.5F, 13, 13, 6.5F, cross ? TEXT : c, cross ? TEXT : c, 0xFF10181F);
		d.panel(x - 3.8F, y - 3.8F, 7.6F, 7.6F, 3.8F, known ? 0xFFF2F6F8 : 0xFF2A343B, known ? 0xFFF2F6F8 : 0xFF2A343B, 0);
		if (known && shown(Layer.GO)) {
			d.icon(Hud.icon("pin"), x - 9, y - 26, 18, over(x - 9, y - 26, 18, 34) ? 0xFFFFFFFF : 0xFFC9D3D9);
		}
		if (first && (on || named(Layer.METRO) && scale < 5.2F)) {
			chip(m.name, x, y + 20, 12, known ? TEXT : DIM, false);
		}
	}

	/** 가운데를 맞춘 이름표. 오른쪽 끝을 돌려준다. */
	private float chip(String t, float x, float y, float size, int color, boolean bold) {
		float w = d.width(t, size, bold);
		d.panel(x - w / 2 - 6, y - size * 0.95F, w + 12, size * 1.45F, 2, CHIP, CHIP, 0);
		d.center(t, x, y + size * 0.16F, size, bold, color);
		return x + w / 2 + 6;
	}

	private void names() {
		for (Label l : labels()) {
			float x = sx(l.x), y = sy(l.z);
			if (!inside(x, y, 30) || l.size < (scale > 5 ? 90 : scale > 3 ? 36 : 14)) {
				continue;
			}
			if (l.zone == Zones.Zone.RIVER || l.zone == Zones.Zone.SEA || l.zone == Zones.Zone.HILL) {
				d.center(l.zone.label, x, y + 5, 15, false, l.zone == Zones.Zone.HILL ? 0xB08FA79A : 0xC07FA3BC);
			} else {
				chip(l.zone.label, x, y - 30, l.size > 60 ? 17 : 15, TEXT, true);
			}
		}
	}

	private void mark(Mark m) {
		float x = sx(m.x), y = sy(m.z);
		if (!inside(x, y, -16)) {
			return;
		}
		boolean on = m.equals(picked), hot = on || over(x - 12, y - 12, 24, 24);
		if (on) {
			d.icon(Hud.icon("dot"), x - 24, y - 24, 48, m.kind == Layer.JOB ? 0x705FD4EC : 0x70F0A03C);
		}
		if (m.station == HOME) {
			d.icon(Hud.icon("dot"), x - 15, y - 15, 30, 0xC010181F);
			d.icon(Hud.icon("home"), x - 10, y - 10, 20, hot ? 0xFFFFFFFF : 0xFFE4E9EC);
		} else if (m.kind == Layer.METRO) {
			d.icon(Hud.icon("dot"), x - 12, y - 12, 24, 0xFF10181F);
			d.icon(Hud.icon("dot"), x - 10.5F, y - 10.5F, 21, 0xFF3F9FAE);
			d.icon(Hud.icon("ferry"), x - 7, y - 7, 14, 0xFFFFFFFF);
		} else if (m.kind == Layer.JOB) {
			boolean tracked = ClientState.mail.tracked == m.who;
			d.icon(Hud.icon("diamond"), x - 12, y - 12, 24, 0xFF10181F);
			d.icon(Hud.icon("diamond"), x - 10, y - 10, 20, tracked ? AMBER : CYAN);
			d.icon(Hud.icon("diamond"), x - 6, y - 6, 12, 0xFF16242C);
			d.icon(Hud.icon("diamond"), x - 3.5F, y - 3.5F, 7, tracked ? AMBER : CYAN);
		} else {
			int c = m.risk > 3 ? RED : AMBER;
			d.icon(Hud.icon("dot"), x - 17, y - 17, 34, c & 0x50FFFFFF);
			d.icon(Hud.icon("skull"), x - 11, y - 11, 22, c);
		}
		if (hot || m.station == HOME || named(m.kind) && scale < 5.2F) {
			float w = d.width(m.name, 12, false), lx = x + 16;
			d.panel(lx, y - 9, w + 12, 18, 2, CHIP, CHIP, 0);
			d.text(m.name, lx + 6, y + 4.5F, 12, false, m.kind == Layer.JOB || m.kind == Layer.METRO || m.station == HOME ? TEXT : m.risk > 3 ? 0xFFF3978E : 0xFFF6C07A);
		}
	}

	private void people() {
		LocalPlayer p = minecraft.player;
		if (p == null) {
			return;
		}
		if (ClientState.pin != null) {
			float x = sx(ClientState.pin.x()), y = sy(ClientState.pin.z());
			d.line(sx(p.getX()), sy(p.getZ()), x, y, 1.2F, 0x80F0A03C);
			d.icon(Hud.icon("objective"), x - 9, y - 17, 18, AMBER);
		}
		for (Packets.Mate m : ClientState.crew) {
			if (m.online() && !m.id().equals(p.getUUID())) {
				float x = sx(m.x()), y = sy(m.z());
				d.icon(Hud.icon("dot"), x - 8, y - 8, 16, GOOD);
				chip(m.name(), x, y + 20, 12, TEXT, false);
			}
		}
		// 화살표는 위(북쪽)를 보고 있다. 몸이 보는 쪽으로 돌려 삼각형을 직접 그린다
		float x = sx(p.getX()), y = sy(p.getZ()), a = p.getYRot() * Mth.DEG_TO_RAD, fx = -Mth.sin(a), fy = Mth.cos(a);
		d.icon(Hud.icon("dot"), x - 20, y - 20, 40, 0x50FFFFFF);
		for (float t = 0; t <= 1; t += 0.05F) {
			float half = 7 * t, bx = x + fx * (10 - 18 * t), by = y + fy * (10 - 18 * t);
			d.line(bx - fy * half, by + fx * half, bx + fy * half, by - fx * half, 1.6F, 0xFFFFFFFF);
		}
	}

	private void compass(float x, float y) {
		for (int i = 0; i < 4; i++) {
			float dx = i == 1 ? 1 : i == 3 ? -1 : 0, dy = i == 0 ? -1 : i == 2 ? 1 : 0;
			for (float t = 0; t <= 1; t += 0.08F) {
				float h = 3.6F * (1 - t), bx = x + dx * (3 + 13 * t), by = y + dy * (3 + 13 * t);
				d.line(bx - dy * h, by + dx * h, bx + dy * h, by - dx * h, 1.2F, i == 0 ? 0xFFE6ECEF : 0xA098A8B2);
			}
			d.center(new String[] {"북", "동", "남", "서"}[i], x + dx * 25, y + dy * 24 + 4, 11, i == 0, i == 0 ? TEXT : DIM);
		}
	}

	private void ruler(float right, float y) {
		int step = 50;
		for (int s : new int[] {100, 200, 250, 500, 1000}) {
			if (s / scale <= 90) {
				step = s;
			}
		}
		float u = step / scale, x = right + 100 - u * 2;
		d.fill(x, y - 0.7F, x + u * 2, y + 0.7F, TEXT);
		for (int i = 0; i <= 2; i++) {
			d.fill(x + u * i - 0.6F, y - 5, x + u * i + 0.6F, y + 0.7F, TEXT);
			int m = step * i;
			d.center(m == 0 ? "0" : m % 1000 == 0 ? m / 1000 + "km" : m + "m", x + u * i, y - 9, 11, false, TEXT);
		}
	}

	/** 지도 판의 테두리. 네모난 그림 위에 얹는다. */
	private void corner() {
		int e = 0x80708898;
		d.fill(MX, MY, MX + MW, MY + 0.8F, e);
		d.fill(MX, MY + MH - 0.8F, MX + MW, MY + MH, e);
		d.fill(MX, MY, MX + 0.8F, MY + MH, e);
		d.fill(MX + MW - 0.8F, MY, MX + MW, MY + MH, e);
		button(MX + 12, MY + 12, 30, 30, "near", "+", 0, scale > NEAR, () -> zoom(0.7F, MX + MW / 2, MY + MH / 2));
		button(MX + 12, MY + 46, 30, 30, "far", "−", 0, scale < FAR, () -> zoom(1 / 0.7F, MX + MW / 2, MY + MH / 2));
		button(MX + 12, MY + 84, 72, 30, "me", "내 위치", 0, true, () -> {
			cx = minecraft.player.getX();
			cz = minecraft.player.getZ();
		});
	}

	private void legend() {
		d.panel(PX, 106, PR - PX, 330, 6, PANEL_TOP, PANEL_LOW, EDGE);
		d.text("표시", IN, 137, 18, true, TEXT);
		d.right("이름", OUT - 60, 136, 12, false, DIM);
		d.right("보기", OUT - 5, 136, 12, false, DIM);
		float y = 168;
		for (Layer l : Layer.values()) {
			d.fill(IN, y - 15, OUT, y - 14, LINE);
			float m = y + 13;
			boolean on = shown(l), name = named(l);
			switch (l) {
				case ZONE -> d.panel(IN, m - 9, 18, 18, 2, 0x50A8B8C4, 0x50A8B8C4, 0xFFC2CED6);
				case METRO -> {
					for (int i = 0; i < Metro.LINES.size(); i++) {
						d.fill(IN, m - 5 + i * 8, IN + 19, m - 2 + i * 8, tone(Metro.LINES.get(i)));
					}
				}
				case JOB -> {
					d.icon(Hud.icon("diamond"), IN - 1, m - 11, 22, CYAN);
					d.icon(Hud.icon("diamond"), IN + 4, m - 6, 12, 0xFF16242C);
				}
				case BOSS -> d.icon(Hud.icon("skull"), IN - 1, m - 11, 22, AMBER);
				case GO -> d.icon(Hud.icon("pin"), IN - 1, m - 11, 22, 0xFFC9D3D9);
			}
			d.text(l.ko, IN + 32, m + 5.5F, 16, false, on ? TEXT : FAINT);
			if (l != Layer.GO) {
				float bx = OUT - 79, by = m - 8.5F;
				d.panel(bx, by, 17, 17, 2, 0x80202A34, 0x80202A34, name && on ? 0xFF8FDCEB : 0x80889AA8);
				if (name) {
					d.line(bx + 4, by + 9, bx + 7.5F, by + 12.5F, 1.8F, on ? CYAN : FAINT);
					d.line(bx + 7.5F, by + 12.5F, bx + 13.5F, by + 5, 1.8F, on ? CYAN : FAINT);
				}
				spot(bx - 6, by - 6, 29, 29, "name." + l.name(), () -> flip(l.ordinal() + 8));
			}
			d.panel(OUT - 34, m - 9, 34, 18, 9, on ? 0xFF3A9DB6 : 0xFF2A353F, on ? 0xFF3A9DB6 : 0xFF2A353F, on ? 0 : 0x80889AA8);
			d.panel(on ? OUT - 17 : OUT - 32, m - 7, 14, 14, 7, 0xFFF0F4F6, 0xFFF0F4F6, 0);
			spot(OUT - 38, m - 14, 42, 28, "show." + l.name(), () -> flip(l.ordinal()));
			y += 53;
		}
	}

	private static int risk(Zones.Zone z) {
		return switch (z) {
			case RIVER, SEA -> 1;
			case APT, HILL -> 2;
			case DOWNTOWN, OLDTOWN -> 3;
			case INDUSTRY, PARK -> 4;
			case PORT -> 5;
		};
	}

	private static String about(Zones.Zone z) {
		return switch (z) {
			case DOWNTOWN -> "상가와 사무실이 모인 시내입니다. 편의점과 버스 정류장, 지하철역이 가깝고 침식 거리도 여기 있습니다.";
			case OLDTOWN -> "시장과 낮은 주택이 이어진 오래된 동네입니다. 골목마다 공방이 있어 장비를 손보기 좋습니다.";
			case APT -> "아파트 단지가 모인 주거지입니다. 길이 넓고 조용해서 배달과 부탁이 많습니다.";
			case INDUSTRY -> "공장과 창고가 늘어선 공단입니다. 방벽 거인이 자주 나타납니다.";
			case PORT -> "크레인과 컨테이너가 늘어선 부두입니다. 좌초선이 얹혀 있어 혼자서는 위험합니다.";
			case RIVER -> "둔치에 낚시 자리가 있습니다. 다리는 모두 다섯 개입니다.";
			case HILL -> "도시를 둘러싼 산입니다. 산책길을 따라 걸을 수 있습니다.";
			case SEA -> "부두 바깥의 바다입니다.";
			case PARK -> "재작년 여름에 문을 닫은 놀이공원입니다. 정문 개찰구로 들어갑니다.";
		};
	}

	private void info(List<Mark> marks) {
		float top = 458;
		d.panel(PX, top, PR - PX, BOTTOM - top, 6, PANEL_TOP, PANEL_LOW, EDGE);
		LocalPlayer p = minecraft.player;
		Mark m = picked;
		double x = m == null ? atX : m.x, z = m == null ? atZ : m.z;
		String title = m == null ? zone.label : m.name, side = m != null && m.station >= 0 ? Metro.LINES.get(m.station / 100).name : m != null && m.who != null ? m.who.ko : "";
		float w = d.width(title, 20, true);
		d.text(title, IN, 489, 20, true, TEXT);
		if (!side.isEmpty() && w + d.width(side, 14, false) + 10 < OUT - IN) {
			d.text(side, IN + w + 9, 488, 14, false, DIM);
		}
		double far = Math.hypot(x - p.getX(), z - p.getZ());
		d.text((m == null ? "" : Zones.at(x, z).label + " · ") + "여기서 " + (far < 1000 ? Math.round(far) + "m" : String.format("%.1fkm", far / 1000)), IN, 510, 13, false, DIM);
		d.fill(IN, 522, OUT, 523, LINE);
		int r = m != null && m.risk > 0 ? m.risk : risk(m == null ? zone : Zones.at(x, z));
		int c = r > 3 ? RED : r == 3 ? AMBER : GOOD;
		d.text("위험도", IN, 545, 14, false, TEXT);
		d.right(RISK[r], OUT, 545, 14, true, c);
		float seg = (OUT - IN - 12) / 5;
		for (int i = 0; i < 5; i++) {
			d.fill(IN + i * (seg + 3), 553, IN + i * (seg + 3) + seg, 557, i < r ? c : 0x50889AA8);
		}
		Mark stop = nearest(marks, x, z);
		Mark job = m != null && m.who != null ? m : m != null ? null : marks.stream().filter(o -> o.who != null && Zones.at(o.x, o.z) == zone).min(java.util.Comparator.comparingDouble(o -> Math.hypot(o.x - x, o.z - z))).orElse(null);
		long jobs = marks.stream().filter(o -> o.who != null && Zones.at(o.x, o.z) == (m == null ? zone : Zones.at(x, z))).count();
		long stops = marks.stream().filter(o -> o.station >= 0 && Zones.at(o.x, o.z) == (m == null ? zone : Zones.at(x, z))).count();
		float a = d.width("맡은 의뢰 ", 13, false);
		d.text("맡은 의뢰", IN, 578, 13, false, DIM);
		d.text(String.valueOf(jobs), IN + a + 2, 578, 13, true, TEXT);
		d.text("지하철역", IN + 104, 578, 13, false, DIM);
		d.text(String.valueOf(stops), IN + 104 + d.width("지하철역 ", 13, false) + 2, 578, 13, true, TEXT);
		d.fill(IN, 590, OUT, 591, LINE);
		String note = m == null ? about(zone) : m.station >= 0 ? m.kind == Layer.GO ? "가 본 역입니다. 요금 " + String.format("%,d", Travel.FARE) + "원으로 바로 갈 수 있습니다." : "아직 가 보지 않은 역입니다. 한 번 찾아가면 지도에서 바로 갈 수 있습니다." : m.note;
		float y = 612;
		for (String line : wrap(note, OUT - IN, 13)) {
			if (y < 672) {
				d.text(line, IN, y, 13, false, DIM);
			}
			y += 18;
		}
		boolean house = m != null && m.station == HOME;
		boolean can = house ? ClientState.den.seen && Flats.at(p.position()) != ClientState.den.flat : stop != null && Math.hypot(stop.x - p.getX(), stop.z - p.getZ()) > 60 && ClientState.purse.money >= Travel.FARE;
		String go = house ? "집으로 가기" : stop == null ? "빠른 이동" : m != null && m.station >= 0 ? "빠른 이동" : stop.name + " 가기";
		button(IN, 680, 108, 29, "go", go, can ? 1 : 0, can, () -> {
			ClientPlayNetworking.send(house ? new Packets.HomeAct(Home.GO, 0) : new Packets.Go(stop.station));
			onClose();
		});
		boolean here = ClientState.pin != null && ClientState.pin.far(x, z) < 1;
		button(IN + 115, 680, 76, 29, "pin", here ? "지우기" : "목적지", 0, true, () -> {
			ClientState.pin = here ? null : new Goal.Spot(x, CityPlan.GROUND + 1, z);
			Sounds.own("tick");
		});
		boolean on = job != null && ClientState.mail.tracked == job.who;
		button(IN + 198, 680, 75, 29, "track", on ? "그만 보기" : "추적", 0, job != null, () -> {
			ClientPlayNetworking.send(new Packets.Note(Contracts.TRACK, job.who.ordinal(), 0));
			Sounds.own("tick");
		});
	}

	/** 여기서 가장 가까운, 가 본 역. 역을 골랐으면 그 역만. */
	private Mark nearest(List<Mark> marks, double x, double z) {
		if (picked != null && picked.station >= 0) {
			return picked.kind == Layer.GO ? picked : null;
		}
		return marks.stream().filter(o -> o.kind == Layer.GO && o.station >= 0).min(java.util.Comparator.comparingDouble(o -> Math.hypot(o.x - x, o.z - z))).orElse(null);
	}

	// ── 다루기 ────────────────────────────────────────────────

	/** (x, y) 아래의 땅이 그대로 있게 당기거나 민다. */
	private void zoom(float by, float x, float y) {
		double ax = wx(x), az = wz(y);
		scale = Math.clamp(scale * by, NEAR, FAR);
		cx = ax - (x - MX - MW / 2) * scale;
		cz = az - (y - MY - MH / 2) * scale;
		hold();
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dx, double dy) {
		if (d != null && inside(mx, my, 0)) {
			zoom(dy > 0 ? 0.84F : 1 / 0.84F, mx, my);
		}
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		Spot s = at(e);
		if (s != null && e.isLeftMouse()) {
			s.act().run();
			return true;
		}
		double gs = minecraft.getWindow().getGuiScale();
		float x = d == null ? 0 : d.backX(e.x() * gs), y = d == null ? 0 : d.backY(e.y() * gs);
		if (d != null && inside(x, y, 0)) {
			if (e.isLeftMouse()) {
				drag = true;
				moved = false;
				px = x;
				pz = y;
			} else {
				ClientState.pin = ClientState.pin != null && ClientState.pin.far(wx(x), wz(y)) < 14 * scale ? null : new Goal.Spot(wx(x), CityPlan.GROUND + 1, wz(y));
				Sounds.own("tick");
			}
			return true;
		}
		return super.mouseClicked(e, twice);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (!drag) {
			return super.mouseDragged(e, dx, dy);
		}
		double gs = minecraft.getWindow().getGuiScale();
		float x = d.backX(e.x() * gs), y = d.backY(e.y() * gs);
		if (moved || Math.hypot(x - px, y - pz) > 4) {
			moved = true;
			cx -= (x - px) * scale;
			cz -= (y - pz) * scale;
			px = x;
			pz = y;
			hold();
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (drag && !moved && e.isLeftMouse()) {
			float x = (float) px, y = (float) pz;
			Mark best = null;
			double near = 15;
			for (Mark m : marks()) {
				double r = Math.hypot(sx(m.x) - x, sy(m.z) - y);
				if (visible(m) && r < near) {
					near = r;
					best = m;
				}
			}
			if (best == null) {
				pick(wx(x), wz(y));
			} else {
				pick(best.x, best.z);
				picked = best;
			}
			Sounds.own("tick");
		}
		drag = false;
		return super.mouseReleased(e);
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (Keys.MAP.matches(e)) {
			onClose();
			return true;
		}
		return super.keyPressed(e);
	}

	/** 시험용: 월드의 이 자리가 창의 어디에 있는가. */
	public double[] place(double x, double z) {
		return d.onWindow(sx(x), sy(z));
	}
}
