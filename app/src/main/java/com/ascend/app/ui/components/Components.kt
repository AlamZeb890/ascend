@file:OptIn(ExperimentalTextApi::class)

package com.ascend.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ascend.app.ui.theme.Neo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ------------------------------------------------------------------
//  Interaction
// ------------------------------------------------------------------

/** Click with a springy "press-in" scale instead of a ripple. */
fun Modifier.pressable(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.94f else 1f,
        spring(dampingRatio = 0.45f, stiffness = 600f),
        label = "press",
    )
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

// ------------------------------------------------------------------
//  Background: animated aurora + twinkling stars
// ------------------------------------------------------------------

@Composable
fun AuroraBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "aurora")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(26000, easing = LinearEasing)), label = "phase")
    val tw by t.animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "tw")
    val stars = remember {
        val r = Random(7)
        List(90) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) }
    }
    Box(modifier.fillMaxSize().background(Neo.Bg)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val a = phase * 2f * PI.toFloat()
            fun blob(cx: Float, cy: Float, r: Float, c: Color) {
                drawCircle(Brush.radialGradient(listOf(c, Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
            }
            blob(w * (0.2f + 0.18f * sin(a)), h * (0.12f + 0.08f * cos(a)), w * 0.95f, Neo.Violet.copy(alpha = 0.24f))
            blob(w * (0.9f + 0.1f * cos(a * 2f)), h * (0.45f + 0.12f * sin(a)), w * 0.8f, Neo.Cyan.copy(alpha = 0.12f))
            blob(w * (0.3f + 0.2f * cos(a * 3f)), h * (0.92f + 0.05f * sin(a * 2f)), w * 0.9f, Neo.Magenta.copy(alpha = 0.13f))
            // subtle horizon grid
            val gy = h * 0.82f
            for (i in 0..6) {
                val y = gy + i * i * 6f
                drawLine(Neo.Cyan.copy(alpha = 0.035f), Offset(0f, y), Offset(w, y), 1f)
            }
            stars.forEach { (x, y, s) ->
                val flicker = (sin((tw + s) * 2f * PI.toFloat()) + 1f) / 2f
                val alpha = (0.15f + 0.85f * flicker) * (0.25f + 0.6f * s)
                drawCircle(Color.White.copy(alpha = alpha), 0.6f + s * 1.6f, Offset(x * w, y * h))
            }
        }
        content()
    }
}

// ------------------------------------------------------------------
//  Cards, buttons, text
// ------------------------------------------------------------------

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accent: Color = Neo.Cyan,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    val base = if (onClick != null) modifier.pressable(onClick) else modifier
    Column(
        base
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.075f), Color.White.copy(alpha = 0.02f))))
            .border(
                1.dp,
                Brush.linearGradient(listOf(accent.copy(alpha = 0.6f), Color.White.copy(alpha = 0.05f), accent.copy(alpha = 0.22f))),
                shape,
            )
            .padding(padding),
        content = content,
    )
}

@Composable
fun NeonButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Neo.Cyan,
    color2: Color = Neo.Violet,
    small: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .pressable { if (enabled) onClick() }
            .shadow(if (enabled) 14.dp else 0.dp, shape, ambientColor = color, spotColor = color)
            .clip(shape)
            .background(if (enabled) Brush.horizontalGradient(listOf(color, color2)) else SolidColor(Color.White.copy(alpha = 0.08f)))
            .padding(horizontal = if (small) 14.dp else 22.dp, vertical = if (small) 8.dp else 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) Neo.Ink else Neo.Dim,
            fontWeight = FontWeight.Bold,
            fontSize = if (small) 13.sp else 15.sp,
            letterSpacing = 0.5.sp,
        )
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, color: Color = Neo.Dim, small: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .pressable(onClick)
            .clip(shape)
            .border(1.dp, color.copy(alpha = 0.5f), shape)
            .padding(horizontal = if (small) 12.dp else 18.dp, vertical = if (small) 7.dp else 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = color, fontSize = if (small) 12.sp else 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun RoundIconButton(symbol: String, color: Color = Neo.Cyan, size: Dp = 44.dp, onClick: () -> Unit) {
    Box(
        Modifier
            .pressable(onClick)
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GradientText(
    text: String,
    size: TextUnit = 28.sp,
    colors: List<Color> = listOf(Neo.Cyan, Neo.Magenta),
    weight: FontWeight = FontWeight.Black,
    spacing: TextUnit = 2.sp,
) {
    Text(
        text,
        style = TextStyle(
            brush = Brush.horizontalGradient(colors),
            fontSize = size,
            fontWeight = weight,
            letterSpacing = spacing,
        ),
    )
}

@Composable
fun ScreenHeader(title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            GradientText(title, 26.sp)
            Text(subtitle, color = Neo.Dim, fontSize = 13.sp)
        }
        if (action != null) action()
    }
}

@Composable
fun Label(text: String, color: Color = Neo.Dim) {
    Text(text.uppercase(), color = color, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
fun Tag(text: String, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun StatPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(value, color = color, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Neo.Dim, fontSize = 11.sp)
    }
}

@Composable
fun AnimatedNumber(value: Int, suffix: String = "", size: TextUnit = 28.sp, color: Color = Neo.Text) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val v by animateIntAsState(if (shown) value else 0, tween(1200, easing = FastOutSlowInEasing), label = "num")
    Text("%,d".format(v) + suffix, color = color, fontSize = size, fontWeight = FontWeight.Black)
}

// ------------------------------------------------------------------
//  Logo
// ------------------------------------------------------------------

@Composable
fun AscendLogo(modifier: Modifier = Modifier, diameter: Dp = 44.dp) {
    val t = rememberInfiniteTransition(label = "logo")
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "rot")
    val pulse by t.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "pulse")
    Canvas(modifier.size(diameter)) {
        val c = center
        val r = size.minDimension / 2f
        drawCircle(Brush.radialGradient(listOf(Neo.Cyan.copy(alpha = 0.35f * pulse), Color.Transparent), c, r), r, c)
        val hex = Path().apply {
            for (i in 0 until 6) {
                val ang = (PI / 3.0 * i - PI / 2.0).toFloat()
                val x = c.x + r * 0.62f * cos(ang)
                val y = c.y + r * 0.62f * sin(ang)
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(hex, Neo.Cyan.copy(alpha = 0.08f))
        drawPath(
            hex,
            Brush.linearGradient(listOf(Neo.Cyan, Neo.Magenta), Offset.Zero, Offset(size.width, size.height)),
            style = Stroke(r * 0.08f, join = StrokeJoin.Round),
        )
        val ch = Path().apply {
            moveTo(c.x - r * 0.24f, c.y + r * 0.12f)
            lineTo(c.x, c.y - r * 0.14f)
            lineTo(c.x + r * 0.24f, c.y + r * 0.12f)
        }
        drawPath(ch, Neo.Cyan, style = Stroke(r * 0.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val ch2 = Path().apply {
            moveTo(c.x - r * 0.16f, c.y + r * 0.3f)
            lineTo(c.x, c.y + r * 0.13f)
            lineTo(c.x + r * 0.16f, c.y + r * 0.3f)
        }
        drawPath(ch2, Neo.Magenta, style = Stroke(r * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        rotate(rot) {
            drawArc(
                Neo.Magenta.copy(alpha = 0.85f), 0f, 80f, false,
                Offset(c.x - r * 0.9f, c.y - r * 0.9f), Size(r * 1.8f, r * 1.8f),
                style = Stroke(r * 0.05f, cap = StrokeCap.Round),
            )
            drawCircle(Neo.Lime, r * 0.07f, Offset(c.x + r * 0.9f, c.y))
        }
    }
}

// ------------------------------------------------------------------
//  Progress visuals
// ------------------------------------------------------------------

@Composable
fun NeonRing(
    progress: Float,
    modifier: Modifier = Modifier,
    diameter: Dp = 120.dp,
    stroke: Dp = 10.dp,
    colors: List<Color> = listOf(Neo.Cyan, Neo.Magenta),
    content: @Composable BoxScope.() -> Unit = {},
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val p by animateFloatAsState(
        if (shown) progress.coerceIn(0f, 1f) else 0f,
        tween(1400, easing = FastOutSlowInEasing),
        label = "ring",
    )
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val inset = sw * 1.2f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val tl = Offset(inset, inset)
            drawArc(Color.White.copy(alpha = 0.07f), 0f, 360f, false, tl, arcSize, style = Stroke(sw))
            if (p > 0.002f) {
                val brush = Brush.sweepGradient(colors + colors.first())
                rotate(-90f) {
                    drawArc(brush, 0f, 360f * p, false, tl, arcSize, alpha = 0.22f, style = Stroke(sw * 2.4f, cap = StrokeCap.Round))
                    drawArc(brush, 0f, 360f * p, false, tl, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                }
                val ang = (360f * p - 90f) * PI.toFloat() / 180f
                val rad = arcSize.width / 2f
                val dot = Offset(center.x + rad * cos(ang), center.y + rad * sin(ang))
                drawCircle(colors.last().copy(alpha = 0.35f), sw * 1.1f, dot)
                drawCircle(Color.White, sw * 0.38f, dot)
            }
        }
        content()
    }
}

@Composable
fun NeonProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Neo.Cyan,
    color2: Color = Neo.Magenta,
    height: Dp = 8.dp,
) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(1000, easing = FastOutSlowInEasing), label = "bar")
    val t = rememberInfiniteTransition(label = "shimmer")
    val sh by t.animateFloat(-0.3f, 1.3f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "sh")
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.07f))
    ) {
        if (p > 0f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(p)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(color, color2)))
                    .drawWithContent {
                        drawContent()
                        val x = size.width * sh
                        drawRect(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                                startX = x - 60f,
                                endX = x + 60f,
                            )
                        )
                    }
            )
        }
    }
}

@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    color: Color = Neo.Cyan,
    goal: Float? = null,
    height: Dp = 120.dp,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val anim by animateFloatAsState(if (shown) 1f else 0f, tween(1100, easing = FastOutSlowInEasing), label = "bars")
    val max = maxOf(values.maxOrNull() ?: 0f, goal ?: 0f, 1f)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val bw = slot * 0.5f
            values.forEachIndexed { i, v ->
                val bh = size.height * (v / max) * anim
                val x = slot * i + (slot - bw) / 2f
                drawRoundRect(Color.White.copy(alpha = 0.05f), Offset(x, 0f), Size(bw, size.height), CornerRadius(bw / 2f))
                if (bh > 0f) {
                    drawRoundRect(
                        Brush.verticalGradient(listOf(color, color.copy(alpha = 0.25f)), startY = size.height - bh, endY = size.height),
                        Offset(x, size.height - bh),
                        Size(bw, bh),
                        CornerRadius(bw / 2f),
                    )
                }
            }
            if (goal != null && goal > 0f) {
                val y = size.height * (1f - goal / max)
                drawLine(
                    Neo.Lime.copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            labels.forEach { Text(it, Modifier.weight(1f), color = Neo.Dim, fontSize = 10.sp, textAlign = TextAlign.Center) }
        }
    }
}

@Composable
fun Sparkline(values: List<Float>, modifier: Modifier = Modifier, color: Color = Neo.Lime, height: Dp = 70.dp) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val anim by animateFloatAsState(if (shown) 1f else 0f, tween(1300, easing = FastOutSlowInEasing), label = "spark")
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (values.size < 2) return@Canvas
        val mn = values.min()
        val mx = values.max()
        val range = (mx - mn).takeIf { it > 0.0001f } ?: 1f
        val stepX = size.width / (values.size - 1)
        val pts = values.mapIndexed { i, v -> Offset(i * stepX, size.height - ((v - mn) / range) * size.height * 0.8f - size.height * 0.1f) }
        val line = Path().apply { pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        val fill = Path().apply {
            addPath(line)
            lineTo(pts.last().x, size.height)
            lineTo(pts.first().x, size.height)
            close()
        }
        clipRect(right = size.width * anim + 6f) {
            drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent)))
            drawPath(line, color.copy(alpha = 0.3f), style = Stroke(8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(line, color, style = Stroke(3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(Color.White, 5f, pts.last())
        }
    }
}

@Composable
fun HeatStrip(states: List<Boolean?>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(14.dp)) {
        val n = states.size.coerceAtLeast(1)
        val gap = 3.dp.toPx()
        val w = (size.width - gap * (n - 1)) / n
        states.forEachIndexed { i, s ->
            val c = when (s) {
                true -> color
                false -> Neo.Red.copy(alpha = 0.55f)
                null -> Color.White.copy(alpha = 0.06f)
            }
            drawRoundRect(c, Offset(i * (w + gap), 0f), Size(w, size.height), CornerRadius(3.dp.toPx()))
        }
    }
}

/** Liquid orb with animated waves, used for water intake. */
@Composable
fun WaterOrb(fraction: Float, modifier: Modifier = Modifier, diameter: Dp = 150.dp, content: @Composable BoxScope.() -> Unit = {}) {
    val level by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(1200, easing = FastOutSlowInEasing), label = "lvl")
    val t = rememberInfiniteTransition(label = "wave")
    val ph by t.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "ph")
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val circle = Path().apply { addOval(Rect(center, r - 4f)) }
            drawCircle(Brush.radialGradient(listOf(Neo.Cyan.copy(alpha = 0.18f), Color.Transparent), center, r * 1.0f), r, center)
            clipPath(circle) {
                drawRect(Color.White.copy(alpha = 0.03f))
                val baseY = size.height * (1f - level)
                fun wave(amp: Float, shift: Float, col: Color) {
                    val p = Path()
                    p.moveTo(0f, size.height)
                    p.lineTo(0f, baseY)
                    var x = 0f
                    while (x <= size.width) {
                        p.lineTo(x, baseY + amp * sin(x / size.width * 2f * PI.toFloat() * 1.5f + ph + shift))
                        x += 6f
                    }
                    p.lineTo(size.width, size.height)
                    p.close()
                    drawPath(p, col)
                }
                if (level > 0f) {
                    wave(9f, 0f, Neo.Cyan.copy(alpha = 0.35f))
                    wave(7f, 1.9f, Neo.Blue.copy(alpha = 0.6f))
                }
            }
            drawCircle(Brush.sweepGradient(listOf(Neo.Cyan, Neo.Violet, Neo.Cyan)), r - 3f, style = Stroke(3f))
        }
        content()
    }
}

// ------------------------------------------------------------------
//  Inputs & dialogs
// ------------------------------------------------------------------

@Composable
fun NeonField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    number: Boolean = false,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Neo.Cyan,
            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
            focusedLabelColor = Neo.Cyan,
            unfocusedLabelColor = Neo.Dim,
            focusedTextColor = Neo.Text,
            unfocusedTextColor = Neo.Text,
            cursorColor = Neo.Cyan,
        ),
    )
}

@Composable
fun ChipRow(options: List<String>, selected: String?, color: Color = Neo.Cyan, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o -> Chip(o, o == selected, color) { onSelect(o) } }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, color: Color = Neo.Cyan, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) color.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f), label = "chip")
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .pressable(onClick)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (selected) color else Color.White.copy(alpha = 0.1f), shape)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text, color = if (selected) color else Neo.Text, fontSize = 13.sp)
    }
}

@Composable
fun NeonDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String = "Save",
    accent: Color = Neo.Cyan,
    confirmEnabled: Boolean = true,
    onConfirm: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xFF151B3D), Color(0xFF0A0D1F))))
                .border(1.dp, Brush.linearGradient(listOf(accent.copy(alpha = 0.7f), Neo.Magenta.copy(alpha = 0.3f))), shape)
                .drawBehind {
                    drawCircle(
                        Brush.radialGradient(listOf(accent.copy(alpha = 0.15f), Color.Transparent), Offset(size.width, 0f), size.width * 0.7f),
                        size.width * 0.7f,
                        Offset(size.width, 0f),
                    )
                }
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, color = Neo.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            content()
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                GhostButton("Cancel", onClick = onDismiss)
                Spacer(Modifier.width(10.dp))
                NeonButton(confirmText, color = accent, enabled = confirmEnabled, onClick = onConfirm)
            }
        }
    }
}
