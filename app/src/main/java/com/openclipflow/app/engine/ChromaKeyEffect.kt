@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.openclipflow.app.engine

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.openclipflow.app.model.ChromaKey

/** Zielone tło: piksele o barwie zbliżonej do wybranej stają się przezroczyste, a jej odblask znika z krawędzi. */
class ChromaKeyEffect(private val key: ChromaKey) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram = Program(key, useHdr)

    private class Program(key: ChromaKey, useHdr: Boolean) : BaseGlShaderProgram(useHdr, 1) {
        private val gl = try {
            GlProgram(VERTEX, FRAGMENT)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }

        init {
            gl.setBufferAttribute("aPos", GlUtil.getNormalizedCoordinateBounds(), GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE)
            gl.setFloatsUniform("uKey", floatArrayOf((key.color shr 16 and 255) / 255f, (key.color shr 8 and 255) / 255f, (key.color and 255) / 255f))
            val near = 0.02f + key.similarity * 0.5f
            gl.setFloatsUniform("uRange", floatArrayOf(near, near + 0.01f + key.softness * 0.3f))
        }

        override fun configure(inputWidth: Int, inputHeight: Int) = Size(inputWidth, inputHeight)

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                gl.use()
                gl.setSamplerTexIdUniform("uTex", inputTexId, 0)
                gl.bindAttributesAndUniforms()
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
                GlUtil.checkGlError()
            } catch (e: GlUtil.GlException) {
                throw VideoFrameProcessingException(e, presentationTimeUs)
            }
        }

        override fun release() {
            super.release()
            try {
                gl.delete()
            } catch (e: GlUtil.GlException) {
                throw VideoFrameProcessingException(e)
            }
        }
    }

    private companion object {
        const val VERTEX = """
            attribute vec4 aPos;
            varying vec2 vUv;
            void main() {
              gl_Position = aPos;
              vUv = aPos.xy * 0.5 + 0.5;
            }
        """

        // Porównanie samej barwy (Cb, Cr), więc cienie na tle też znikają.
        const val FRAGMENT = """
            precision highp float;
            uniform sampler2D uTex;
            uniform vec3 uKey;
            uniform vec2 uRange;
            varying vec2 vUv;
            vec2 chroma(vec3 c) {
              return vec2(dot(c, vec3(-0.1146, -0.3854, 0.5)), dot(c, vec3(0.5, -0.4542, -0.0458)));
            }
            void main() {
              vec4 c = texture2D(uTex, vUv);
              vec2 k = chroma(uKey);
              vec2 p = chroma(c.rgb);
              float a = smoothstep(uRange.x, uRange.y, distance(p, k));
              float spill = max(0.0, dot(p, normalize(k + vec2(0.0001)))) * (1.0 - smoothstep(uRange.y, uRange.y * 2.0, distance(p, k)));
              float y = dot(c.rgb, vec3(0.2126, 0.7152, 0.0722));
              vec3 rgb = mix(c.rgb, vec3(y), clamp(spill * 2.0, 0.0, 1.0));
              gl_FragColor = vec4(rgb * step(0.004, a), c.a * a);
            }
        """
    }
}
