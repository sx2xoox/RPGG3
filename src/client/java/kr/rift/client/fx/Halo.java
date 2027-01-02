package kr.rift.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

/** 둥근 빛 번짐. 그림 대신 꼭짓점 색으로 그려 화면에 더한다. 텍스처 방식은 옅은 부분이 잘려 둥근 테두리가 남는다. */
public final class Halo {
	public static final RenderType TYPE = RenderTypes.lightning();
	private static final int SIDES = 20;
	/** {반지름, 밝기}. 바깥으로 갈수록 부드럽게 0 이 된다. */
	private static final float[][] RINGS = {{0, 1}, {0.2F, 0.62F}, {0.42F, 0.31F}, {0.68F, 0.1F}, {1, 0}};

	/** at 을 중심으로 u, v 가 펼치는 원. 앞뒤에서 다 보인다. */
	public static void draw(PoseStack.Pose pose, VertexConsumer out, Vec3 at, Vec3 u, Vec3 v, int rgb, float strength) {
		for (int i = 0; i < SIDES; i++) {
			for (int r = 0; r + 1 < RINGS.length; r++) {
				for (int k = 0; k < 8; k++) {
					int c = k < 4 ? k : 7 - k;
					float[] ring = RINGS[c == 1 || c == 2 ? r + 1 : r];
					double a = Math.PI * 2 * (c < 2 ? i : i + 1) / SIDES;
					Vec3 p = at.add(u.scale(Math.cos(a) * ring[0])).add(v.scale(Math.sin(a) * ring[0]));
					out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(Math.round(255 * Math.clamp(strength * ring[1], 0, 1)) << 24 | rgb & 0xFFFFFF);
				}
			}
		}
	}

	private Halo() {
	}
}
