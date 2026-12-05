package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.PetMood
import com.example.model.PetReaction
import com.example.model.PetSkin
import kotlin.math.abs
import kotlin.math.sin

internal fun DrawScope.drawPetFeet3D(
    center: Offset,
    petRadius: Float,
    skin: PetSkin,
    pose: PetPose,
) {
    val footW = petRadius * 0.34f
    val footH = petRadius * 0.18f
    val footColor = Color(0xFFFF9800)
    val footShadow = Color(0xFFE65100)
    val leftFootCenter = Offset(
        x = center.x - petRadius * 0.24f + petRadius * pose.leftFootStrideX,
        y = center.y + petRadius * 0.82f - petRadius * pose.leftFootLift,
    )
    val rightFootCenter = Offset(
        x = center.x + petRadius * 0.24f + petRadius * pose.rightFootStrideX,
        y = center.y + petRadius * 0.82f - petRadius * pose.rightFootLift,
    )

    // Left cute baby chick foot (3 rounded toes)
    rotate(degrees = pose.leftFootTiltDeg, pivot = leftFootCenter) {
        for (i in -1..1) {
            val toeX = leftFootCenter.x + i * petRadius * 0.075f
            val toeY = leftFootCenter.y + footH * 0.18f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFB74D), footColor, footShadow),
                    center = Offset(toeX, toeY),
                    radius = footW * 0.45f,
                ),
                topLeft = Offset(toeX - footW * 0.15f, toeY - footH * 0.30f),
                size = Size(footW * 0.30f, footH * 0.70f),
            )
            drawOval(
                color = footShadow,
                topLeft = Offset(toeX - footW * 0.15f, toeY - footH * 0.30f),
                size = Size(footW * 0.30f, footH * 0.70f),
                style = Stroke(width = petRadius * 0.020f),
            )
            // Tiny cute rounded claw tip
            drawCircle(color = Color(0xFFFFF8E1), radius = petRadius * 0.024f, center = Offset(toeX, toeY + footH * 0.35f))
        }
        // Foot ankle pad
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFB74D), footColor)),
            radius = petRadius * 0.065f,
            center = leftFootCenter,
        )
    }

    // Right cute baby chick foot
    rotate(degrees = pose.rightFootTiltDeg, pivot = rightFootCenter) {
        for (i in -1..1) {
            val toeX = rightFootCenter.x + i * petRadius * 0.075f
            val toeY = rightFootCenter.y + footH * 0.18f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFB74D), footColor, footShadow),
                    center = Offset(toeX, toeY),
                    radius = footW * 0.45f,
                ),
                topLeft = Offset(toeX - footW * 0.15f, toeY - footH * 0.30f),
                size = Size(footW * 0.30f, footH * 0.70f),
            )
            drawOval(
                color = footShadow,
                topLeft = Offset(toeX - footW * 0.15f, toeY - footH * 0.30f),
                size = Size(footW * 0.30f, footH * 0.70f),
                style = Stroke(width = petRadius * 0.020f),
            )
            drawCircle(color = Color(0xFFFFF8E1), radius = petRadius * 0.024f, center = Offset(toeX, toeY + footH * 0.35f))
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFB74D), footColor)),
            radius = petRadius * 0.065f,
            center = rightFootCenter,
        )
    }
}

internal fun DrawScope.drawPetArms3D(
    center: Offset,
    petRadius: Float,
    skin: PetSkin,
    pose: PetPose,
) {
    val armW = petRadius * 0.36f
    val armH = petRadius * 0.24f
    val leftShoulder = Offset(center.x - petRadius * (0.50f - pose.armReachInward), center.y + petRadius * 0.32f)
    val rightShoulder = Offset(center.x + petRadius * (0.50f - pose.armReachInward), center.y + petRadius * 0.32f)

    // Left Fluffy Wing-Paw
    rotate(degrees = pose.leftArmDeg, pivot = leftShoulder) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(skin.highlightColor, skin.bodyColor, skin.shadowColor),
                center = Offset(leftShoulder.x - armW * 0.25f, leftShoulder.y - armH * 0.15f),
                radius = armW * 0.95f,
            ),
            topLeft = Offset(leftShoulder.x - armW * 0.75f, leftShoulder.y - armH / 2f),
            size = Size(armW, armH),
        )
        drawOval(
            color = skin.shadowColor.copy(alpha = 0.65f),
            topLeft = Offset(leftShoulder.x - armW * 0.75f, leftShoulder.y - armH / 2f),
            size = Size(armW, armH),
            style = Stroke(width = petRadius * 0.024f),
        )
        // Soft feather tip curves
        drawArc(
            color = Color.White.copy(alpha = 0.50f),
            startAngle = 140f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(leftShoulder.x - armW * 0.65f, leftShoulder.y - armH * 0.25f),
            size = Size(armW * 0.45f, armH * 0.50f),
            style = Stroke(width = petRadius * 0.018f, cap = StrokeCap.Round),
        )
    }

    // Right Fluffy Wing-Paw
    rotate(degrees = pose.rightArmDeg, pivot = rightShoulder) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(skin.highlightColor, skin.bodyColor, skin.shadowColor),
                center = Offset(rightShoulder.x + armW * 0.25f, rightShoulder.y - armH * 0.15f),
                radius = armW * 0.95f,
            ),
            topLeft = Offset(rightShoulder.x - armW * 0.25f, rightShoulder.y - armH / 2f),
            size = Size(armW, armH),
        )
        drawOval(
            color = skin.shadowColor.copy(alpha = 0.65f),
            topLeft = Offset(rightShoulder.x - armW * 0.25f, rightShoulder.y - armH / 2f),
            size = Size(armW, armH),
            style = Stroke(width = petRadius * 0.024f),
        )
        drawArc(
            color = Color.White.copy(alpha = 0.50f),
            startAngle = 260f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(rightShoulder.x + armW * 0.15f, rightShoulder.y - armH * 0.25f),
            size = Size(armW * 0.45f, armH * 0.50f),
            style = Stroke(width = petRadius * 0.018f, cap = StrokeCap.Round),
        )
    }
}

internal fun DrawScope.drawDragonSnoutDetails(
    center: Offset,
    petRadius: Float,
    outlineColor: Color,
) {
    // Adorable 3D Glossy Baby Chick Beak (نوک کیوت و نارنجی جوجه)
    val beakCenterY = center.y - petRadius * 0.14f
    val beakW = petRadius * 0.28f
    val beakH = petRadius * 0.18f

    // Beak soft drop shadow
    drawOval(
        color = Color(0xFFB25000).copy(alpha = 0.35f),
        topLeft = Offset(center.x - beakW * 0.45f, beakCenterY + beakH * 0.25f),
        size = Size(beakW * 0.90f, beakH * 0.40f),
    )

    // Upper 3D curved beak
    val beakPath = Path().apply {
        moveTo(center.x - beakW / 2f, beakCenterY)
        quadraticTo(center.x, beakCenterY - beakH * 0.25f, center.x + beakW / 2f, beakCenterY)
        quadraticTo(center.x + beakW * 0.25f, beakCenterY + beakH * 0.65f, center.x, beakCenterY + beakH)
        quadraticTo(center.x - beakW * 0.25f, beakCenterY + beakH * 0.65f, center.x - beakW / 2f, beakCenterY)
        close()
    }
    drawPath(
        path = beakPath,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD54F), Color(0xFFFF9800), Color(0xFFE65100)),
            center = Offset(center.x - beakW * 0.12f, beakCenterY + beakH * 0.20f),
            radius = beakW * 0.70f,
        ),
    )
    drawPath(
        path = beakPath,
        color = Color(0xFFBF360C).copy(alpha = 0.85f),
        style = Stroke(width = petRadius * 0.024f, join = StrokeJoin.Round),
    )

    // Upper beak 3D specular shine
    drawOval(
        color = Color.White.copy(alpha = 0.65f),
        topLeft = Offset(center.x - beakW * 0.25f, beakCenterY + beakH * 0.05f),
        size = Size(beakW * 0.40f, beakH * 0.32f),
    )

    // Tiny cute nostrils on upper beak base
    drawCircle(
        color = Color(0xFFBF360C).copy(alpha = 0.70f),
        radius = petRadius * 0.016f,
        center = Offset(center.x - beakW * 0.16f, beakCenterY + beakH * 0.08f),
    )
    drawCircle(
        color = Color(0xFFBF360C).copy(alpha = 0.70f),
        radius = petRadius * 0.016f,
        center = Offset(center.x + beakW * 0.16f, beakCenterY + beakH * 0.08f),
    )
}

internal fun DrawScope.drawPetEye(
    center: Offset,
    radius: Float,
    isLeftEye: Boolean,
    isSleeping: Boolean,
    isHappySquint: Boolean,
    isAngryCrying: Boolean = false,
    isBlink: Boolean,
    isSad: Boolean,
    isHungry: Boolean,
    isTired: Boolean,
    isDirty: Boolean,
    isExcited: Boolean,
    moodWave: Float,
    gaze: Offset,
    outlineColor: Color,
) {
    if (isSleeping || isBlink) {
        // Natural 3D organic eyelid with crease fold and soft lash
        val creaseY = center.y - radius * 0.38f
        val lashY = center.y + radius * 0.12f
        val archPath = Path().apply {
            moveTo(center.x - radius * 0.90f, lashY)
            quadraticTo(center.x, lashY + radius * 0.46f, center.x + radius * 0.90f, lashY)
        }
        // Eyelid crease line
        val creasePath = Path().apply {
            moveTo(center.x - radius * 0.68f, creaseY)
            quadraticTo(center.x, creaseY - radius * 0.18f, center.x + radius * 0.68f, creaseY)
        }
        drawPath(
            path = creasePath,
            color = outlineColor.copy(alpha = 0.45f),
            style = Stroke(width = radius * 0.11f, cap = StrokeCap.Round),
        )
        // Main lush eyelid lash curve
        drawPath(
            path = archPath,
            color = outlineColor,
            style = Stroke(width = radius * 0.22f, cap = StrokeCap.Round),
        )
        // Winged cute lash tip
        val lashDir = if (isLeftEye) -1f else 1f
        val outerX = if (isLeftEye) center.x - radius * 0.88f else center.x + radius * 0.88f
        drawLine(
            color = outlineColor,
            start = Offset(outerX, lashY),
            end = Offset(outerX + lashDir * radius * 0.28f, lashY - radius * 0.16f),
            strokeWidth = radius * 0.16f,
            cap = StrokeCap.Round,
        )
        return
    }

    if (isHappySquint) {
        // Joyful laughing squint with curved eyes, eyelashes & sparkle stars
        val happyPath = Path().apply {
            moveTo(center.x - radius * 0.90f, center.y + radius * 0.20f)
            quadraticTo(center.x, center.y - radius * 0.78f, center.x + radius * 0.90f, center.y + radius * 0.20f)
        }
        drawPath(
            path = happyPath,
            color = outlineColor,
            style = Stroke(width = radius * 0.24f, cap = StrokeCap.Round),
        )
        val lashX = if (isLeftEye) center.x - radius * 0.88f else center.x + radius * 0.88f
        val lashDir = if (isLeftEye) -1f else 1f
        drawLine(
            color = outlineColor,
            start = Offset(lashX, center.y + radius * 0.16f),
            end = Offset(lashX + lashDir * radius * 0.26f, center.y - radius * 0.10f),
            strokeWidth = radius * 0.16f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = outlineColor,
            start = Offset(lashX + lashDir * radius * 0.12f, center.y + radius * 0.24f),
            end = Offset(lashX + lashDir * radius * 0.34f, center.y + radius * 0.08f),
            strokeWidth = radius * 0.13f,
            cap = StrokeCap.Round,
        )
        // Little laughing sparkle star near eye
        val starX = center.x + lashDir * radius * 1.15f
        val starY = center.y - radius * 0.40f
        drawLine(
            color = Color(0xFFFFD54F),
            start = Offset(starX - radius * 0.18f, starY),
            end = Offset(starX + radius * 0.18f, starY),
            strokeWidth = radius * 0.10f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color(0xFFFFD54F),
            start = Offset(starX, starY - radius * 0.18f),
            end = Offset(starX, starY + radius * 0.18f),
            strokeWidth = radius * 0.10f,
            cap = StrokeCap.Round,
        )
        return
    }

    // 3D glossy eye sclera
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White, Color(0xFFF3F6FA)),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(
        color = outlineColor,
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.13f),
    )

    // Soft organic upper eyelid crease when eye is open
    val openCreasePath = Path().apply {
        moveTo(center.x - radius * 0.72f, center.y - radius * 1.08f)
        quadraticTo(center.x, center.y - radius * 1.28f, center.x + radius * 0.72f, center.y - radius * 1.08f)
    }
    drawPath(
        path = openCreasePath,
        color = outlineColor.copy(alpha = 0.32f),
        style = Stroke(width = radius * 0.10f, cap = StrokeCap.Round),
    )

    val pupilScale = if (isExcited || isSad || isHungry || isAngryCrying) 1.09f else 1f
    val pupilCenter = Offset(
        x = center.x + (gaze.x * radius * 0.25f),
        y = center.y + (gaze.y * radius * 0.25f),
    )
    drawCircle(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF153D77), Color(0xFF2874CE), Color(0xFF64B5F6))
        ),
        radius = radius * 0.65f * pupilScale,
        center = pupilCenter,
    )
    drawCircle(color = Color(0xFF0E1322), radius = radius * 0.37f * pupilScale, center = pupilCenter)
    drawOval(
        color = Color(0xFF81D4FA).copy(alpha = 0.65f),
        topLeft = Offset(pupilCenter.x - radius * 0.28f, pupilCenter.y + radius * 0.24f),
        size = Size(radius * 0.56f, radius * 0.20f),
    )
    drawCircle(
        color = Color.White,
        radius = radius * if (isExcited) 0.27f else 0.22f,
        center = Offset(pupilCenter.x - radius * 0.20f, pupilCenter.y - radius * 0.22f),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = radius * 0.11f,
        center = Offset(pupilCenter.x + radius * 0.20f, pupilCenter.y + radius * 0.18f),
    )

    if (isTired) {
        val droopFactor = 1.45f + 0.35f * moodWave
        drawArc(
            color = Color(0xFF5D4037).copy(alpha = 0.36f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * droopFactor),
        )
        drawLine(
            color = outlineColor,
            start = Offset(center.x - radius * 0.92f, center.y - radius * (0.18f - 0.12f * moodWave)),
            end = Offset(center.x + radius * 0.92f, center.y - radius * (0.18f - 0.12f * moodWave)),
            strokeWidth = radius * 0.15f,
            cap = StrokeCap.Round,
        )
    }

    if (isAngryCrying) {
        // Sharp angry slanted furrowed eyebrows
        val innerBrowY = center.y - radius * 0.96f
        val outerBrowY = center.y - radius * 1.42f
        val browStartX = if (isLeftEye) center.x - radius * 0.78f else center.x - radius * 0.50f
        val browEndX = if (isLeftEye) center.x + radius * 0.50f else center.x + radius * 0.78f
        val startY = if (isLeftEye) outerBrowY else innerBrowY
        val endY = if (isLeftEye) innerBrowY else outerBrowY

        drawLine(
            color = outlineColor,
            start = Offset(browStartX, startY),
            end = Offset(browEndX, endY),
            strokeWidth = radius * 0.24f,
            cap = StrokeCap.Round,
        )

        // Steaming anger veins icon near forehead
        if (!isLeftEye) {
            val angerX = center.x + radius * 0.85f
            val angerY = center.y - radius * 1.55f
            drawLine(
                color = Color(0xFFE53935),
                start = Offset(angerX - radius * 0.20f, angerY),
                end = Offset(angerX + radius * 0.20f, angerY),
                strokeWidth = radius * 0.14f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFFE53935),
                start = Offset(angerX, angerY - radius * 0.20f),
                end = Offset(angerX, angerY + radius * 0.20f),
                strokeWidth = radius * 0.14f,
                cap = StrokeCap.Round,
            )
        }

        // Streaming anime tear waterfall drops
        val tearX = if (isLeftEye) center.x - radius * 0.35f else center.x + radius * 0.35f
        val tearW = radius * 0.30f
        val tearH = radius * (0.75f + 0.20f * abs(sin(moodWave * 4f)))
        drawOval(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFE1F5FE), Color(0xFF4FC3F7), Color(0xFF0288D1))
            ),
            topLeft = Offset(tearX - tearW / 2f, center.y + radius * 0.58f),
            size = Size(tearW, tearH),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = radius * 0.12f,
            center = Offset(tearX - radius * 0.04f, center.y + radius * 0.75f),
        )
        return
    }

    when {
        isSad || isHungry -> {
            val innerY = center.y - radius * (1.22f + 0.08f * moodWave)
            val outerY = center.y - radius * 0.94f
            drawLine(
                color = outlineColor,
                start = Offset(center.x - radius * 0.70f, if (isLeftEye) outerY else innerY),
                end = Offset(center.x + radius * 0.70f, if (isLeftEye) innerY else outerY),
                strokeWidth = radius * 0.17f,
                cap = StrokeCap.Round,
            )
            if (isSad) {
                val tearX = if (isLeftEye) center.x - radius * 0.76f else center.x + radius * 0.76f
                val tearR = radius * (0.17f + 0.05f * moodWave)
                drawCircle(
                    color = Color(0xFF4FC3F7).copy(alpha = 0.85f),
                    radius = tearR,
                    center = Offset(tearX, center.y + radius * (0.64f + 0.12f * moodWave)),
                )
            }
        }
        isDirty -> {
            val innerY = center.y - radius * 0.95f
            val outerY = center.y - radius * (1.18f + 0.08f * moodWave)
            drawLine(
                color = outlineColor,
                start = Offset(center.x - radius * 0.70f, if (isLeftEye) outerY else innerY),
                end = Offset(center.x + radius * 0.70f, if (isLeftEye) innerY else outerY),
                strokeWidth = radius * 0.17f,
                cap = StrokeCap.Round,
            )
        }
        isExcited -> {
            val lift = moodWave * 0.12f
            val browArc = Path().apply {
                moveTo(center.x - radius * 0.64f, center.y - radius * (1.12f + lift))
                quadraticTo(center.x, center.y - radius * (1.42f + lift), center.x + radius * 0.64f, center.y - radius * (1.12f + lift))
            }
            drawPath(
                path = browArc,
                color = outlineColor,
                style = Stroke(width = radius * 0.15f, cap = StrokeCap.Round),
            )
        }
    }
}

internal fun DrawScope.drawPetMouth(
    center: Offset,
    petRadius: Float,
    reaction: PetReaction,
    mood: PetMood,
    isSleeping: Boolean,
    isPressed: Boolean,
    chewPhase: Float,
    talkBounce: Float,
    reactionPhase: Float,
    moodWave: Float,
) {
    val mouthColor = Color(0xFF3A1D16)
    val tongueColor = Color(0xFFFF6B81)

    when {
        isSleeping -> {
            val breathR = petRadius * (0.044f + 0.016f * abs(sin(reactionPhase)))
            drawCircle(color = mouthColor, radius = breathR, center = center)
        }
        reaction is PetReaction.AngryCrying -> {
            // Trembling wailing crying mouth with quivering lower lip & tiny dragon baby fangs
            val quiver = sin(reactionPhase * 16f) * petRadius * 0.025f
            val openH = petRadius * 0.22f
            val mouthW = petRadius * 0.20f
            val cryPath = Path().apply {
                moveTo(center.x - mouthW, center.y + petRadius * 0.08f + quiver)
                quadraticTo(center.x, center.y - petRadius * 0.10f, center.x + mouthW, center.y + petRadius * 0.08f - quiver)
                quadraticTo(center.x, center.y + openH + quiver, center.x - mouthW, center.y + petRadius * 0.08f + quiver)
                close()
            }
            drawPath(path = cryPath, color = Color(0xFF5A151C))
            // Sobbing tongue
            drawCircle(
                color = tongueColor,
                radius = petRadius * 0.06f,
                center = Offset(center.x, center.y + openH * 0.55f),
            )
            // Tiny cute baby dragon fangs
            val leftFang = Path().apply {
                moveTo(center.x - mouthW * 0.55f, center.y - petRadius * 0.02f)
                lineTo(center.x - mouthW * 0.35f, center.y + petRadius * 0.06f)
                lineTo(center.x - mouthW * 0.15f, center.y - petRadius * 0.02f)
                close()
            }
            val rightFang = Path().apply {
                moveTo(center.x + mouthW * 0.15f, center.y - petRadius * 0.02f)
                lineTo(center.x + mouthW * 0.35f, center.y + petRadius * 0.06f)
                lineTo(center.x + mouthW * 0.55f, center.y - petRadius * 0.02f)
                close()
            }
            drawPath(leftFang, color = Color.White)
            drawPath(rightFang, color = Color.White)
        }
        reaction is PetReaction.HappyPetting || reaction is PetReaction.GrowingUp || isPressed -> {
            // Wide beaming open laughing mouth with bouncing tongue & cute fangs
            val laughBounce = abs(sin(reactionPhase * 8f)) * petRadius * 0.04f
            val grinW = petRadius * 0.22f
            val grinH = petRadius * 0.24f + laughBounce
            val grinPath = Path().apply {
                moveTo(center.x - grinW, center.y - petRadius * 0.04f)
                quadraticTo(center.x, center.y - petRadius * 0.01f, center.x + grinW, center.y - petRadius * 0.04f)
                quadraticTo(center.x, center.y + grinH, center.x - grinW, center.y - petRadius * 0.04f)
                close()
            }
            drawPath(path = grinPath, color = Color(0xFF6B1E23))
            // Bouncing cute tongue
            drawOval(
                color = tongueColor,
                topLeft = Offset(center.x - petRadius * 0.11f, center.y + grinH * 0.32f),
                size = Size(petRadius * 0.22f, grinH * 0.62f),
            )
            // Tiny cute dragon baby fangs on laughing mouth
            val leftFang = Path().apply {
                moveTo(center.x - grinW * 0.65f, center.y - petRadius * 0.03f)
                lineTo(center.x - grinW * 0.45f, center.y + petRadius * 0.05f)
                lineTo(center.x - grinW * 0.25f, center.y - petRadius * 0.03f)
                close()
            }
            val rightFang = Path().apply {
                moveTo(center.x + grinW * 0.25f, center.y - petRadius * 0.03f)
                lineTo(center.x + grinW * 0.45f, center.y + petRadius * 0.05f)
                lineTo(center.x + grinW * 0.65f, center.y - petRadius * 0.03f)
                close()
            }
            drawPath(leftFang, color = Color.White)
            drawPath(rightFang, color = Color.White)
        }
        reaction is PetReaction.AnticipatingFood -> {
            drawOval(
                color = Color(0xFF6B1E23),
                topLeft = Offset(center.x - petRadius * 0.16f, center.y - petRadius * 0.06f),
                size = Size(petRadius * 0.32f, petRadius * 0.24f),
            )
            drawOval(
                color = tongueColor,
                topLeft = Offset(center.x - petRadius * 0.10f, center.y + petRadius * 0.06f),
                size = Size(petRadius * 0.20f, petRadius * 0.12f),
            )
        }
        reaction is PetReaction.Eating -> {
            val openH = petRadius * (0.08f + chewPhase * 0.16f)
            drawOval(
                color = Color(0xFF6B1E23),
                topLeft = Offset(center.x - petRadius * 0.14f, center.y - openH * 0.4f),
                size = Size(petRadius * 0.28f, openH),
            )
        }
        reaction is PetReaction.Talking -> {
            val openH = petRadius * (0.09f + talkBounce * 0.14f)
            drawOval(
                color = Color(0xFF6B1E23),
                topLeft = Offset(center.x - petRadius * 0.13f, center.y - openH * 0.4f),
                size = Size(petRadius * 0.26f, openH),
            )
            drawOval(
                color = tongueColor,
                topLeft = Offset(center.x - petRadius * 0.07f, center.y + openH * 0.15f),
                size = Size(petRadius * 0.14f, openH * 0.45f),
            )
        }
        reaction is PetReaction.Listening -> {
            val pulse = 0.065f + 0.02f * abs(sin(reactionPhase * 3f))
            drawOval(
                color = Color(0xFF6B1E23),
                topLeft = Offset(center.x - petRadius * pulse, center.y - petRadius * pulse * 0.6f),
                size = Size(petRadius * pulse * 2f, petRadius * pulse * 1.4f),
            )
        }
        mood == PetMood.TIRED -> {
            val yawnH = petRadius * (0.08f + 0.09f * moodWave)
            drawOval(
                color = Color(0xFF6B1E23),
                topLeft = Offset(center.x - petRadius * 0.07f, center.y - petRadius * 0.03f),
                size = Size(petRadius * 0.14f, yawnH),
            )
        }
        mood == PetMood.HUNGRY -> {
            // Shifting hungry mouth + tiny pleading tongue tip
            val sadPath = Path().apply {
                moveTo(center.x - petRadius * 0.15f, center.y + petRadius * 0.06f)
                quadraticTo(center.x, center.y - petRadius * (0.04f + 0.03f * moodWave), center.x + petRadius * 0.15f, center.y + petRadius * 0.06f)
            }
            drawPath(path = sadPath, color = mouthColor, style = Stroke(width = petRadius * 0.042f, cap = StrokeCap.Round))
            if (moodWave > 0.6f) {
                drawCircle(color = tongueColor, radius = petRadius * 0.042f, center = Offset(center.x + petRadius * 0.07f, center.y + petRadius * 0.04f))
            }
        }
        mood == PetMood.SAD || mood == PetMood.DIRTY -> {
            val quiver = moodWave * 0.025f
            val sadPath = Path().apply {
                moveTo(center.x - petRadius * 0.15f, center.y + petRadius * (0.08f - quiver))
                quadraticTo(center.x, center.y - petRadius * 0.06f, center.x + petRadius * 0.15f, center.y + petRadius * (0.08f - quiver))
            }
            drawPath(
                path = sadPath,
                color = mouthColor,
                style = Stroke(width = petRadius * 0.042f, cap = StrokeCap.Round),
            )
        }
        mood == PetMood.HAPPY -> {
            val smileLift = moodWave * 0.035f
            val kittyMouth = Path().apply {
                moveTo(center.x - petRadius * 0.17f, center.y)
                quadraticTo(center.x - petRadius * 0.085f, center.y + petRadius * (0.12f + smileLift), center.x, center.y)
                quadraticTo(center.x + petRadius * 0.085f, center.y + petRadius * (0.12f + smileLift), center.x + petRadius * 0.17f, center.y)
            }
            drawPath(
                path = kittyMouth,
                color = mouthColor,
                style = Stroke(width = petRadius * 0.042f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        else -> {
            val gentleLift = moodWave * 0.04f
            val smilePath = Path().apply {
                moveTo(center.x - petRadius * 0.16f, center.y)
                quadraticTo(center.x, center.y + petRadius * (0.13f + gentleLift), center.x + petRadius * 0.16f, center.y)
            }
            drawPath(
                path = smilePath,
                color = mouthColor,
                style = Stroke(width = petRadius * 0.042f, cap = StrokeCap.Round),
            )
        }
    }
}

internal fun DrawScope.drawPetAccessory(
    accessoryId: String,
    center: Offset,
    petRadius: Float,
    eyeY: Float,
    eyeOffsetX: Float,
    eyeRadius: Float,
) {
    val headTopY = center.y - petRadius * 0.82f
    when (accessoryId) {
        "crown" -> {
            val crownPath = Path().apply {
                moveTo(center.x - petRadius * 0.30f, headTopY)
                lineTo(center.x - petRadius * 0.35f, headTopY - petRadius * 0.26f)
                lineTo(center.x - petRadius * 0.14f, headTopY - petRadius * 0.10f)
                lineTo(center.x, headTopY - petRadius * 0.34f)
                lineTo(center.x + petRadius * 0.14f, headTopY - petRadius * 0.10f)
                lineTo(center.x + petRadius * 0.35f, headTopY - petRadius * 0.26f)
                lineTo(center.x + petRadius * 0.30f, headTopY)
                close()
            }
            drawPath(
                path = crownPath,
                brush = Brush.verticalGradient(listOf(Color(0xFFFFE57F), Color(0xFFFFB300))),
            )
            drawPath(
                path = crownPath,
                color = Color(0xFFB26A00),
                style = Stroke(width = petRadius * 0.028f, join = StrokeJoin.Round),
            )
            drawCircle(color = Color(0xFFE53935), radius = petRadius * 0.044f, center = Offset(center.x, headTopY - petRadius * 0.10f))
        }
        "glasses" -> {
            val frameColor = Color(0xFF1E222E)
            val lensColor = Color(0xFF2D3648).copy(alpha = 0.88f)
            val leftCenter = Offset(center.x - eyeOffsetX, eyeY)
            val rightCenter = Offset(center.x + eyeOffsetX, eyeY)
            drawRoundRect(
                color = lensColor,
                topLeft = Offset(leftCenter.x - eyeRadius * 1.18f, leftCenter.y - eyeRadius * 0.84f),
                size = Size(eyeRadius * 2.36f, eyeRadius * 1.68f),
                cornerRadius = CornerRadius(eyeRadius * 0.5f),
            )
            drawRoundRect(
                color = lensColor,
                topLeft = Offset(rightCenter.x - eyeRadius * 1.18f, rightCenter.y - eyeRadius * 0.84f),
                size = Size(eyeRadius * 2.36f, eyeRadius * 1.68f),
                cornerRadius = CornerRadius(eyeRadius * 0.5f),
            )
            drawLine(
                color = frameColor,
                start = Offset(leftCenter.x + eyeRadius * 1.18f, eyeY - eyeRadius * 0.18f),
                end = Offset(rightCenter.x - eyeRadius * 1.18f, eyeY - eyeRadius * 0.18f),
                strokeWidth = petRadius * 0.040f,
            )
        }
        "bow" -> {
            val bowCenter = Offset(center.x, center.y + petRadius * 0.14f)
            val bowColor = Color(0xFFE91E63)
            val leftWing = Path().apply {
                moveTo(bowCenter.x, bowCenter.y)
                lineTo(bowCenter.x - petRadius * 0.22f, bowCenter.y - petRadius * 0.11f)
                lineTo(bowCenter.x - petRadius * 0.22f, bowCenter.y + petRadius * 0.11f)
                close()
            }
            val rightWing = Path().apply {
                moveTo(bowCenter.x, bowCenter.y)
                lineTo(bowCenter.x + petRadius * 0.22f, bowCenter.y - petRadius * 0.11f)
                lineTo(bowCenter.x + petRadius * 0.22f, bowCenter.y + petRadius * 0.11f)
                close()
            }
            drawPath(leftWing, color = bowColor)
            drawPath(rightWing, color = bowColor)
            drawCircle(color = Color(0xFFC2185B), radius = petRadius * 0.065f, center = bowCenter)
        }
        "wizard" -> {
            drawOval(
                color = Color(0xFF4527A0),
                topLeft = Offset(center.x - petRadius * 0.56f, headTopY - petRadius * 0.06f),
                size = Size(petRadius * 1.12f, petRadius * 0.18f),
            )
            val cone = Path().apply {
                moveTo(center.x - petRadius * 0.34f, headTopY)
                lineTo(center.x + petRadius * 0.05f, headTopY - petRadius * 0.62f)
                lineTo(center.x + petRadius * 0.34f, headTopY)
                close()
            }
            drawPath(cone, color = Color(0xFF5E35B1))
            drawCircle(color = Color(0xFFFFD54F), radius = petRadius * 0.055f, center = Offset(center.x, headTopY - petRadius * 0.22f))
        }
    }
}

internal fun DrawScope.drawPetOutfit(
    outfitId: String,
    center: Offset,
    petRadius: Float,
) {
    if (outfitId == "none") return

    val shirtPath = Path().apply {
        moveTo(center.x - petRadius * 0.52f, center.y + petRadius * 0.20f)
        quadraticTo(center.x, center.y + petRadius * 0.28f, center.x + petRadius * 0.52f, center.y + petRadius * 0.20f)
        cubicTo(
            center.x + petRadius * 0.64f, center.y + petRadius * 0.72f,
            center.x + petRadius * 0.34f, center.y + petRadius * 0.85f,
            center.x, center.y + petRadius * 0.85f,
        )
        cubicTo(
            center.x - petRadius * 0.34f, center.y + petRadius * 0.85f,
            center.x - petRadius * 0.64f, center.y + petRadius * 0.72f,
            center.x - petRadius * 0.52f, center.y + petRadius * 0.20f,
        )
        close()
    }

    when (outfitId) {
        "striped_tee" -> {
            drawPath(shirtPath, color = Color(0xFF29B6F6))
            drawLine(
                color = Color.White,
                start = Offset(center.x - petRadius * 0.54f, center.y + petRadius * 0.46f),
                end = Offset(center.x + petRadius * 0.54f, center.y + petRadius * 0.46f),
                strokeWidth = petRadius * 0.075f,
            )
            drawLine(
                color = Color.White,
                start = Offset(center.x - petRadius * 0.52f, center.y + petRadius * 0.66f),
                end = Offset(center.x + petRadius * 0.52f, center.y + petRadius * 0.66f),
                strokeWidth = petRadius * 0.070f,
            )
        }
        "hoodie" -> {
            drawPath(shirtPath, color = Color(0xFFEF5350))
            drawRoundRect(
                color = Color(0xFFC62828),
                topLeft = Offset(center.x - petRadius * 0.24f, center.y + petRadius * 0.48f),
                size = Size(petRadius * 0.48f, petRadius * 0.20f),
                cornerRadius = CornerRadius(petRadius * 0.07f),
            )
            drawLine(
                color = Color.White,
                start = Offset(center.x - petRadius * 0.11f, center.y + petRadius * 0.28f),
                end = Offset(center.x - petRadius * 0.11f, center.y + petRadius * 0.46f),
                strokeWidth = petRadius * 0.030f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color.White,
                start = Offset(center.x + petRadius * 0.11f, center.y + petRadius * 0.28f),
                end = Offset(center.x + petRadius * 0.11f, center.y + petRadius * 0.46f),
                strokeWidth = petRadius * 0.030f,
                cap = StrokeCap.Round,
            )
        }
        "overalls" -> {
            drawPath(shirtPath, color = Color(0xFF3949AB))
            drawLine(
                color = Color(0xFF283593),
                start = Offset(center.x - petRadius * 0.28f, center.y + petRadius * 0.14f),
                end = Offset(center.x - petRadius * 0.28f, center.y + petRadius * 0.42f),
                strokeWidth = petRadius * 0.09f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFF283593),
                start = Offset(center.x + petRadius * 0.28f, center.y + petRadius * 0.14f),
                end = Offset(center.x + petRadius * 0.28f, center.y + petRadius * 0.42f),
                strokeWidth = petRadius * 0.09f,
                cap = StrokeCap.Round,
            )
            drawCircle(color = Color(0xFFFFD54F), radius = petRadius * 0.044f, center = Offset(center.x - petRadius * 0.28f, center.y + petRadius * 0.40f))
            drawCircle(color = Color(0xFFFFD54F), radius = petRadius * 0.044f, center = Offset(center.x + petRadius * 0.28f, center.y + petRadius * 0.40f))
        }
        "superhero" -> {
            drawPath(shirtPath, color = Color(0xFF1E88E5))
            drawLine(
                color = Color(0xFFE53935),
                start = Offset(center.x - petRadius * 0.54f, center.y + petRadius * 0.24f),
                end = Offset(center.x + petRadius * 0.54f, center.y + petRadius * 0.24f),
                strokeWidth = petRadius * 0.09f,
                cap = StrokeCap.Round,
            )
            drawCircle(color = Color(0xFFFFD54F), radius = petRadius * 0.11f, center = Offset(center.x, center.y + petRadius * 0.54f))
        }
        "royal_robe" -> {
            drawPath(shirtPath, color = Color(0xFF6A1B9A))
            drawLine(
                color = Color(0xFFFFD54F),
                start = Offset(center.x - petRadius * 0.54f, center.y + petRadius * 0.26f),
                end = Offset(center.x + petRadius * 0.54f, center.y + petRadius * 0.26f),
                strokeWidth = petRadius * 0.08f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFFFFD54F),
                start = Offset(center.x, center.y + petRadius * 0.26f),
                end = Offset(center.x, center.y + petRadius * 0.84f),
                strokeWidth = petRadius * 0.065f,
            )
        }
    }
}
