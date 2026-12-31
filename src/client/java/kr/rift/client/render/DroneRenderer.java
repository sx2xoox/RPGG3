package kr.rift.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kr.rift.combat.Drone;
import kr.rift.item.RiftItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class DroneRenderer extends EntityRenderer<Drone, DroneRenderer.State> {
	public static final class State extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		float yaw, pitch, lean, age;
	}

	private final ItemModelResolver items;
	private ItemStack stack;

	public DroneRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
		items = ctx.getItemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(Drone e, State s, float partial) {
		super.extractRenderState(e, s, partial);
		s.yaw = e.getYRot(partial);
		s.pitch = e.getXRot(partial);
		s.age = e.tickCount + partial;
		// 움직이는 쪽으로 기운다
		s.lean = Math.min(18, (float) Math.hypot(e.getX() - e.xo, e.getZ() - e.zo) * 60);
		if (stack == null) {
			stack = new ItemStack(RiftItems.get("tactical_drone"));
		}
		items.updateForNonLiving(s.item, stack, ItemDisplayContext.NONE, e);
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		float in = Math.min(1, s.age / 8);
		pose.pushPose();
		pose.translate(0, 0.2F + 0.05F * Mth.sin(s.age * 0.13F), 0);
		pose.rotate(Axis.YP.rotationDegrees(180 - s.yaw));
		pose.rotate(Axis.XP.rotationDegrees(-s.pitch * 0.7F - s.lean));
		pose.rotate(Axis.ZP.rotationDegrees(3 * Mth.sin(s.age * 0.07F)));
		pose.scale(0.32F * in, 0.32F * in, 0.32F * in);
		s.item.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
		pose.popPose();
		super.submit(s, pose, out, camera);
	}
}
