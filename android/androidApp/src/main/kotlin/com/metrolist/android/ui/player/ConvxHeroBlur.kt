package com.metrolist.android.ui.player

import android.graphics.RenderEffect
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toIntSize

/**
 * Hero Blend's progressive foot, adapted from Convx (cosmictaserdev-creator/Convx,
 * GPL-3.0, authorized under exception 4 of AGENTS.md): a quarter-resolution,
 * per-row gaussian that starts at 78 % of the artwork's height and grows to a
 * 48 pt blur at the foot, drawn as two separable passes over a GPU shader.
 */
internal fun convxHeroFadeOutStops(
    start: Float = 0.78f,
    end: Float = 1f,
    steps: Int = 24,
): List<Pair<Float, Color>> {
    val stops = ArrayList<Pair<Float, Color>>(steps + 2)
    stops.add(0f to Color.Black)
    stops.add(start to Color.Black)
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val eased = t * t * (3f - 2f * t)
        stops.add((start + (end - start) * t) to Color.Black.copy(alpha = 1f - eased))
    }
    return stops
}

internal fun convxHeroFadeBrush(): Brush =
    Brush.verticalGradient(colorStops = convxHeroFadeOutStops().toTypedArray())

@Composable
internal fun Modifier.convxHeroFootBlur(videoFrame: () -> Int): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return this
    val sharp = rememberGraphicsLayer()
    val small = rememberGraphicsLayer()
    val density = LocalDensity.current
    val currentFrame = rememberUpdatedState(videoFrame)
    return this then
        ConvxHeroBlurElement(
            sharp = sharp,
            small = small,
            density = density,
            videoFrame = { currentFrame.value() },
        )
}

private data class ConvxHeroBlurElement(
    val sharp: GraphicsLayer,
    val small: GraphicsLayer,
    val density: Density,
    val videoFrame: () -> Int,
) : ModifierNodeElement<ConvxHeroBlurNode>() {
    override fun create(): ConvxHeroBlurNode = ConvxHeroBlurNode(sharp, small, density, videoFrame)

    override fun update(node: ConvxHeroBlurNode) {
        node.sharp = sharp
        node.small = small
        node.layerDensity = density
        node.videoFrame = videoFrame
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class ConvxHeroBlurNode(
    var sharp: GraphicsLayer,
    var small: GraphicsLayer,
    var layerDensity: Density,
    var videoFrame: () -> Int,
) : Modifier.Node(), DrawModifierNode {
    private val horizontal = android.graphics.RuntimeShader(ConvxHeroBlurShader.replace("AXIS", "float2(1.0, 0.0)"))
    private val vertical = android.graphics.RuntimeShader(ConvxHeroBlurShader.replace("AXIS", "float2(0.0, 1.0)"))
    private var effectKey: ConvxHeroBlurKey? = null

    private data class ConvxHeroBlurKey(
        val width: Int,
        val height: Int,
        val side: Float,
        val pxPerPt: Float,
    )

    override fun ContentDrawScope.draw() {
        // Read the frame counter in draw so a TextureView frame invalidates the
        // captured layers too: Compose does not see the texture's own repaints.
        videoFrame()
        val size = size.toIntSize()
        if (size.width == 0 || size.height == 0) {
            drawContent()
            return
        }
        val sw = (size.width + HeroBlurDown - 1) / HeroBlurDown
        val sh = (size.height + HeroBlurDown - 1) / HeroBlurDown
        val sx = sw / size.width.toFloat()
        val sy = sh / size.height.toFloat()
        val content = this
        val layout = layoutDirection
        sharp.recordLayer(layerDensity, layout, size) { content.drawContent() }
        small.recordLayer(layerDensity, layout, IntSize(sw, sh)) {
            scale(sx, sy, pivot = Offset.Zero) { drawLayer(sharp) }
        }
        val side = sh.toFloat()
        val key = ConvxHeroBlurKey(sw, sh, side, sw / 402f)
        if (effectKey != key) {
            fun configure(shader: android.graphics.RuntimeShader) {
                shader.setFloatUniform("size", sw.toFloat(), sh.toFloat())
                shader.setFloatUniform("side", side)
                shader.setFloatUniform("mirrorAt", side)
                shader.setFloatUniform("pxPerPt", key.pxPerPt)
                shader.setFloatUniform("progress", 0f)
                shader.setFloatUniform("washEnabled", 0f)
                shader.setColorUniform("pageColor", android.graphics.Color.TRANSPARENT)
            }
            configure(horizontal)
            configure(vertical)
            small.renderEffect =
                RenderEffect.createChainEffect(
                    RenderEffect.createRuntimeShaderEffect(vertical, "content"),
                    RenderEffect.createRuntimeShaderEffect(horizontal, "content"),
                ).asComposeRenderEffect()
            effectKey = key
        }
        drawLayer(sharp)
        scale(1f / sx, 1f / sy, pivot = Offset.Zero) { drawLayer(small) }
    }
}

private fun GraphicsLayer.recordLayer(
    density: Density,
    layoutDirection: LayoutDirection,
    size: IntSize,
    block: DrawScope.() -> Unit,
) {
    record(density = density, layoutDirection = layoutDirection, size = size) {
        block()
    }
}

/** Blur layer downscale: 1/4 keeps the 48 pt foot at a ~32 px tap radius. */
private const val HeroBlurDown = 4

private const val ConvxHeroBlurShader = """
uniform shader content;
uniform float2 size;
uniform float side;
uniform float mirrorAt;
uniform float pxPerPt;
uniform float progress;
uniform float washEnabled;
layout(color) uniform half4 pageColor;

float ease(float a, float b, float x) {
    float t = clamp((x - a) / (b - a), 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
}

float sigmaAt(float y) {
    float fr = y / side;
    float k = max(fr - 0.78, 0.0);
    float foot = fr <= 0.78 ? 0.0 : min(48.0, 207.0 * pow(k, 1.855));
    float rs = mix(1.1, -0.6, progress);
    float re = mix(1.3, -0.05, progress);
    float climb = 28.0 * ease(rs, re, fr);
    return max(foot, climb) * pxPerPt;
}

half4 main(float2 c) {
    float2 axis = AXIS;
    float s = sigmaAt(c.y);
    float my = c.y < mirrorAt ? c.y : max(2.0 * mirrorAt - c.y, 0.5);
    float2 base = axis.x > 0.5 ? float2(c.x, min(my, mirrorAt - 0.5)) : c;
    if (s < 0.05) {
        if (axis.x > 0.5) return content.eval(base);
        return pageColor * half(washEnabled * ease(307.0 / 393.0, 1.21, c.y / side));
    }
    float stepPx = max(1.0, s * 3.0 / 40.0);
    float4 acc = float4(0.0);
    float wsum = 0.0;
    for (int i = -40; i <= 40; i++) {
        float d = float(i) * stepPx;
        float w = exp(-0.5 * d * d / (s * s));
        float2 q = clamp(base + axis * d, float2(0.5), size - 0.5);
        acc += float4(content.eval(q)) * w;
        wsum += w;
    }
    float4 col = acc / wsum;
    if (axis.y > 0.5) {
        float n = fract(sin(dot(c, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
        col.rgb += n / 255.0;
        col *= ease(0.0, 1.5, s);
        float wash = washEnabled * ease(307.0 / 393.0, 1.21, c.y / side);
        col = col * (1.0 - wash) + float4(pageColor) * wash;
    }
    return half4(col);
}
"""
