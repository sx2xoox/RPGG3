package kr.rift.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kr.rift.client.ClientState;
import kr.rift.item.RiftItems;
import kr.rift.quest.Goal;
import kr.rift.quest.Job;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import kr.rift.world.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** 살펴볼 자리의 바닥에 까는 빛. 얼마나 가까이 서야 하는지 알려 준다. */
final class Points {
	private static final double SEEN = 64;
	private static ItemStackRenderState drone;

	static void draw(LevelSubmitContext ctx) {
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		float beat = 0.75F + 0.25F * (float) Math.sin((Minecraft.getInstance().level.getGameTime() % 40 + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 40 * Math.PI * 2);
		kr.rift.parcel.Order.Stop stop = ClientState.route.goal();
		if (stop != null && stop.far(cam.x, cam.z) < SEEN) {
			boolean full = ClientState.route.loaded;
			if (!full) {
				look(ctx, "parcel", new Goal.Spot(stop.x(), stop.y(), stop.z()), cam);
			}
			Vec3 at = new Vec3(stop.x(), stop.y() + 0.06, stop.z()).subtract(cam);
			ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), Halo.TYPE, (pose, out) -> Halo.draw(pose, out, at, new Vec3(4.6, 0, 0), new Vec3(0, 0, 4.6), full ? 0x4FE3EC : 0xF0A050, 0.8F * beat));
		}
		for (Job job : ClientState.mail.jobs.values()) {
			Goal g = job.goal();
			if (g == null || g.type() != Goal.Type.SCAN) {
				continue;
			}
			for (int i = 0; i < g.points().size(); i++) {
				Goal.Spot s = g.points().get(i);
				if ((job.count & 1 << i) == 0 && s.far(cam.x, cam.z) < SEEN) {
					look(ctx, g.look(), s, cam);
					Vec3 at = new Vec3(s.x(), s.y() + 0.06, s.z()).subtract(cam);
					ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), Halo.TYPE, (pose, out) -> Halo.draw(pose, out, at, new Vec3(2.6, 0, 0), new Vec3(0, 0, 2.6), 0xF0A050, 0.8F * beat));
				}
			}
		}
	}

	/** 챙기거나 살필 물건. 일이 끝난 자리에서는 사라지므로 블록으로 놓지 않고 그리기만 한다. */
	private static void look(LevelSubmitContext ctx, String look, Goal.Spot s, Vec3 cam) {
		if (look.isEmpty()) {
			return;
		}
		ClientLevel level = Minecraft.getInstance().level;
		BlockPos pos = BlockPos.containing(s.x(), s.y() + 0.5, s.z());
		PoseStack pose = ctx.poseStack();
		pose.pushPose();
		if (look.equals("drone")) {
			if (drone == null) {
				drone = new ItemStackRenderState();
				Minecraft.getInstance().getItemModelResolver().updateForTopItem(drone, new ItemStack(RiftItems.get("tactical_drone")), ItemDisplayContext.NONE, level, null, 0);
			}
			pose.translate(s.x() - cam.x, s.y() + 0.14 - cam.y, s.z() - cam.z);
			pose.rotate(Axis.YP.rotationDegrees(pos.getX() * 37 % 360));
			pose.rotate(Axis.ZP.rotationDegrees(24));
			pose.scale(0.4F, 0.4F, 0.4F);
			drone.submit(pose, ctx.submitNodeCollector(), LightCoordsUtil.getLightCoords(level, pos), OverlayTexture.NO_OVERLAY, 0);
		} else {
			MovingBlockRenderState b = new MovingBlockRenderState();
			b.randomSeedPos = b.blockPos = pos;
			b.blockState = Canvas.block(look);
			b.biome = level.getBiome(pos);
			b.cardinalLighting = level.cardinalLighting();
			b.lightEngine = level.getLightEngine();
			pose.translate(s.x() - 0.5 - cam.x, s.y() - cam.y, s.z() - 0.5 - cam.z);
			ctx.submitNodeCollector().submitMovingBlock(pose, b, 0);
		}
		pose.popPose();
	}

	private Points() {
	}
}
