package kr.rift.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import kr.rift.Rift;
import kr.rift.block.MeshBlock;
import kr.rift.block.PropBlock;
import kr.rift.client.fx.Halo;
import kr.rift.client.mob.Rig;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 솟은 결정과 떠 있는 잔해. 결정은 숨 쉬듯 밝아지고, 잔해는 제각기 떠다닌다. */
public final class MeshRenderer implements BlockEntityRenderer<MeshBlock.Entity, MeshRenderer.State> {
	private record Look(Rig rig, RenderType solid, RenderType glow) {
	}

	/** 빛 번짐의 반지름(블록). */
	private static final Map<String, Float> HALO = Map.of("crystal_wall", 5F, "crystal_ground", 4F, "crystal_crown", 8F, "crystal_small", 1.8F, "crystal_hang", 5F);
	private static final Set<String> LARGE = Set.of("gantry", "ship", "bridge_cable", "bridge_arch", "tank", "chimney", "toll_canopy", "tunnel_collar", "tunnel_name");
	private final Map<String, Look> looks = new HashMap<>();

	public static final class State extends BlockEntityRenderState {
		String mesh = "";
		float yaw, age;
	}

	public MeshRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(MeshBlock.Entity be, State s, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(be, s, partial, camera, crumbling);
		s.mesh = ((MeshBlock) be.getBlockState().getBlock()).mesh;
		if (LARGE.contains(s.mesh) || s.mesh.startsWith("park_")) {
			// 뿌리 칸은 물속이나 기초 안이라 어둡다. 큰 구조물은 하늘빛을 그대로 받는다
			s.lightCoords = 15 << 20;
		}
		s.yaw = 180 - be.getBlockState().getValue(PropBlock.FACING).toYRot();
		// 자리마다 박자를 어긋나게 한다
		s.age = be.getLevel().getGameTime() % 72000 + partial + Math.floorMod(be.getBlockPos().hashCode(), 97) * 3;
	}

	@Override
	public void submit(State s, PoseStack stack, SubmitNodeCollector out, CameraRenderState camera) {
		Look look = looks.computeIfAbsent(s.mesh, n -> new Look(new Rig(n), RenderTypes.entityCutout(Rift.id("textures/mob/" + n + ".png")), RenderTypes.eyes(Rift.id("textures/mob/" + n + "_glow.png"))));
		Rig.Pose pose = look.rig.pose();
		if (s.mesh.equals("rift_debris")) {
			float a = s.age;
			for (int i = 0; i < 8; i++) {
				pose.move("c" + i, 0, Mth.sin(a * 0.021F + i * 1.9F) * 5, 0).turn("c" + i, Mth.sin(a * 0.013F + i) * 9, a * (i % 2 == 0 ? 0.16F : -0.12F), 0);
			}
			for (int i = 0; i < 5; i++) {
				pose.move("k" + i, 0, Mth.sin(a * 0.03F + i * 2.3F) * 7, 0).turn("k" + i, 0, a * 0.7F, 12);
			}
			for (int i = 0; i < 12; i++) {
				// 불티는 아래에서 위로 천천히 올라간다
				float t = (a * (0.35F + i % 5 * 0.07F) + i * 41) % 130;
				pose.move("m" + i, Mth.sin(a * 0.03F + i) * 4, t - 20, 0).turn("m" + i, a * 2, a * 3, 0);
			}
		}
		if (s.mesh.equals("jet_fan_on")) {
			pose.turn("rotor", 0, 0, s.age * 23 % 360);
		}
		if (s.mesh.startsWith("sky_rock")) {
			pose.move("rock", 0, Mth.sin(s.age * 0.017F) * 9, 0).turn("rock", Mth.sin(s.age * 0.011F) * 12, s.age * 0.12F, Mth.sin(s.age * 0.008F) * 8);
		}
		if (s.mesh.equals("park_wheel")) {
			for (int i = 0; i < 16; i++) {
				if (i != 5) {
					pose.turn("g" + i, 0, 0, Mth.sin(s.age * 0.023F + i * 1.7F) * 5);
				}
			}
		}
		if (s.mesh.equals("park_carousel")) {
			pose.turn("spin", 0, s.age * 0.3F % 360, 0);
			for (int i = 0; i < 16; i++) {
				pose.move("h" + i, 0, Mth.sin(s.age * 0.04F + i * 2.4F) * 5, 0);
			}
		}
		if (s.mesh.equals("park_lantern") || s.mesh.equals("park_carousel")) {
			// 전구와 등불 둘레의 따뜻한 빛
			boolean lamp = s.mesh.equals("park_lantern");
			float r = lamp ? 2.6F : 11;
			stack.pushPose();
			stack.translate(0.5F, lamp ? 5.1F : 4.6F, 0.5F);
			stack.rotate(camera.orientation);
			stack.translate(0, 0, lamp ? 0.5 : 0);
			out.submitCustomGeometry(stack, Halo.TYPE, (p, b) -> Halo.draw(p, b, Vec3.ZERO, new Vec3(r, 0, 0), new Vec3(0, lamp ? r : 5, 0), 0xFFA850, lamp ? 0.42F : 0.2F));
			stack.popPose();
		}
		int g = Math.round(232 + 23 * Mth.sin(s.age * 0.045F));
		stack.pushPose();
		stack.translate(0.5F, 0, 0.5F);
		stack.rotate(Axis.YP.rotationDegrees(s.yaw));
		look.rig.draw(stack, pose, s.lightCoords, OverlayTexture.NO_OVERLAY, 0xFF000000 | g << 16 | g << 8 | g, (at, body, shine) -> {
			out.submitCustomGeometry(at, look.solid, body::accept);
			if (look.rig.glows) {
				out.submitCustomGeometry(at, look.glow, shine::accept);
			}
		});
		stack.popPose();
		float size = HALO.getOrDefault(s.mesh, 0F);
		if (size > 0) {
			// 결정 둘레의 옅은 빛 번짐
			stack.pushPose();
			stack.translate(0.5F, size * (s.mesh.equals("crystal_hang") ? -0.35F : 0.42F), 0.5F);
			stack.rotate(camera.orientation);
			stack.translate(0, 0, 0.3);      // 벽에 묻히지 않을 만큼만 앞으로
			float strength = 0.26F + (g - 209) * 0.003F;
			out.submitCustomGeometry(stack, Halo.TYPE, (p, b) -> Halo.draw(p, b, Vec3.ZERO, new Vec3(size, 0, 0), new Vec3(0, size, 0), 0x2FB4C4, strength));
			stack.popPose();
		}
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 320;
	}
}
