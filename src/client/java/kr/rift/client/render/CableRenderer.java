package kr.rift.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kr.rift.Rift;
import kr.rift.block.PoleBlockEntity;
import kr.rift.block.PropBlock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 전봇대 사이에 처진 전선. 십자로 겹친 얇은 띠를 이어 어느 각도에서도 끊기지 않게 한다. */
public final class CableRenderer implements BlockEntityRenderer<PoleBlockEntity, CableRenderer.State> {
	private static final Identifier TEX = Rift.id("textures/block/m_black.png");
	/** 완철 기준 {가로 위치, 높이, 처짐, 굵기} (블록). 위쪽은 고압선, 아래 둘은 통신선 묶음. */
	private static final float[][] LINES = {
		{-1.25F, 0.84F, 0.75F, 0.018F}, {-0.62F, 0.84F, 0.75F, 0.018F}, {1.25F, 0.84F, 0.75F, 0.018F},
		{0.94F, 0.16F, 1.0F, 0.018F},
		{0.24F, -1.7F, 1.15F, 0.03F}, {0.30F, -2.0F, 1.35F, 0.04F},
	};
	private static final int STEPS = 14;

	public static final class State extends BlockEntityRenderState {
		float dx, dy, dz;
		float sideX, sideZ;
		Vec3 eye = Vec3.ZERO;
		boolean linked;
	}

	public CableRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PoleBlockEntity be, State s, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(be, s, partial, camera, crumbling);
		BlockPos t = be.target();
		s.linked = t != null;
		if (t != null) {
			BlockPos p = be.getBlockPos();
			s.eye = camera.subtract(p.getX(), p.getY(), p.getZ());
			s.dx = t.getX() - p.getX();
			s.dy = t.getY() - p.getY();
			s.dz = t.getZ() - p.getZ();
			Direction side = be.getBlockState().getValue(PropBlock.FACING).getClockWise();
			s.sideX = side.getStepX();
			s.sideZ = side.getStepZ();
		}
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		if (!s.linked) {
			return;
		}
		int light = s.lightCoords;
		out.submitCustomGeometry(pose, RenderTypes.entityCutout(TEX), (p, b) -> {
			for (float[] l : LINES) {
				float x0 = 0.5F + s.sideX * l[0], z0 = 0.5F + s.sideZ * l[0];
				for (int i = 0; i < STEPS; i++) {
					float a = i / (float) STEPS, c = (i + 1) / (float) STEPS;
					float ya = l[1] + s.dy * a - l[2] * 4 * a * (1 - a), yc = l[1] + s.dy * c - l[2] * 4 * c * (1 - c);
					float ax = x0 + s.dx * a, az = z0 + s.dz * a, cx = x0 + s.dx * c, cz = z0 + s.dz * c;
					// 멀어지면 한 픽셀보다 가늘어져 점선처럼 끊기므로 거리만큼 굵기를 받쳐 준다
					float w = Math.max(l[3], (float) s.eye.distanceTo(new Vec3(ax, ya, az)) * 0.00085F);
					quad(p, b, light, ax, ya - w, az, ax, ya + w, az, cx, yc + w, cz, cx, yc - w, cz);
					float ox = s.sideX * w, oz = s.sideZ * w;
					quad(p, b, light, ax - ox, ya, az - oz, ax + ox, ya, az + oz, cx + ox, yc, cz + oz, cx - ox, yc, cz - oz);
				}
			}
		});
	}

	private static void quad(PoseStack.Pose p, VertexConsumer b, int light, float... v) {
		for (int i = 0; i < 4; i++) {
			b.addVertex(p, v[i * 3], v[i * 3 + 1], v[i * 3 + 2]).setColor(0xFFFFFFFF).setUv(i < 2 ? 0 : 1, i == 1 || i == 2 ? 1 : 0)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 1, 0);
		}
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 160;
	}
}
