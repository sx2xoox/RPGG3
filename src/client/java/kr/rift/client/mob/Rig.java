package kr.rift.client.mob;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.joml.Quaternionf;

/** tools/assets/mesh.py 가 내보낸 본 메시. 자세(Pose)를 받아 본마다 그린다. */
public final class Rig {
	/** 꼭짓점 넷 × (x y z u v) + 법선 3 + 빛남(0 없음, 1 덧그림, 2 결정: 바탕도 늘 밝게). */
	private static final int QUAD = 24;

	private record Bone(int parent, float x, float y, float z, float[] quads) {
	}

	private final Bone[] bones;
	private final Map<String, Integer> index = new HashMap<>();
	/** 빛나는 면이 하나라도 있는가. 없으면 빛나는 그림도 없다. */
	public final boolean glows;

	public Rig(String name) {
		String path = "/assets/rift/mob/" + name + ".json";
		try (Reader r = new InputStreamReader(Objects.requireNonNull(Rig.class.getResourceAsStream(path), path), StandardCharsets.UTF_8)) {
			JsonArray list = JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("bones");
			bones = new Bone[list.size()];
			boolean any = false;
			for (int i = 0; i < bones.length; i++) {
				JsonObject b = list.get(i).getAsJsonObject();
				float[] o = floats(b.getAsJsonArray("o"));
				bones[i] = new Bone(b.get("p").getAsInt(), o[0], o[1], o[2], floats(b.getAsJsonArray("q")));
				index.put(b.get("n").getAsString(), i);
				for (int k = QUAD - 1; k < bones[i].quads.length; k += QUAD) {
					any |= bones[i].quads[k] != 0;
				}
			}
			glows = any;
		} catch (IOException e) {
			throw new IllegalStateException(path, e);
		}
	}

	private static float[] floats(JsonArray a) {
		float[] f = new float[a.size()];
		for (int i = 0; i < f.length; i++) {
			f[i] = a.get(i).getAsFloat();
		}
		return f;
	}

	/** 본마다 회전(도)과 이동(1/16 블록)을 더해 쌓는다. 회전 x+ 는 앞(-z)으로 들어 올리는 방향. */
	public final class Pose {
		private final float[] v = new float[bones.length * 6];
		private final boolean[] hidden = new boolean[bones.length];

		/** 이 본과 거기 달린 것을 그리지 않는다. */
		public Pose hide(String bone) {
			hidden[index.get(bone)] = true;
			return this;
		}

		public Pose turn(String bone, float x, float y, float z) {
			return add(bone, 0, x, y, z);
		}

		public Pose move(String bone, float x, float y, float z) {
			return add(bone, 3, x, y, z);
		}

		private Pose add(String bone, int at, float x, float y, float z) {
			int i = index.get(bone) * 6 + at;
			v[i] += x;
			v[i + 1] += y;
			v[i + 2] += z;
			return this;
		}

		/** 몸 중심에서 바깥으로 모든 본을 흩뜨린다. */
		public void burst(float amount, float drop) {
			for (int i = 0; i < bones.length; i++) {
				Bone b = bones[i];
				float d = (float) Math.sqrt(b.x * b.x + b.z * b.z) + 1, k = amount / (b.parent < 0 ? 4 : 1);
				float wild = (i * 37 % 11) / 11F;
				v[i * 6 + 3] += b.x / d * k + (wild - 0.5F) * k;
				v[i * 6 + 4] -= drop * (0.3F + wild * 0.4F);
				v[i * 6 + 5] += b.z / d * k + ((i * 53 % 13) / 13F - 0.5F) * k;
				v[i * 6] += (wild - 0.5F) * amount * 6;
				v[i * 6 + 2] += ((i * 29 % 7) / 7F - 0.5F) * amount * 6;
			}
		}
	}

	public boolean has(String bone) {
		return index.containsKey(bone);
	}

	public Pose pose() {
		return new Pose();
	}

	public interface Sink {
		void draw(PoseStack at, java.util.function.BiConsumer<PoseStack.Pose, VertexConsumer> solid, java.util.function.BiConsumer<PoseStack.Pose, VertexConsumer> glow);
	}

	/** 빛깔 없이 윤곽만. */
	public void shade(PoseStack stack, Pose pose, int overlay, Sink sink) {
		dark = true;
		draw(stack, pose, 0, overlay, -1, sink);
		dark = false;
	}

	private boolean dark;

	/** 원점은 발밑, 단위는 블록. */
	public void draw(PoseStack stack, Pose pose, int light, int overlay, int glowColor, Sink sink) {
		stack.pushPose();
		stack.scale(1 / 16F, 1 / 16F, 1 / 16F);
		children(-1, stack, pose, light, overlay, glowColor, sink);
		stack.popPose();
	}

	/** 본 하나만, 지금 좌표를 그 본의 축으로 보고 그린다. */
	public void bone(String name, PoseStack stack, int light, int overlay, Sink sink) {
		float[] q = bones[index.get(name)].quads;
		sink.draw(stack, (p, out) -> emit(q, p, out, light, overlay, -1, false), (p, out) -> emit(q, p, out, 0xF000F0, overlay, -1, true));
	}

	private void children(int parent, PoseStack stack, Pose pose, int light, int overlay, int glowColor, Sink sink) {
		float px = parent < 0 ? 0 : bones[parent].x, py = parent < 0 ? 0 : bones[parent].y, pz = parent < 0 ? 0 : bones[parent].z;
		for (int i = 0; i < bones.length; i++) {
			Bone b = bones[i];
			if (b.parent != parent || pose.hidden[i]) {
				continue;
			}
			int k = i * 6;
			float d = (float) Math.PI / 180;
			stack.pushPose();
			stack.translate(b.x - px + pose.v[k + 3], b.y - py + pose.v[k + 4], b.z - pz + pose.v[k + 5]);
			stack.rotate(new Quaternionf().rotationZYX(pose.v[k + 2] * d, pose.v[k + 1] * d, pose.v[k] * d));
			int body = dark ? 0xFF1C2832 : -1;
			sink.draw(stack, (p, out) -> emit(b.quads, p, out, light, overlay, body, false), (p, out) -> emit(b.quads, p, out, 0xF000F0, overlay, glowColor, true));
			children(i, stack, pose, light, overlay, glowColor, sink);
			stack.popPose();
		}
	}

	private static void emit(float[] q, PoseStack.Pose p, VertexConsumer out, int light, int overlay, int color, boolean glowOnly) {
		for (int i = 0; i < q.length; i += QUAD) {
			if (glowOnly && q[i + 23] == 0) {
				continue;
			}
			int lit = q[i + 23] == 2 || color == 0xFF1C2832 ? 0xF000F0 : light;
			for (int v = 0; v < 4; v++) {
				int k = i + v * 5;
				out.addVertex(p, q[k], q[k + 1], q[k + 2]).setColor(color).setUv(q[k + 3], q[k + 4]).setOverlay(overlay).setLight(lit).setNormal(p, q[i + 20], q[i + 21], q[i + 22]);
			}
		}
	}
}
