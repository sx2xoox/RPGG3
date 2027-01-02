package kr.rift.client.hud;

import kr.rift.Rift;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/** 기준 좌표를 실제 화면 픽셀로 옮겨 그린다. 글자는 화면 픽셀에 1:1 로 맞는 크기의 글꼴을 골라 번지지 않게 한다. */
final class Draw {
	static final int W = 1344, H = 756;
	private static final int[] SIZES = {10, 11, 12, 13, 14, 15, 16, 18, 20, 22, 24, 28, 32, 40};
	private final GuiGraphicsExtractor g;
	private final Font font;
	private final float k, ox, oy, px;

	private final boolean middle;
	/** 모든 색에 곱하는 진하기. */
	float fade = 1;

	Draw(GuiGraphicsExtractor g, Minecraft mc) {
		this(g, mc, false);
	}

	/** middle: 귀퉁이에 붙이지 않고 통째로 화면 가운데에 둔다(메뉴). */
	Draw(GuiGraphicsExtractor g, Minecraft mc, boolean middle) {
		this.middle = middle;
		this.g = g;
		font = mc.font;
		int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
		k = Math.min(w / (float) W, h / (float) H);
		// 화면비가 달라도 네 귀퉁이에 붙는다
		ox = w - W * k;
		oy = h - H * k;
		px = 1F / mc.getWindow().getGuiScale();
	}

	private int c(int color) {
		return fade >= 1 ? color : Math.round((color >>> 24) * fade) << 24 | color & 0xFFFFFF;
	}

	private float sx(float x) {
		return x * k + (middle ? ox / 2 : x > W * 0.6F ? ox : x > W * 0.4F ? ox / 2 : 0);
	}

	private float sy(float y) {
		return y * k + (middle ? oy / 2 : y > H * 0.6F ? oy : y > H * 0.4F ? oy / 2 : 0);
	}

	/** 화면 픽셀 좌표계로 들어간다. */
	private void enter(float x, float y) {
		g.pose().pushMatrix();
		g.pose().scale(px, px);
		g.pose().translate(x, y);
	}

	void fill(float x0, float y0, float x1, float y1, int color) {
		int l = Math.round(sx(x0)), t = Math.round(sy(y0));
		int w = Math.round((x1 - x0) * k), h = Math.max(1, Math.round((y1 - y0) * k));
		if (w > 0) {
			enter(l, t);
			g.fill(0, 0, w, h, c(color));
			g.pose().popMatrix();
		}
	}

	/** 이 안에만 그린다. unclip 으로 끝낸다. */
	void clip(float x0, float y0, float x1, float y1) {
		enter(0, 0);
		g.enableScissor(Math.round(sx(x0)), Math.round(sy(y0)), Math.round(sx(x1)), Math.round(sy(y1)));
		g.pose().popMatrix();
	}

	void unclip() {
		g.disableScissor();
	}

	/** 창 픽셀을 기준 좌표로. */
	float backX(double windowX) {
		return (float) ((windowX - ox / 2) / k);
	}

	float backY(double windowY) {
		return (float) ((windowY - oy / 2) / k);
	}

	double[] onWindow(float x, float y) {
		return new double[] {sx(x), sy(y)};
	}

	/** 사람을 선 자세로 그린다. size 는 1블록의 크기, turn 은 몸을 돌린 각도. */
	void person(net.minecraft.client.renderer.entity.state.LivingEntityRenderState s, float x0, float y0, float x1, float y1, float size, float turn) {
		s.bodyRot = 180 + turn;
		var spin = new org.joml.Quaternionf().rotateZ((float) Math.PI).rotateX(0.07F);
		g.entity(s, size * k * px, new org.joml.Vector3f(0, s.boundingBoxHeight / 2, 0), spin, null, Math.round(sx(x0) * px), Math.round(sy(y0) * px), Math.round(sx(x1) * px), Math.round(sy(y1) * px));
	}

	/** 사람이 아닌 모형을 그린다. mid 는 가운데에 올 높이(블록). */
	void model(net.minecraft.client.renderer.entity.state.EntityRenderState s, float x0, float y0, float x1, float y1, float size, float mid) {
		var spin = new org.joml.Quaternionf().rotateZ((float) Math.PI).rotateX(0.16F);
		g.entity(s, size * k * px, new org.joml.Vector3f(0, mid, 0), spin, null, Math.round(sx(x0) * px), Math.round(sy(y0) * px), Math.round(sx(x1) * px), Math.round(sy(y1) * px));
	}

	/** 창 전체를 한 색으로 덮는다. */
	void dim(int color) {
		enter(0, 0);
		g.fill(0, 0, Math.round(W * k + ox), Math.round(H * k + oy), color);
		g.pose().popMatrix();
	}

	void image(Identifier tex, float x, float y, float w, float h, int color) {
		int iw = Math.round(w * k), ih = Math.round(h * k);
		enter(Math.round(sx(x)), Math.round(sy(y)));
		g.blit(GuiPipeline.TEXTURED, tex, 0, 0, 0F, 0F, iw, ih, iw, ih, iw, ih, c(color));
		g.pose().popMatrix();
	}

	/** 그림의 (u0, v0)~(u1, v1) 부분만 그린다. 값은 0~1. 이웃한 조각 사이에 틈이 생기지 않게 끝을 픽셀에 맞춘다. */
	void part(Identifier tex, float x, float y, float w, float h, float u0, float v0, float u1, float v1) {
		int l = Math.round(sx(x)), t = Math.round(sy(y));
		enter(0, 0);
		g.blit(tex, l, t, Math.round(sx(x) + w * k), Math.round(sy(y) + h * k), u0, u1, v0, v1);
		g.pose().popMatrix();
	}

	/** 귀퉁이를 둥글린 판. from 에서 to 로 위아래 색이 바뀌고, edge 색의 가는 테두리를 두른다(0 이면 없음). */
	void panel(float x, float y, float w, float h, float radius, int from, int to, int edge) {
		from = c(from);
		to = c(to);
		edge = c(edge);
		int iw = Math.round(w * k), ih = Math.round(h * k), r = Math.max(1, Math.round(radius * k));
		enter(Math.round(sx(x)), Math.round(sy(y)));
		g.fillGradient(0, r, iw, ih - r, from, to);
		for (int i = r - 1; i >= 0; i--) {
			// i 번째 줄에서 안으로 들어가는 폭
			int in = inset(r, i);
			g.fill(in, i, iw - in, i + 1, from);
			g.fill(in, ih - 1 - i, iw - in, ih - i, to);
			if (edge != 0) {
				int run = Math.max(in + 1, i > 0 ? inset(r, i - 1) : 0);
				for (int row : new int[] {i, ih - 1 - i}) {
					g.fill(in, row, i == 0 ? iw - in : run, row + 1, edge);
					if (i > 0) {
						g.fill(iw - run, row, iw - in, row + 1, edge);
					}
				}
			}
		}
		if (edge != 0) {
			g.fill(0, r, 1, ih - r, edge);
			g.fill(iw - 1, r, iw, ih - r, edge);
		}
		g.pose().popMatrix();
	}

	private static int inset(int r, int row) {
		double dy = r - row - 0.5;
		return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
	}

	float width(String t, float size, boolean bold) {
		return font.width(styled(t, size, bold)) / k;
	}

	/** 16:9 사진으로 창을 빈틈없이 덮는다. zoom 만큼 키우고 (dx, dy) 만큼 민다(1 이 창 전체). */
	void photo(Identifier tex, float zoom, float dx, float dy) {
		float w = W * k + ox, h = H * k + oy, s = Math.max(w / 16, h / 9) * zoom;
		float pw = s * 16, ph = s * 9, l = (w - pw) / 2 + dx * w, t = (h - ph) / 2 + dy * h;
		enter(0, 0);
		g.blit(tex, Math.round(l), Math.round(t), Math.round(l + pw), Math.round(t + ph), 0F, 1F, 0F, 1F);
		g.pose().popMatrix();
	}

	/** 창 너비만큼 긴 가로띠. */
	void band(float y, float h, int color) {
		enter(0, 0);
		g.fill(0, Math.round(sy(y)), Math.round(W * k + ox), Math.round(sy(y) + h * k), c(color));
		g.pose().popMatrix();
	}

	/** 화면 전체를 덮는다. */
	void cover(Identifier tex, int color) {
		int w = Math.round(W * k + ox), h = Math.round(H * k + oy);
		enter(0, 0);
		g.blit(GuiPipeline.TEXTURED, tex, 0, 0, 0F, 0F, w, h, w, h, w, h, c(color));
		g.pose().popMatrix();
	}

	void line(float x0, float y0, float x1, float y1, float width, int color) {
		float a = sx(x0), b = sy(y0), dx = (x1 - x0) * k, dy = (y1 - y0) * k;
		enter(a, b);
		g.pose().rotate((float) Math.atan2(dy, dx));
		g.pose().scale((float) Math.hypot(dx, dy), Math.max(1, width * k));
		g.pose().translate(0, -0.5F);
		g.fill(0, 0, 1, 1, c(color));
		g.pose().popMatrix();
	}

	/** 귀퉁이에 붙이지 않고 창 전체 비율로 놓는 선. */
	void ray(float x0, float y0, float x1, float y1, float width, int color) {
		float fx = 1 + ox / (W * k), fy = 1 + oy / (H * k);
		float a = x0 * k * fx, b = y0 * k * fy, dx = (x1 - x0) * k * fx, dy = (y1 - y0) * k * fy;
		enter(a, b);
		g.pose().rotate((float) Math.atan2(dy, dx));
		g.pose().scale((float) Math.hypot(dx, dy), Math.max(1, width * k));
		g.fill(0, 0, 1, 1, c(color));
		g.pose().popMatrix();
	}

	void icon(Identifier tex, float x, float y, float size, int color) {
		iconFrom(tex, x, y, size, 0, color);
	}

	/** 위쪽 from 비율만큼을 잘라내고 그린다. */
	void iconFrom(Identifier tex, float x, float y, float size, float from, int color) {
		int s = Math.round(size * k), cut = Math.round(s * from);
		if (cut < s) {
			enter(Math.round(sx(x)), Math.round(sy(y)));
			g.blit(GuiPipeline.TEXTURED, tex, 0, cut, 0F, (float) cut, s, s - cut, s, s - cut, s, s, c(color));
			g.pose().popMatrix();
		}
	}

	private MutableComponent styled(String t, float size, boolean bold) {
		float want = size * k;
		int best = SIZES[0];
		for (int s : SIZES) {
			if (Math.abs(s - want) < Math.abs(best - want)) {
				best = s;
			}
		}
		FontDescription f = new FontDescription.Resource(Rift.id((bold ? "hud_bold_" : "hud_") + best));
		return Component.literal(t).withStyle(st -> st.withFont(f));
	}

	/** y 는 글자 밑줄(baseline). align 0 왼쪽, 1 가운데, 2 오른쪽. 기준 좌표 폭을 돌려준다. */
	private float put(String t, float x, float y, float size, boolean bold, int color, int align) {
		MutableComponent c = styled(t, size, bold);
		int w = font.width(c);
		enter(Math.round(sx(x)) - w * align / 2, Math.round(sy(y)) - 7);
		color = c(color);
		int shadow = (color >>> 24) * 150 / 255 << 24 | 0x0A0F14;
		g.text(font, c, 0, 1, shadow, false);
		g.text(font, c, 0, 0, color, false);
		g.pose().popMatrix();
		return w / k;
	}

	void text(String t, float x, float y, float size, boolean bold, int color) {
		put(t, x, y, size, bold, color, 0);
	}

	void center(String t, float x, float y, float size, boolean bold, int color) {
		put(t, x, y, size, bold, color, 1);
	}

	float right(String t, float x, float y, float size, boolean bold, int color) {
		return put(t, x, y, size, bold, color, 2);
	}
}
