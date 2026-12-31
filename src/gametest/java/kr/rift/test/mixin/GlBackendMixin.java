package kr.rift.test.mixin;

import com.mojang.renderpearl.backend.opengl.GlBackend;
import org.lwjgl.sdl.SDLVideo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 가상 디스플레이(Xvfb)에는 sRGB 창 형식이 없다. 촬영 환경에서만 그 요구를 뺀다. */
@Mixin(GlBackend.class)
abstract class GlBackendMixin {
	@Redirect(method = "*", at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLVideo;SDL_GL_SetAttribute(II)Z"))
	private boolean rift$skipSrgb(int attribute, int value) {
		return attribute == SDLVideo.SDL_GL_FRAMEBUFFER_SRGB_CAPABLE || SDLVideo.SDL_GL_SetAttribute(attribute, value);
	}
}
