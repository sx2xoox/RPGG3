package kr.rift.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kr.rift.combat.TrainingTarget;
import kr.rift.item.RiftItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class TargetRenderer extends EntityRenderer<TrainingTarget, TargetRenderer.State> {
	public static final class State extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		float yaw, lean;
	}

	private final ItemModelResolver items;
	private ItemStack stack;

	public TargetRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
		items = ctx.getItemModelResolver();
		shadowRadius = 0.4F;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TrainingTarget e, State s, float partial) {
		super.extractRenderState(e, s, partial);
		s.yaw = e.yBodyRot;
		float hurt = e.hurtTime > 0 ? (e.hurtTime - partial) / 10F : 0;
		s.lean = e.deathTime > 0 ? Math.min(88, (e.deathTime + partial) * (e.deathTime + partial) * 1.5F) : 13 * hurt * hurt;
		if (stack == null) {
			stack = new ItemStack(RiftItems.get("training_target"));
		}
		items.updateForNonLiving(s.item, stack, ItemDisplayContext.NONE, e);
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		pose.pushPose();
		pose.rotate(Axis.YP.rotationDegrees(180 - s.yaw));
		pose.rotate(Axis.XP.rotationDegrees(s.lean));
		pose.translate(0, 0.5F, 0);
		s.item.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
		pose.popPose();
		super.submit(s, pose, out, camera);
	}
}
