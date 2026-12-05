package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

fun DrawScope.drawGamesRoomScene() {
    val w = size.width
    val h = size.height
    val floorY = h * 0.56f

    // Festive pennant bunting & fairy lights across the wall
    val flagColors = listOf(Color(0xFFFF7043), Color(0xFFFFCA28), Color(0xFF4FC3F7), Color(0xFFAB47BC), Color(0xFF66BB6A))
    drawLine(color = Color(0xFF8D6E63), start = Offset(0f, h * 0.14f), end = Offset(w, h * 0.16f), strokeWidth = 3f)
    for (i in 0..8) {
        val fx = w * (0.04f + i * 0.11f)
        val fy = h * 0.145f
        val flag = Path().apply {
            moveTo(fx, fy)
            lineTo(fx + w * 0.08f, fy)
            lineTo(fx + w * 0.04f, fy + 26f)
            close()
        }
        drawPath(path = flag, color = flagColors[i % flagColors.size])
    }

    // Left: 3D Playground Slide (سرسره جذاب و سه‌بعدی پوچی)
    val slideTowerX = w * 0.05f
    val slideTowerW = w * 0.12f
    val slideH = h * 0.36f
    val slideTopY = floorY - slideH
    // Slide shadow on floor
    drawOval(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = Offset(slideTowerX, floorY - 8f),
        size = Size(w * 0.38f, 18f),
    )
    // Ladder tower posts
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFB74D), Color(0xFFF57C00))),
        topLeft = Offset(slideTowerX, slideTopY),
        size = Size(slideTowerW, slideH),
        cornerRadius = CornerRadius(12f, 12f),
    )
    // Ladder rungs
    for (step in 1..4) {
        val stepY = slideTopY + slideH * (0.20f + step * 0.16f)
        drawLine(
            color = Color(0xFFFFE082),
            start = Offset(slideTowerX + 8f, stepY),
            end = Offset(slideTowerX + slideTowerW - 8f, stepY),
            strokeWidth = 6f,
            cap = StrokeCap.Round,
        )
    }
    // Top safety railing & flag
    drawLine(
        color = Color(0xFFE65100),
        start = Offset(slideTowerX + slideTowerW * 0.5f, slideTopY),
        end = Offset(slideTowerX + slideTowerW * 0.5f, slideTopY - 26f),
        strokeWidth = 4f,
    )
    val flagPath = Path().apply {
        moveTo(slideTowerX + slideTowerW * 0.5f, slideTopY - 26f)
        lineTo(slideTowerX + slideTowerW * 0.5f + 24f, slideTopY - 17f)
        lineTo(slideTowerX + slideTowerW * 0.5f, slideTopY - 8f)
        close()
    }
    drawPath(path = flagPath, color = Color(0xFFE91E63))

    // 3D Swooping Chute (سرسره خمیده و صیقلی)
    val chutePath = Path().apply {
        moveTo(slideTowerX + slideTowerW, slideTopY + 18f)
        cubicTo(
            slideTowerX + slideTowerW + w * 0.08f, slideTopY + slideH * 0.22f,
            slideTowerX + slideTowerW + w * 0.16f, floorY - 32f,
            slideTowerX + slideTowerW + w * 0.25f, floorY,
        )
        lineTo(slideTowerX + slideTowerW + w * 0.25f, floorY + 12f)
        cubicTo(
            slideTowerX + slideTowerW + w * 0.16f, floorY - 16f,
            slideTowerX + slideTowerW + w * 0.08f, slideTopY + slideH * 0.22f + 18f,
            slideTowerX + slideTowerW, slideTopY + 36f,
        )
        close()
    }
    drawPath(
        path = chutePath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF29B6F6), Color(0xFF0288D1), Color(0xFF01579B)),
            start = Offset(slideTowerX + slideTowerW, slideTopY),
            end = Offset(slideTowerX + slideTowerW + w * 0.25f, floorY),
        ),
    )
    // Chute bright yellow safety edge
    val chuteEdge = Path().apply {
        moveTo(slideTowerX + slideTowerW, slideTopY + 16f)
        cubicTo(
            slideTowerX + slideTowerW + w * 0.08f, slideTopY + slideH * 0.22f,
            slideTowerX + slideTowerW + w * 0.16f, floorY - 32f,
            slideTowerX + slideTowerW + w * 0.25f, floorY,
        )
    }
    drawPath(
        path = chuteEdge,
        color = Color(0xFFFFD54F),
        style = Stroke(width = 8f, cap = StrokeCap.Round),
    )
    // Soft landing cushion mat
    drawRoundRect(
        color = Color(0xFFAB47BC),
        topLeft = Offset(slideTowerX + slideTowerW + w * 0.21f, floorY - 4f),
        size = Size(w * 0.09f, 16f),
        cornerRadius = CornerRadius(8f, 8f),
    )

    // Right: 3D Splash Pool (استخر آب، حباب‌ها و حلقه نجات پوچی)
    val poolX = w * 0.54f
    val poolY = floorY - h * 0.02f
    val poolW = w * 0.42f
    val poolH = h * 0.24f
    // Pool outer shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.18f),
        topLeft = Offset(poolX - 6f, poolY + poolH * 0.40f),
        size = Size(poolW + 12f, poolH * 0.65f),
    )
    // Pool thick turquoise ceramic wall
    drawOval(
        brush = Brush.verticalGradient(listOf(Color(0xFF80DEEA), Color(0xFF00838F))),
        topLeft = Offset(poolX, poolY),
        size = Size(poolW, poolH),
    )
    // Inner clear glistening blue water
    val waterW = poolW * 0.88f
    val waterH = poolH * 0.76f
    val waterTopLeft = Offset(poolX + poolW * 0.06f, poolY + poolH * 0.16f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFB2EBF2), Color(0xFF4DD0E1), Color(0xFF0097A7)),
            center = Offset(waterTopLeft.x + waterW * 0.45f, waterTopLeft.y + waterH * 0.40f),
            radius = waterW * 0.70f,
        ),
        topLeft = waterTopLeft,
        size = Size(waterW, waterH),
    )
    // Water shimmering specular highlights
    drawOval(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(waterTopLeft.x + waterW * 0.18f, waterTopLeft.y + waterH * 0.20f),
        size = Size(waterW * 0.38f, waterH * 0.22f),
    )
    // Stepping chrome pool ladder
    val poolLadderX = poolX + poolW * 0.15f
    drawLine(color = Color(0xFFECEFF1), start = Offset(poolLadderX, poolY - 18f), end = Offset(poolLadderX, poolY + 22f), strokeWidth = 4f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFFECEFF1), start = Offset(poolLadderX + 18f, poolY - 18f), end = Offset(poolLadderX + 18f, poolY + 22f), strokeWidth = 4f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFFCFD8DC), start = Offset(poolLadderX, poolY - 8f), end = Offset(poolLadderX + 18f, poolY - 8f), strokeWidth = 4f)
    drawLine(color = Color(0xFFCFD8DC), start = Offset(poolLadderX, poolY + 6f), end = Offset(poolLadderX + 18f, poolY + 6f), strokeWidth = 4f)

    // Floating swim ring (حلقه نجات قرمز و سفید)
    val ringCenter = Offset(poolX + poolW * 0.68f, poolY + poolH * 0.54f)
    val ringR = poolW * 0.14f
    drawCircle(
        color = Color(0xFFEF5350),
        radius = ringR,
        center = ringCenter,
    )
    // White stripe bands
    drawCircle(
        color = Color.White,
        radius = ringR,
        center = ringCenter,
        style = Stroke(width = ringR * 0.35f),
    )
    drawCircle(
        color = Color(0xFFEF5350),
        radius = ringR * 0.90f,
        center = ringCenter,
        style = Stroke(width = ringR * 0.25f),
    )
    // Ring inner hole showing blue water
    drawCircle(
        color = Color(0xFF0097A7),
        radius = ringR * 0.45f,
        center = ringCenter,
    )

    // Floating water bubbles in pool
    val bubbleList = listOf(
        Offset(poolX + poolW * 0.38f, poolY + poolH * 0.44f),
        Offset(poolX + poolW * 0.48f, poolY + poolH * 0.66f),
        Offset(poolX + poolW * 0.82f, poolY + poolH * 0.38f),
    )
    bubbleList.forEach { bp ->
        drawCircle(color = Color.White.copy(alpha = 0.70f), radius = 5f, center = bp)
        drawCircle(color = Color(0xFF80DEEA), radius = 5f, center = bp, style = Stroke(width = 1.5f))
    }

    // Interlocking foam puzzle playmat on center floor
    drawRect(color = Color(0xFFCDEFD1), topLeft = Offset(0f, floorY), size = Size(w * 0.52f, h - floorY))
    val matColors = listOf(Color(0xFFA5D6A7), Color(0xFF81D4FA), Color(0xFFFFE082))
    val matW = w * 0.14f
    val matH = (h - floorY) * 0.26f
    for (i in 0..2) {
        drawRoundRect(
            color = matColors[i],
            topLeft = Offset(w * 0.08f + i * matW, floorY + (h - floorY) * 0.34f),
            size = Size(matW - 4f, matH),
            cornerRadius = CornerRadius(10f, 10f),
        )
    }
}

fun DrawScope.drawBedroomScene(isNight: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.56f

    // Starlight ceiling mobile
    val mobX = w * 0.50f
    drawLine(color = if (isNight) Color(0xFF7B8AC7) else Color(0xFF9C8CE0), start = Offset(mobX, 0f), end = Offset(mobX, h * 0.14f), strokeWidth = 3f)
    drawLine(color = if (isNight) Color(0xFF7B8AC7) else Color(0xFF9C8CE0), start = Offset(mobX - 38f, h * 0.14f), end = Offset(mobX + 38f, h * 0.14f), strokeWidth = 3f)
    drawCircle(color = Color(0xFFFFE082), radius = 8f, center = Offset(mobX - 34f, h * 0.19f))
    drawCircle(color = Color(0xFF80DEEA), radius = 7f, center = Offset(mobX + 34f, h * 0.19f))
    drawCircle(color = Color(0xFFF48FB1), radius = 7f, center = Offset(mobX, h * 0.21f))

    if (isNight) {
        val stars = listOf(
            Offset(w * 0.15f, h * 0.16f),
            Offset(w * 0.30f, h * 0.22f),
            Offset(w * 0.69f, h * 0.17f),
            Offset(w * 0.85f, h * 0.23f),
        )
        stars.forEach { drawCircle(color = Color(0xFFFFF59D), radius = 3.5f, center = it) }
    }

    // Left Wardrobe with Oval Mirror & Potted Fern
    val wardX = w * 0.04f
    val wardW = w * 0.21f
    val wardH = h * 0.31f
    val wardY = floorY - wardH
    drawRoundRect(
        brush = Brush.verticalGradient(
            if (isNight) listOf(Color(0xFF363F73), Color(0xFF232B52))
            else listOf(Color(0xFFCFA5E6), Color(0xFFA778C7))
        ),
        topLeft = Offset(wardX, wardY),
        size = Size(wardW, wardH),
        cornerRadius = CornerRadius(14f, 14f),
    )
    drawOval(
        color = if (isNight) Color(0xFF4B5899) else Color(0xFFE3F4FD),
        topLeft = Offset(wardX + wardW * 0.22f, wardY + 18f),
        size = Size(wardW * 0.56f, wardH * 0.48f),
    )

    // Cozy Canopy / Tufted Bed (center-right)
    val bedX = w * 0.30f
    val bedW = w * 0.44f
    val bedH = h * 0.19f
    val bedY = floorY - bedH
    drawOval(color = Color.Black.copy(alpha = 0.15f), topLeft = Offset(bedX - 4f, floorY - 6f), size = Size(bedW + 8f, 14f))
    drawRoundRect(
        color = if (isNight) Color(0xFF2F3B72) else Color(0xFF9F7CE0),
        topLeft = Offset(bedX, bedY),
        size = Size(bedW, bedH),
        cornerRadius = CornerRadius(24f, 24f),
    )
    // Fluffy Cloud Pillows
    drawRoundRect(
        color = if (isNight) Color(0xFFB3BCEB) else Color.White,
        topLeft = Offset(bedX + 18f, bedY + 18f),
        size = Size(bedW * 0.36f, bedH * 0.34f),
        cornerRadius = CornerRadius(14f, 14f),
    )
    drawRoundRect(
        color = if (isNight) Color(0xFFB3BCEB) else Color.White,
        topLeft = Offset(bedX + bedW * 0.52f, bedY + 18f),
        size = Size(bedW * 0.36f, bedH * 0.34f),
        cornerRadius = CornerRadius(14f, 14f),
    )
    // Patchwork Star Quilt
    drawRoundRect(
        brush = Brush.verticalGradient(
            if (isNight) listOf(Color(0xFF3E4C8A), Color(0xFF283363))
            else listOf(Color(0xFFF6AEC6), Color(0xFFE582A4))
        ),
        topLeft = Offset(bedX + 10f, bedY + bedH * 0.42f),
        size = Size(bedW - 20f, bedH * 0.56f),
        cornerRadius = CornerRadius(18f, 18f),
    )

    // Nightstand + Alarm Clock + Shaded Lamp (far right)
    val standX = w * 0.78f
    val standW = w * 0.18f
    val standY = floorY - h * 0.13f
    drawRoundRect(
        color = if (isNight) Color(0xFF30396B) else Color(0xFFC59B76),
        topLeft = Offset(standX, standY),
        size = Size(standW, h * 0.13f),
        cornerRadius = CornerRadius(10f, 10f),
    )
    // Alarm clock
    drawCircle(color = Color(0xFF80DEEA), radius = 11f, center = Offset(standX + standW * 0.28f, standY - 10f))
    drawCircle(color = Color.White, radius = 8f, center = Offset(standX + standW * 0.28f, standY - 10f))
    // Bedside lamp
    val lampX = standX + standW * 0.70f
    drawRoundRect(color = Color(0xFF9C724D), topLeft = Offset(lampX - 4f, standY - 22f), size = Size(8f, 22f), cornerRadius = CornerRadius(3f, 3f))
    val shadeColor = if (isNight) Color(0xFF424E87) else Color(0xFFFFD54F)
    drawRoundRect(color = shadeColor, topLeft = Offset(lampX - 18f, standY - 46f), size = Size(36f, 24f), cornerRadius = CornerRadius(10f, 10f))
    if (!isNight) {
        drawCircle(color = Color(0xFFFFF59D).copy(alpha = 0.36f), radius = 46f, center = Offset(lampX, standY - 32f))
    }

    drawWoodFloorAndRug(
        floorY = floorY,
        plankLight = if (isNight) Color(0xFF1F274D) else Color(0xFFDAD1F2),
        plankDark = if (isNight) Color(0xFF181F3F) else Color(0xFFC8BCE7),
        rugColor = if (isNight) Color(0xFF364178) else Color(0xFFA28BD8),
        rugInner = if (isNight) Color(0xFF4C5A9E) else Color(0xFFD3C3F5),
        rugYFactor = 0.74f,
    )
}

fun DrawScope.drawShopScene() {
    val w = size.width
    val h = size.height
    val floorY = h * 0.56f

    // Boutique striped awning at top
    val awningH = h * 0.18f
    val stripes = 8
    val stripeW = w / stripes
    for (i in 0 until stripes) {
        drawRoundRect(
            color = if (i % 2 == 0) Color(0xFFAB47BC) else Color(0xFFFFF9FD),
            topLeft = Offset(i * stripeW, h * 0.11f),
            size = Size(stripeW + 2f, awningH * 0.48f),
            cornerRadius = CornerRadius(12f, 12f),
        )
    }

    // Left Boutique Glass Display Cabinet with Crowns, Hats & Capes
    val cabX = w * 0.05f
    val cabW = w * 0.36f
    val cabH = h * 0.25f
    val cabY = floorY - cabH
    drawRoundRect(color = Color(0xFFCE93D8), topLeft = Offset(cabX, cabY), size = Size(cabW, cabH), cornerRadius = CornerRadius(14f, 14f))
    drawRoundRect(color = Color(0xFFFCE4EC), topLeft = Offset(cabX + 8f, cabY + 8f), size = Size(cabW - 16f, cabH - 16f), cornerRadius = CornerRadius(10f, 10f))
    drawLine(color = Color(0xFFBA68C8), start = Offset(cabX + 8f, cabY + cabH * 0.5f), end = Offset(cabX + cabW - 8f, cabY + cabH * 0.5f), strokeWidth = 5f)
    // Crown, wizard hat, bowties, potion bottles
    drawCircle(color = Color(0xFFFFCA28), radius = 14f, center = Offset(cabX + cabW * 0.28f, cabY + cabH * 0.27f))
    drawCircle(color = Color(0xFF7E57C2), radius = 14f, center = Offset(cabX + cabW * 0.70f, cabY + cabH * 0.27f))
    drawRoundRect(color = Color(0xFFEC407A), topLeft = Offset(cabX + cabW * 0.18f, cabY + cabH * 0.62f), size = Size(24f, 24f), cornerRadius = CornerRadius(6f, 6f))
    drawRoundRect(color = Color(0xFF26C6DA), topLeft = Offset(cabX + cabW * 0.56f, cabY + cabH * 0.60f), size = Size(24f, 26f), cornerRadius = CornerRadius(6f, 6f))

    // Right Boutique Cashier & Snack Showcase Counter
    val shopX = w * 0.50f
    val shopW = w * 0.45f
    val shopH = h * 0.17f
    val shopY = floorY - shopH
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFBA68C8), Color(0xFF8E24AA))),
        topLeft = Offset(shopX, shopY),
        size = Size(shopW, shopH),
        cornerRadius = CornerRadius(14f, 14f),
    )
    drawRoundRect(color = Color(0xFFFFF8E1), topLeft = Offset(shopX - 6f, shopY - 12f), size = Size(shopW + 12f, 14f), cornerRadius = CornerRadius(7f, 7f))
    // Strawberry cake dome + ribbon gift box
    drawCircle(color = Color(0xFFF48FB1), radius = 15f, center = Offset(shopX + shopW * 0.28f, shopY - 22f))
    drawCircle(color = Color.White.copy(alpha = 0.45f), radius = 20f, center = Offset(shopX + shopW * 0.28f, shopY - 24f), style = Stroke(2.5f))
    drawRoundRect(color = Color(0xFFFFD54F), topLeft = Offset(shopX + shopW * 0.60f, shopY - 34f), size = Size(26f, 22f), cornerRadius = CornerRadius(5f, 5f))
    drawLine(color = Color(0xFFEC407A), start = Offset(shopX + shopW * 0.60f + 13f, shopY - 34f), end = Offset(shopX + shopW * 0.60f + 13f, shopY - 12f), strokeWidth = 4f)

    drawWoodFloorAndRug(
        floorY = floorY,
        plankLight = Color(0xFFEBD2F2),
        plankDark = Color(0xFFDEC0E8),
        rugColor = Color(0xFFBA68C8),
        rugInner = Color(0xFFF8BBD0),
        rugYFactor = 0.72f,
    )
}

fun DrawScope.drawWoodFloorAndRug(
    floorY: Float,
    plankLight: Color,
    plankDark: Color,
    rugColor: Color,
    rugInner: Color,
    rugYFactor: Float,
) {
    val w = size.width
    val h = size.height
    drawRect(color = plankLight, topLeft = Offset(0f, floorY), size = Size(w, h - floorY))
    val plankCount = 5
    val plankH = (h - floorY) / plankCount
    for (i in 0 until plankCount) {
        if (i % 2 == 1) {
            drawRect(
                color = plankDark.copy(alpha = 0.52f),
                topLeft = Offset(0f, floorY + i * plankH),
                size = Size(w, plankH),
            )
        }
        drawLine(
            color = plankDark,
            start = Offset(0f, floorY + i * plankH),
            end = Offset(w, floorY + i * plankH),
            strokeWidth = 2f,
        )
    }

    // Center Plush Rug with perspective ellipse & inner border
    val rugW = w * 0.74f
    val rugH = (h - floorY) * 0.44f
    val rugTop = floorY + (h - floorY) * (rugYFactor - 0.56f).coerceIn(0.14f, 0.30f)
    val rugLeft = (w - rugW) / 2f
    drawOval(
        color = rugColor,
        topLeft = Offset(rugLeft, rugTop),
        size = Size(rugW, rugH),
    )
    drawOval(
        color = rugInner.copy(alpha = 0.52f),
        topLeft = Offset(rugLeft + 24f, rugTop + 14f),
        size = Size(rugW - 48f, rugH - 28f),
        style = Stroke(width = 7f),
    )
}
