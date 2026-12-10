package com.example.miaumate.core.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.miaumate.core.theme.MiauMateTheme

// Ilustrasi vektor sederhana yang digambar dengan Canvas (tanpa aset XML/gambar).

private val Ink = Color(0xFF3B2E25)
private val Blush = Color(0xFFF7A9A0)

/** Wajah kucing bergaya flat. */
@Composable
fun CatIllustration(
    modifier: Modifier = Modifier,
    furColor: Color = Color(0xFFF4A867),
    accentColor: Color = Color(0xFFFFE3C9)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val cx = w / 2f
        val cy = h * 0.56f
        val r = s * 0.36f

        // Telinga
        drawEar(Offset(cx - r * 0.95f, cy - r * 0.35f), Offset(cx - r * 0.75f, cy - r * 1.35f), Offset(cx - r * 0.15f, cy - r * 0.85f), furColor)
        drawEar(Offset(cx + r * 0.95f, cy - r * 0.35f), Offset(cx + r * 0.75f, cy - r * 1.35f), Offset(cx + r * 0.15f, cy - r * 0.85f), furColor)
        drawEar(Offset(cx - r * 0.75f, cy - r * 0.55f), Offset(cx - r * 0.7f, cy - r * 1.1f), Offset(cx - r * 0.35f, cy - r * 0.8f), Blush)
        drawEar(Offset(cx + r * 0.75f, cy - r * 0.55f), Offset(cx + r * 0.7f, cy - r * 1.1f), Offset(cx + r * 0.35f, cy - r * 0.8f), Blush)

        // Kepala
        drawOval(furColor, topLeft = Offset(cx - r * 1.05f, cy - r * 0.95f), size = Size(r * 2.1f, r * 1.9f))
        // Moncong
        drawOval(accentColor, topLeft = Offset(cx - r * 0.5f, cy + r * 0.05f), size = Size(r, r * 0.65f))

        drawFaceDetails(cx, cy, r, whiskers = true)
    }
}

/** Wajah anjing bergaya flat. */
@Composable
fun DogIllustration(
    modifier: Modifier = Modifier,
    furColor: Color = Color(0xFFC9A27E),
    earColor: Color = Color(0xFF8A6447),
    accentColor: Color = Color(0xFFF6E6D3)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val cx = w / 2f
        val cy = h * 0.54f
        val r = s * 0.34f

        // Telinga terkulai
        drawRoundRect(
            earColor,
            topLeft = Offset(cx - r * 1.35f, cy - r * 0.95f),
            size = Size(r * 0.7f, r * 1.55f),
            cornerRadius = CornerRadius(r * 0.35f)
        )
        drawRoundRect(
            earColor,
            topLeft = Offset(cx + r * 0.65f, cy - r * 0.95f),
            size = Size(r * 0.7f, r * 1.55f),
            cornerRadius = CornerRadius(r * 0.35f)
        )
        // Kepala
        drawOval(furColor, topLeft = Offset(cx - r, cy - r * 1.05f), size = Size(r * 2f, r * 2.05f))
        // Bercak mata
        drawOval(earColor.copy(alpha = 0.55f), topLeft = Offset(cx + r * 0.1f, cy - r * 0.6f), size = Size(r * 0.6f, r * 0.55f))
        // Moncong
        drawOval(accentColor, topLeft = Offset(cx - r * 0.58f, cy + r * 0.02f), size = Size(r * 1.16f, r * 0.8f))
        // Lidah
        drawRoundRect(
            Color(0xFFE9787A),
            topLeft = Offset(cx - r * 0.13f, cy + r * 0.52f),
            size = Size(r * 0.26f, r * 0.34f),
            cornerRadius = CornerRadius(r * 0.13f)
        )

        drawFaceDetails(cx, cy, r, whiskers = false)
    }
}

/** Wajah kelinci bergaya flat (telinga panjang tegak). */
@Composable
fun RabbitIllustration(
    modifier: Modifier = Modifier,
    furColor: Color = Color(0xFFFAF4EC),
    shadeColor: Color = Color(0xFFE8DCCD),
    innerEarColor: Color = Blush
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val cx = w / 2f
        val cy = h * 0.64f
        val r = s * 0.3f

        // Telinga panjang, sedikit miring ke luar
        listOf(-1f, 1f).forEach { side ->
            val earCenter = Offset(cx + side * r * 0.45f, cy - r * 1.55f)
            rotate(degrees = side * 12f, pivot = Offset(earCenter.x, cy - r * 0.8f)) {
                drawOval(
                    furColor,
                    topLeft = Offset(earCenter.x - r * 0.27f, earCenter.y - r * 0.85f),
                    size = Size(r * 0.54f, r * 1.75f)
                )
                drawOval(
                    innerEarColor.copy(alpha = 0.85f),
                    topLeft = Offset(earCenter.x - r * 0.13f, earCenter.y - r * 0.6f),
                    size = Size(r * 0.26f, r * 1.3f)
                )
            }
        }
        // Kepala + bayangan lembut agar terlihat di latar terang
        drawOval(shadeColor, topLeft = Offset(cx - r * 1.08f, cy - r * 0.95f), size = Size(r * 2.16f, r * 2f))
        drawOval(furColor, topLeft = Offset(cx - r * 1.02f, cy - r * 0.98f), size = Size(r * 2.04f, r * 1.9f))
        // Moncong
        drawOval(Color.White, topLeft = Offset(cx - r * 0.42f, cy + r * 0.02f), size = Size(r * 0.84f, r * 0.55f))
        // Gigi depan
        drawRoundRect(
            Color.White,
            topLeft = Offset(cx - r * 0.1f, cy + r * 0.3f),
            size = Size(r * 0.2f, r * 0.2f),
            cornerRadius = CornerRadius(r * 0.04f)
        )
        drawLine(shadeColor, Offset(cx, cy + r * 0.3f), Offset(cx, cy + r * 0.5f), r * 0.02f)

        drawFaceDetails(cx, cy, r, whiskers = true)
    }
}

/** Wajah hamster bergaya flat (bulat, pipi tembam, telinga kecil). */
@Composable
fun HamsterIllustration(
    modifier: Modifier = Modifier,
    furColor: Color = Color(0xFFE8A866),
    bellyColor: Color = Color(0xFFFFF1E0),
    earColor: Color = Color(0xFFD08A4E)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val cx = w / 2f
        val cy = h * 0.56f
        val r = s * 0.36f

        // Telinga kecil membulat
        listOf(-1f, 1f).forEach { side ->
            val ear = Offset(cx + side * r * 0.62f, cy - r * 0.78f)
            drawCircle(earColor, radius = r * 0.28f, center = ear)
            drawCircle(Blush, radius = r * 0.16f, center = ear)
        }
        // Kepala bulat agak lebar
        drawOval(furColor, topLeft = Offset(cx - r * 1.1f, cy - r * 0.95f), size = Size(r * 2.2f, r * 1.95f))
        // Bagian wajah & pipi tembam berwarna terang
        drawOval(bellyColor, topLeft = Offset(cx - r * 0.3f, cy - r * 0.55f), size = Size(r * 0.6f, r * 0.9f))
        drawOval(bellyColor, topLeft = Offset(cx - r * 1.0f, cy - r * 0.05f), size = Size(r * 0.95f, r * 0.85f))
        drawOval(bellyColor, topLeft = Offset(cx + r * 0.05f, cy - r * 0.05f), size = Size(r * 0.95f, r * 0.85f))

        drawFaceDetails(cx, cy, r, whiskers = true)
    }
}

/** Ilustrasi cadangan sesuai jenis/ras hewan, dipakai saat foto belum ada atau gagal dimuat. */
@Composable
fun PetIllustration(species: String?, breed: String?, modifier: Modifier = Modifier) {
    fun breedHas(vararg words: String) = words.any { breed?.contains(it, ignoreCase = true) == true }
    when {
        species.equals("Anjing", ignoreCase = true) -> DogIllustration(modifier)
        breedHas("kelinci", "rabbit", "bunny") -> RabbitIllustration(modifier)
        breedHas("hamster") -> HamsterIllustration(modifier)
        else -> CatIllustration(modifier)
    }
}

private fun DrawScope.drawEar(a: Offset, b: Offset, c: Offset, color: Color) {
    val path = Path().apply {
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawFaceDetails(cx: Float, cy: Float, r: Float, whiskers: Boolean) {
    // Mata
    drawCircle(Ink, radius = r * 0.12f, center = Offset(cx - r * 0.42f, cy - r * 0.22f))
    drawCircle(Ink, radius = r * 0.12f, center = Offset(cx + r * 0.42f, cy - r * 0.22f))
    drawCircle(Color.White, radius = r * 0.04f, center = Offset(cx - r * 0.38f, cy - r * 0.27f))
    drawCircle(Color.White, radius = r * 0.04f, center = Offset(cx + r * 0.46f, cy - r * 0.27f))
    // Pipi
    drawCircle(Blush.copy(alpha = 0.7f), radius = r * 0.12f, center = Offset(cx - r * 0.68f, cy + r * 0.12f))
    drawCircle(Blush.copy(alpha = 0.7f), radius = r * 0.12f, center = Offset(cx + r * 0.68f, cy + r * 0.12f))
    // Hidung
    val nose = Path().apply {
        moveTo(cx - r * 0.12f, cy + r * 0.12f)
        lineTo(cx + r * 0.12f, cy + r * 0.12f)
        lineTo(cx, cy + r * 0.26f)
        close()
    }
    drawPath(nose, Ink)
    // Mulut
    val stroke = Stroke(width = r * 0.05f, cap = StrokeCap.Round)
    drawArc(Ink, 0f, 180f, false, Offset(cx - r * 0.2f, cy + r * 0.18f), Size(r * 0.2f, r * 0.16f), style = stroke)
    drawArc(Ink, 0f, 180f, false, Offset(cx, cy + r * 0.18f), Size(r * 0.2f, r * 0.16f), style = stroke)
    if (whiskers) {
        val wStroke = r * 0.025f
        listOf(-0.05f, 0.1f).forEach { dy ->
            drawLine(Ink.copy(alpha = 0.6f), Offset(cx - r * 0.45f, cy + r * (0.2f + dy)), Offset(cx - r * 1.0f, cy + r * (0.1f + dy * 1.6f)), wStroke, StrokeCap.Round)
            drawLine(Ink.copy(alpha = 0.6f), Offset(cx + r * 0.45f, cy + r * (0.2f + dy)), Offset(cx + r * 1.0f, cy + r * (0.1f + dy * 1.6f)), wStroke, StrokeCap.Round)
        }
    }
}

/** Ikon tapak kaki (paw). */
@Composable
fun PawIcon(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height)
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawOval(color, topLeft = Offset(cx - s * 0.26f, cy - s * 0.02f), size = Size(s * 0.52f, s * 0.42f))
        drawOval(color, topLeft = Offset(cx - s * 0.46f, cy - s * 0.2f), size = Size(s * 0.18f, s * 0.24f))
        drawOval(color, topLeft = Offset(cx - s * 0.25f, cy - s * 0.44f), size = Size(s * 0.19f, s * 0.26f))
        drawOval(color, topLeft = Offset(cx + s * 0.06f, cy - s * 0.44f), size = Size(s * 0.19f, s * 0.26f))
        drawOval(color, topLeft = Offset(cx + s * 0.28f, cy - s * 0.2f), size = Size(s * 0.18f, s * 0.24f))
    }
}

/** Logo MiauMate: lingkaran berisi tapak kaki + wordmark. */
@Composable
fun MiauMateLogo(
    modifier: Modifier = Modifier,
    iconSize: Dp = 36.dp,
    showWordmark: Boolean = true
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            PawIcon(modifier = Modifier.size(iconSize * 0.62f), color = MaterialTheme.colorScheme.onPrimary)
        }
        if (showWordmark) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append("Miau") }
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.secondary)) { append("Mate") }
                },
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun IllustrationsPreview() {
    MiauMateTheme {
        Row {
            CatIllustration(Modifier.size(120.dp))
            DogIllustration(Modifier.size(120.dp))
            RabbitIllustration(Modifier.size(120.dp))
            HamsterIllustration(Modifier.size(120.dp))
            MiauMateLogo()
        }
    }
}
