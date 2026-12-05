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

fun DrawScope.drawLivingRoomScene(
    isNight: Boolean,
    nightSkyColor: Color,
) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.56f

    // Subtle warm wall molding & wainscoting
    drawRect(
        color = if (isNight) Color(0xFF1F274B) else Color(0xFFFBE2CD),
        topLeft = Offset(0f, h * 0.43f),
        size = Size(w, floorY - h * 0.43f),
    )
    drawLine(
        color = if (isNight) Color(0xFF2E396A) else Color(0xFFE7C2A4),
        start = Offset(0f, h * 0.43f),
        end = Offset(w, h * 0.43f),
        strokeWidth = 5f,
    )

    // Left sunbeam/moonbeam window with pleated curtains & windowsill cactus
    val winX = w * 0.06f
    val winY = h * 0.14f
    val winW = w * 0.25f
    val winH = h * 0.21f
    drawRoundRect(
        color = if (isNight) Color(0xFF2C3666) else Color(0xFFFFFBF6),
        topLeft = Offset(winX - 7f, winY - 7f),
        size = Size(winW + 14f, winH + 14f),
        cornerRadius = CornerRadius(22f, 22f),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            if (isNight) listOf(Color(0xFF0E1430), Color(0xFF1E2952))
            else listOf(Color(0xFF8FD5F7), Color(0xFFD6F1FF))
        ),
        topLeft = Offset(winX, winY),
        size = Size(winW, winH),
        cornerRadius = CornerRadius(17f, 17f),
    )
    if (isNight) {
        drawCircle(color = Color(0xFFFFE082), radius = 14f, center = Offset(winX + winW * 0.68f, winY + winH * 0.30f))
        drawCircle(color = Color(0xFF131B3C), radius = 12f, center = Offset(winX + winW * 0.63f, winY + winH * 0.27f))
        drawCircle(color = Color(0xFFFFF59D), radius = 3f, center = Offset(winX + winW * 0.28f, winY + winH * 0.28f))
        drawCircle(color = Color(0xFFFFF59D), radius = 2.4f, center = Offset(winX + winW * 0.43f, winY + winH * 0.56f))
    } else {
        drawCircle(color = Color.White.copy(alpha = 0.78f), radius = 16f, center = Offset(winX + winW * 0.36f, winY + winH * 0.36f))
        drawCircle(color = Color.White.copy(alpha = 0.78f), radius = 13f, center = Offset(winX + winW * 0.50f, winY + winH * 0.39f))
    }
    // Window crossbars
    drawLine(
        color = if (isNight) Color(0xFF2C3666) else Color(0xFFFFFBF6),
        start = Offset(winX + winW * 0.5f, winY),
        end = Offset(winX + winW * 0.5f, winY + winH),
        strokeWidth = 5f,
    )
    drawLine(
        color = if (isNight) Color(0xFF2C3666) else Color(0xFFFFFBF6),
        start = Offset(winX, winY + winH * 0.52f),
        end = Offset(winX + winW, winY + winH * 0.52f),
        strokeWidth = 5f,
    )
    // Pleated curtains & curtain rod
    val rodY = winY - 11f
    drawLine(
        color = if (isNight) Color(0xFF7D6551) else Color(0xFF9F704B),
        start = Offset(winX - 18f, rodY),
        end = Offset(winX + winW + 18f, rodY),
        strokeWidth = 5f,
        cap = StrokeCap.Round,
    )
    val curtainBrush = Brush.verticalGradient(
        if (isNight) listOf(Color(0xFF6A4E7A), Color(0xFF473357))
        else listOf(Color(0xFFF6A596), Color(0xFFE07D6C))
    )
    drawRoundRect(brush = curtainBrush, topLeft = Offset(winX - 14f, rodY), size = Size(22f, winH + 26f), cornerRadius = CornerRadius(10f, 10f))
    drawRoundRect(brush = curtainBrush, topLeft = Offset(winX + winW - 8f, rodY), size = Size(22f, winH + 26f), cornerRadius = CornerRadius(10f, 10f))
    // Windowsill + mini cactus
    drawRoundRect(
        color = if (isNight) Color(0xFF39447A) else Color(0xFFEAD4BE),
        topLeft = Offset(winX - 10f, winY + winH + 2f),
        size = Size(winW + 20f, 10f),
        cornerRadius = CornerRadius(5f, 5f),
    )
    drawRoundRect(
        color = Color(0xFFD27756),
        topLeft = Offset(winX + winW * 0.42f, winY + winH - 13f),
        size = Size(20f, 15f),
        cornerRadius = CornerRadius(5f, 5f),
    )
    drawOval(
        color = if (isNight) Color(0xFF3C8A61) else Color(0xFF59B67F),
        topLeft = Offset(winX + winW * 0.44f, winY + winH - 31f),
        size = Size(16f, 22f),
    )

    // Center wall clock + framed art
    val clockCenter = Offset(w * 0.44f, h * 0.21f)
    drawCircle(color = if (isNight) Color(0xFF5D4635) else Color(0xFFB57849), radius = 26f, center = clockCenter)
    drawCircle(color = Color(0xFFFFFBF2), radius = 21f, center = clockCenter)
    drawLine(color = Color(0xFF3A2D28), start = clockCenter, end = clockCenter + Offset(0f, -13f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF3A2D28), start = clockCenter, end = clockCenter + Offset(10f, 5f), strokeWidth = 2.8f, cap = StrokeCap.Round)

    val picX = w * 0.56f
    val picY = h * 0.16f
    val picW = w * 0.19f
    val picH = h * 0.12f
    drawRoundRect(
        color = if (isNight) Color(0xFF5C4332) else Color(0xFFC58B59),
        topLeft = Offset(picX - 6f, picY - 6f),
        size = Size(picW + 12f, picH + 12f),
        cornerRadius = CornerRadius(10f, 10f),
    )
    drawRoundRect(
        color = if (isNight) Color(0xFF2B355C) else Color(0xFFE3F4FD),
        topLeft = Offset(picX, picY),
        size = Size(picW, picH),
        cornerRadius = CornerRadius(6f, 6f),
    )
    val mtnPath = Path().apply {
        moveTo(picX, picY + picH)
        lineTo(picX + picW * 0.36f, picY + picH * 0.35f)
        lineTo(picX + picW * 0.65f, picY + picH * 0.72f)
        lineTo(picX + picW * 0.84f, picY + picH * 0.44f)
        lineTo(picX + picW, picY + picH)
        close()
    }
    drawPath(path = mtnPath, color = if (isNight) Color(0xFF42547D) else Color(0xFF6BB59A))
    drawCircle(
        color = if (isNight) Color(0xFFFFD54F) else Color(0xFFFFB74D),
        radius = 8f,
        center = Offset(picX + picW * 0.74f, picY + picH * 0.28f),
    )

    // Right Wooden Bookcase with colorful books & dragon trophy
    val shelfX = w * 0.79f
    val shelfY = floorY - h * 0.29f
    val shelfW = w * 0.17f
    val shelfH = h * 0.29f
    drawRoundRect(
        brush = Brush.verticalGradient(
            if (isNight) listOf(Color(0xFF4A3528), Color(0xFF32231B))
            else listOf(Color(0xFFB57B4C), Color(0xFF8C5A34))
        ),
        topLeft = Offset(shelfX, shelfY),
        size = Size(shelfW, shelfH),
        cornerRadius = CornerRadius(12f, 12f),
    )
    for (tier in 0..2) {
        val tierY = shelfY + shelfH * (0.08f + tier * 0.30f)
        drawRoundRect(
            color = if (isNight) Color(0xFF241A16) else Color(0xFF6B4226),
            topLeft = Offset(shelfX + 7f, tierY),
            size = Size(shelfW - 14f, shelfH * 0.23f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        if (tier == 0) {
            val colors = listOf(Color(0xFFEF6C57), Color(0xFF56B4E9), Color(0xFFF6C851), Color(0xFF65B88B))
            colors.forEachIndexed { idx, c ->
                drawRoundRect(
                    color = c,
                    topLeft = Offset(shelfX + 12f + idx * (shelfW * 0.18f), tierY + 8f),
                    size = Size(shelfW * 0.14f, shelfH * 0.17f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }
        } else if (tier == 1) {
            // Golden trophy & globe
            drawCircle(color = Color(0xFFFFCA28), radius = 11f, center = Offset(shelfX + shelfW * 0.33f, tierY + shelfH * 0.11f))
            drawRoundRect(color = Color(0xFFFFA000), topLeft = Offset(shelfX + shelfW * 0.26f, tierY + shelfH * 0.15f), size = Size(shelfW * 0.14f, 9f), cornerRadius = CornerRadius(2f, 2f))
            drawCircle(color = Color(0xFF4FC3F7), radius = 12f, center = Offset(shelfX + shelfW * 0.69f, tierY + shelfH * 0.12f))
        }
    }

    // Floor lamp left of sofa with glowing cone
    val lampBaseX = w * 0.14f
    val lampTopY = floorY - h * 0.24f
    drawLine(
        color = if (isNight) Color(0xFF6B5849) else Color(0xFF8C623E),
        start = Offset(lampBaseX, floorY),
        end = Offset(lampBaseX, lampTopY + 14f),
        strokeWidth = 7f,
    )
    drawOval(color = if (isNight) Color(0xFF4B3D34) else Color(0xFF704D30), topLeft = Offset(lampBaseX - 18f, floorY - 6f), size = Size(36f, 11f))
    val glowCone = Path().apply {
        moveTo(lampBaseX - 16f, lampTopY + 20f)
        lineTo(lampBaseX + 16f, lampTopY + 20f)
        lineTo(lampBaseX + 44f, floorY - 4f)
        lineTo(lampBaseX - 44f, floorY - 4f)
        close()
    }
    drawPath(
        path = glowCone,
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFFE082).copy(alpha = if (isNight) 0.34f else 0.18f), Color.Transparent)
        ),
    )
    val shadePath = Path().apply {
        moveTo(lampBaseX - 16f, lampTopY)
        lineTo(lampBaseX + 16f, lampTopY)
        lineTo(lampBaseX + 24f, lampTopY + 24f)
        lineTo(lampBaseX - 24f, lampTopY + 24f)
        close()
    }
    drawPath(path = shadePath, color = if (isNight) Color(0xFFFFE082) else Color(0xFFFFE5B4))

    // Cozy 3D Tufted Sofa in center-left
    val sofaX = w * 0.22f
    val sofaW = w * 0.34f
    val sofaH = h * 0.14f
    val sofaY = floorY - sofaH
    drawOval(color = Color.Black.copy(alpha = 0.14f), topLeft = Offset(sofaX - 6f, floorY - 7f), size = Size(sofaW + 12f, 16f))
    drawRoundRect(
        brush = Brush.verticalGradient(
            if (isNight) listOf(Color(0xFF4D5894), Color(0xFF343E6D))
            else listOf(Color(0xFFEE8A79), Color(0xFFD46A59))
        ),
        topLeft = Offset(sofaX, sofaY),
        size = Size(sofaW, sofaH * 0.72f),
        cornerRadius = CornerRadius(24f, 24f),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            if (isNight) listOf(Color(0xFF5D6BB0), Color(0xFF424E87))
            else listOf(Color(0xFFF6A191), Color(0xFFE07D6D))
        ),
        topLeft = Offset(sofaX - 8f, sofaY + sofaH * 0.36f),
        size = Size(sofaW + 16f, sofaH * 0.56f),
        cornerRadius = CornerRadius(18f, 18f),
    )
    // Throw pillows on sofa
    drawRoundRect(color = Color(0xFFFFD873), topLeft = Offset(sofaX + 14f, sofaY + 14f), size = Size(28f, 26f), cornerRadius = CornerRadius(9f, 9f))
    drawRoundRect(color = Color(0xFF81D4FA), topLeft = Offset(sofaX + sofaW - 44f, sofaY + 14f), size = Size(28f, 26f), cornerRadius = CornerRadius(9f, 9f))

    // Tall Potted Fiddle-leaf Plant right of sofa
    val potX = w * 0.65f
    val potY = floorY - h * 0.14f
    drawOval(color = Color.Black.copy(alpha = 0.14f), topLeft = Offset(potX - 18f, floorY - 6f), size = Size(44f, 14f))
    val plantLeafColor = if (isNight) Color(0xFF3A7B5C) else Color(0xFF56B87A)
    drawOval(color = plantLeafColor, topLeft = Offset(potX - 24f, potY - 22f), size = Size(28f, 44f))
    drawOval(color = plantLeafColor, topLeft = Offset(potX + 4f, potY - 26f), size = Size(28f, 44f))
    drawOval(
        color = if (isNight) Color(0xFF4B9672) else Color(0xFF72CF94),
        topLeft = Offset(potX - 10f, potY - 36f),
        size = Size(26f, 46f),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFE68663), Color(0xFFBC6041))),
        topLeft = Offset(potX - 14f, potY + 8f),
        size = Size(34f, floorY - potY - 8f),
        cornerRadius = CornerRadius(9f, 9f),
    )

    // Wood planks + cozy fringed living rug
    drawWoodFloorAndRug(
        floorY = floorY,
        plankLight = if (isNight) Color(0xFF282D50) else Color(0xFFECC69D),
        plankDark = if (isNight) Color(0xFF1F2442) else Color(0xFFDEB286),
        rugColor = if (isNight) Color(0xFF394775) else Color(0xFFE77F6E),
        rugInner = if (isNight) Color(0xFF4D5D96) else Color(0xFFF6C28B),
        rugYFactor = 0.72f,
    )

    // Small round coffee table on foreground rug edge with tea cup & book
    val tblX = w * 0.17f
    val tblY = floorY + (h - floorY) * 0.18f
    drawOval(color = Color.Black.copy(alpha = 0.16f), topLeft = Offset(tblX - 26f, tblY + 20f), size = Size(68f, 16f))
    drawLine(color = Color(0xFF8A5934), start = Offset(tblX - 12f, tblY + 4f), end = Offset(tblX - 16f, tblY + 26f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF8A5934), start = Offset(tblX + 28f, tblY + 4f), end = Offset(tblX + 32f, tblY + 26f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawOval(
        brush = Brush.verticalGradient(listOf(Color(0xFFD69F6A), Color(0xFFA97141))),
        topLeft = Offset(tblX - 26f, tblY - 12f),
        size = Size(68f, 24f),
    )
    // Open book & teacup
    drawRoundRect(color = Color(0xFFFFF8E8), topLeft = Offset(tblX - 10f, tblY - 8f), size = Size(22f, 12f), cornerRadius = CornerRadius(3f, 3f))
    drawCircle(color = Color(0xFFFF8A65), radius = 6f, center = Offset(tblX + 24f, tblY - 4f))
}

fun DrawScope.drawKitchenScene() {
    val w = size.width
    val h = size.height
    val floorY = h * 0.56f

    // Glossy subway tile backsplash
    val tileTop = h * 0.15f
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFFAF2), Color(0xFFF7EBD9))),
        topLeft = Offset(0f, tileTop),
        size = Size(w, floorY - tileTop),
    )
    for (row in 0..7) {
        val y = tileTop + (floorY - tileTop) * (row / 8f)
        drawLine(color = Color(0xFFE7D6C2), start = Offset(0f, y), end = Offset(w, y), strokeWidth = 2f)
    }

    // Upper hanging wooden kitchen cabinets (center)
    val cabY = h * 0.14f
    val cabH = h * 0.13f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFD18A), Color(0xFFEAB364))),
        topLeft = Offset(w * 0.34f, cabY),
        size = Size(w * 0.34f, cabH),
        cornerRadius = CornerRadius(12f, 12f),
    )
    // Spice jars + hanging copper pans under cabinet
    drawRoundRect(color = Color(0xFFEF7A6B), topLeft = Offset(w * 0.37f, cabY + cabH + 8f), size = Size(14f, 18f), cornerRadius = CornerRadius(4f, 4f))
    drawRoundRect(color = Color(0xFF66BB6A), topLeft = Offset(w * 0.41f, cabY + cabH + 8f), size = Size(14f, 18f), cornerRadius = CornerRadius(4f, 4f))
    drawCircle(color = Color(0xFFD68255), radius = 14f, center = Offset(w * 0.54f, cabY + cabH + 22f))
    drawCircle(color = Color(0xFFE5A477), radius = 10f, center = Offset(w * 0.54f, cabY + cabH + 22f))
    drawCircle(color = Color(0xFFD68255), radius = 11f, center = Offset(w * 0.62f, cabY + cabH + 19f))

    // Sunny kitchen window with herbs (right)
    val kWinX = w * 0.72f
    val kWinY = h * 0.15f
    val kWinW = w * 0.22f
    val kWinH = h * 0.15f
    drawRoundRect(color = Color(0xFFFFFFFF), topLeft = Offset(kWinX - 5f, kWinY - 5f), size = Size(kWinW + 10f, kWinH + 10f), cornerRadius = CornerRadius(14f, 14f))
    drawRoundRect(color = Color(0xFFB3E5FC), topLeft = Offset(kWinX, kWinY), size = Size(kWinW, kWinH), cornerRadius = CornerRadius(10f, 10f))
    drawCircle(color = Color(0xFFFFE082), radius = 12f, center = Offset(kWinX + kWinW * 0.72f, kWinY + kWinH * 0.34f))
    drawRoundRect(color = Color(0xFF66BB6A), topLeft = Offset(kWinX + 12f, kWinY + kWinH - 14f), size = Size(20f, 14f), cornerRadius = CornerRadius(4f, 4f))

    // Left Retro Mint 3D Refrigerator with water dispenser & cute magnets
    val fridgeX = w * 0.04f
    val fridgeY = floorY - h * 0.33f
    val fridgeW = w * 0.25f
    val fridgeH = h * 0.33f
    drawOval(color = Color.Black.copy(alpha = 0.14f), topLeft = Offset(fridgeX + 4f, floorY - 6f), size = Size(fridgeW, 14f))
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF9BE4CE), Color(0xFF72C9AF))),
        topLeft = Offset(fridgeX, fridgeY),
        size = Size(fridgeW, fridgeH),
        cornerRadius = CornerRadius(22f, 22f),
    )
    drawLine(
        color = Color(0xFF53A78E),
        start = Offset(fridgeX + 8f, fridgeY + fridgeH * 0.34f),
        end = Offset(fridgeX + fridgeW - 8f, fridgeY + fridgeH * 0.34f),
        strokeWidth = 4f,
    )
    // Dispenser & magnets
    drawRoundRect(color = Color(0xFF396D5E), topLeft = Offset(fridgeX + fridgeW * 0.22f, fridgeY + fridgeH * 0.42f), size = Size(fridgeW * 0.36f, fridgeH * 0.16f), cornerRadius = CornerRadius(8f, 8f))
    drawCircle(color = Color(0xFFFF7043), radius = 6f, center = Offset(fridgeX + fridgeW * 0.35f, fridgeY + fridgeH * 0.18f))
    drawCircle(color = Color(0xFFFFCA28), radius = 5f, center = Offset(fridgeX + fridgeW * 0.56f, fridgeY + fridgeH * 0.22f))
    // Handles
    drawRoundRect(color = Color(0xFFFDFEFE), topLeft = Offset(fridgeX + fridgeW * 0.80f, fridgeY + fridgeH * 0.12f), size = Size(6f, 26f), cornerRadius = CornerRadius(4f, 4f))
    drawRoundRect(color = Color(0xFFFDFEFE), topLeft = Offset(fridgeX + fridgeW * 0.80f, fridgeY + fridgeH * 0.44f), size = Size(6f, 44f), cornerRadius = CornerRadius(4f, 4f))

    // Kitchen Counter, Stove/Oven & Marble Countertop
    val counterX = w * 0.31f
    val counterW = w * 0.65f
    val counterH = h * 0.18f
    val counterY = floorY - counterH
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFD898), Color(0xFFF3B768))),
        topLeft = Offset(counterX, counterY),
        size = Size(counterW, counterH),
        cornerRadius = CornerRadius(14f, 14f),
    )
    // Marble slab top
    drawRoundRect(
        color = Color(0xFFFFFBF7),
        topLeft = Offset(counterX - 6f, counterY - 12f),
        size = Size(counterW + 12f, 15f),
        cornerRadius = CornerRadius(8f, 8f),
    )
    // Oven range section with glowing orange window
    val ovenX = counterX + counterW * 0.08f
    val ovenW = counterW * 0.30f
    drawRoundRect(color = Color(0xFFF6F6F6), topLeft = Offset(ovenX, counterY + 8f), size = Size(ovenW, counterH - 16f), cornerRadius = CornerRadius(10f, 10f))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFB74D), Color(0xFFE65100))),
        topLeft = Offset(ovenX + 10f, counterY + 24f),
        size = Size(ovenW - 20f, counterH * 0.46f),
        cornerRadius = CornerRadius(8f, 8f),
    )
    // Bubbling soup pot + steaming kettle on stove
    drawRoundRect(color = Color(0xFFEC5A47), topLeft = Offset(ovenX + 10f, counterY - 30f), size = Size(34f, 18f), cornerRadius = CornerRadius(6f, 6f))
    drawOval(color = Color(0xFFFFD54F), topLeft = Offset(ovenX + 12f, counterY - 34f), size = Size(30f, 7f))
    drawCircle(color = Color.White.copy(alpha = 0.72f), radius = 5f, center = Offset(ovenX + 20f, counterY - 46f))
    drawCircle(color = Color.White.copy(alpha = 0.55f), radius = 4f, center = Offset(ovenX + 30f, counterY - 56f))

    // Blender & Toaster + overflowing fruit bowl on countertop
    val blendX = counterX + counterW * 0.47f
    drawRoundRect(color = Color(0xFF4DB6AC), topLeft = Offset(blendX, counterY - 26f), size = Size(22f, 14f), cornerRadius = CornerRadius(5f, 5f))
    drawRoundRect(color = Color(0xFFE0F7FA), topLeft = Offset(blendX + 3f, counterY - 52f), size = Size(16f, 26f), cornerRadius = CornerRadius(4f, 4f))

    val bowlCenter = Offset(counterX + counterW * 0.78f, counterY - 12f)
    drawCircle(color = Color(0xFFEF5350), radius = 10f, center = bowlCenter + Offset(-11f, -12f))
    drawCircle(color = Color(0xFFFFCA28), radius = 10f, center = bowlCenter + Offset(9f, -14f))
    drawCircle(color = Color(0xFF8BC34A), radius = 9f, center = bowlCenter + Offset(-1f, -20f))
    drawArc(
        color = Color(0xFF4DD0E1),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = bowlCenter - Offset(25f, 14f),
        size = Size(50f, 28f),
    )

    // Checkerboard floor + cozy kitchen runner rug
    drawRect(color = Color(0xFFFDF0DF), topLeft = Offset(0f, floorY), size = Size(w, h - floorY))
    val cols = 8
    val tileW = w / cols
    val tileH = (h - floorY) / 6f
    for (r in 0..5) {
        for (c in 0 until cols) {
            if ((r + c) % 2 == 0) {
                drawRect(
                    color = Color(0xFFF6D6BA),
                    topLeft = Offset(c * tileW, floorY + r * tileH),
                    size = Size(tileW + 1f, tileH + 1f),
                )
            }
        }
    }
    drawRoundRect(
        color = Color(0xFFEF8B77).copy(alpha = 0.88f),
        topLeft = Offset(w * 0.16f, floorY + (h - floorY) * 0.24f),
        size = Size(w * 0.68f, (h - floorY) * 0.36f),
        cornerRadius = CornerRadius(24f, 24f),
    )
}

fun DrawScope.drawBathroomScene() {
    val w = size.width
    val h = size.height
    val floorY = h * 0.56f

    // Glossy beveled wall tiles
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFE3FAFD), Color(0xFFC4F0F7))),
        topLeft = Offset(0f, 0f),
        size = Size(w, floorY),
    )
    for (row in 1..6) {
        val y = floorY * (row / 7f)
        drawLine(color = Color.White.copy(alpha = 0.65f), start = Offset(0f, y), end = Offset(w, y), strokeWidth = 2.5f)
    }
    drawRect(color = Color(0xFF7CD5E5), topLeft = Offset(0f, h * 0.36f), size = Size(w, 10f))

    // Left Overhead Chrome Rain Shower & Glass Screen
    val showerX = w * 0.13f
    drawLine(color = Color(0xFF7FA6B5), start = Offset(showerX, h * 0.14f), end = Offset(showerX, h * 0.24f), strokeWidth = 7f, cap = StrokeCap.Round)
    drawRoundRect(color = Color(0xFF90B8C7), topLeft = Offset(showerX - 24f, h * 0.23f), size = Size(48f, 12f), cornerRadius = CornerRadius(6f, 6f))
    drawRoundRect(
        color = Color.White.copy(alpha = 0.32f),
        topLeft = Offset(w * 0.26f, h * 0.16f),
        size = Size(10f, floorY - h * 0.16f),
        cornerRadius = CornerRadius(5f, 5f),
    )

    // 3D Clawfoot Porcelain Bathtub with Bubbles & Rubber Ducky
    val tubX = w * 0.05f
    val tubW = w * 0.42f
    val tubH = h * 0.15f
    val tubY = floorY - tubH
    drawOval(color = Color.Black.copy(alpha = 0.12f), topLeft = Offset(tubX + 8f, floorY - 7f), size = Size(tubW - 12f, 14f))
    // Brass feet
    drawCircle(color = Color(0xFFD4A24E), radius = 8f, center = Offset(tubX + 26f, floorY - 5f))
    drawCircle(color = Color(0xFFD4A24E), radius = 8f, center = Offset(tubX + tubW - 26f, floorY - 5f))
    // Foamy water puff + cute rubber ducky
    for (i in 0..5) {
        drawCircle(
            color = Color.White.copy(alpha = 0.94f),
            radius = 15f + (i % 2) * 5f,
            center = Offset(tubX + 24f + i * (tubW * 0.14f), tubY + 3f),
        )
    }
    // Yellow Rubber Ducky
    val duckX = tubX + tubW * 0.68f
    val duckY = tubY - 12f
    drawOval(color = Color(0xFFFFD54F), topLeft = Offset(duckX - 14f, duckY), size = Size(26f, 18f))
    drawCircle(color = Color(0xFFFFD54F), radius = 10f, center = Offset(duckX + 8f, duckY - 3f))
    drawCircle(color = Color(0xFFFF7043), radius = 4f, center = Offset(duckX + 18f, duckY - 2f))
    // Porcelain Tub Body
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFDDF3F7))),
        topLeft = Offset(tubX, tubY),
        size = Size(tubW, tubH - 4f),
        cornerRadius = CornerRadius(32f, 32f),
    )
    drawRoundRect(color = Color(0xFFB5E7F0), topLeft = Offset(tubX - 6f, tubY - 4f), size = Size(tubW + 12f, 14f), cornerRadius = CornerRadius(9f, 9f))

    // Center-Right Illuminated Round Mirror & Vanity Sink + Towels + Shampoo Bottles
    val sinkCenterX = w * 0.67f
    drawCircle(color = Color(0xFFFFF59D).copy(alpha = 0.6f), radius = 48f, center = Offset(sinkCenterX, h * 0.25f))
    drawCircle(color = Color(0xFF90CAF9), radius = 42f, center = Offset(sinkCenterX, h * 0.25f))
    drawCircle(color = Color(0xFFE1F5FE), radius = 37f, center = Offset(sinkCenterX, h * 0.25f))
    drawLine(color = Color.White.copy(alpha = 0.7f), start = Offset(sinkCenterX - 18f, h * 0.22f), end = Offset(sinkCenterX - 4f, h * 0.28f), strokeWidth = 5f, cap = StrokeCap.Round)

    val vanX = w * 0.53f
    val vanW = w * 0.28f
    val vanH = h * 0.16f
    val vanY = floorY - vanH
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF81D4FA), Color(0xFF4FC3F7))),
        topLeft = Offset(vanX, vanY),
        size = Size(vanW, vanH),
        cornerRadius = CornerRadius(14f, 14f),
    )
    drawRoundRect(color = Color.White, topLeft = Offset(vanX - 6f, vanY - 10f), size = Size(vanW + 12f, 14f), cornerRadius = CornerRadius(8f, 8f))
    // Toothbrush cup + shampoo bottles
    drawRoundRect(color = Color(0xFFFFAB91), topLeft = Offset(vanX + 12f, vanY - 28f), size = Size(14f, 18f), cornerRadius = CornerRadius(4f, 4f))
    drawRoundRect(color = Color(0xFFCE93D8), topLeft = Offset(vanX + vanW - 34f, vanY - 34f), size = Size(13f, 24f), cornerRadius = CornerRadius(4f, 4f))
    drawRoundRect(color = Color(0xFF80CBC4), topLeft = Offset(vanX + vanW - 18f, vanY - 26f), size = Size(11f, 16f), cornerRadius = CornerRadius(4f, 4f))

    // Stacked Fluffy Towels & Towel Rack on Far Right
    val rackX = w * 0.85f
    drawRoundRect(color = Color(0xFFB0BEC5), topLeft = Offset(rackX, h * 0.28f), size = Size(w * 0.11f, 6f), cornerRadius = CornerRadius(3f, 3f))
    drawRoundRect(color = Color(0xFFF48FB1), topLeft = Offset(rackX + 4f, h * 0.28f), size = Size(w * 0.09f, h * 0.10f), cornerRadius = CornerRadius(8f, 8f))
    drawRoundRect(color = Color(0xFF80DEEA), topLeft = Offset(rackX + 2f, floorY - 46f), size = Size(w * 0.11f, 20f), cornerRadius = CornerRadius(8f, 8f))
    drawRoundRect(color = Color(0xFFFFE082), topLeft = Offset(rackX + 5f, floorY - 26f), size = Size(w * 0.10f, 22f), cornerRadius = CornerRadius(8f, 8f))

    // Bathroom floor & fluffy cloud bathmat
    drawRect(color = Color(0xFFBCEFF7), topLeft = Offset(0f, floorY), size = Size(w, h - floorY))
    drawRoundRect(
        color = Color.White.copy(alpha = 0.88f),
        topLeft = Offset(w * 0.16f, floorY + (h - floorY) * 0.18f),
        size = Size(w * 0.68f, (h - floorY) * 0.42f),
        cornerRadius = CornerRadius(38f, 38f),
    )

    // Floating iridescent bubbles
    val bubbles = listOf(
        Offset(w * 0.18f, h * 0.17f) to 13f,
        Offset(w * 0.34f, h * 0.14f) to 10f,
        Offset(w * 0.80f, h * 0.19f) to 14f,
        Offset(w * 0.48f, h * 0.19f) to 8f,
    )
    bubbles.forEach { (center, r) ->
        drawCircle(color = Color.White.copy(alpha = 0.56f), radius = r, center = center)
        drawCircle(color = Color.White.copy(alpha = 0.88f), radius = r, center = center, style = Stroke(2f))
    }
}
