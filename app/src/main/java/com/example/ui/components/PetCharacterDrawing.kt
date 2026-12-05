package com.example.ui.components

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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

internal data class PetPose(
    val bodySwayDeg: Float,
    val bodyBobYFactor: Float,
    val earDroopDeg: Float,
    val earBounceFactor: Float,
    val wingFlapDeg: Float,
    val tailWagDeg: Float,
    val leftArmDeg: Float,
    val rightArmDeg: Float,
    val armReachInward: Float,
    val leftFootLift: Float,
    val rightFootLift: Float,
    val leftFootStrideX: Float,
    val rightFootStrideX: Float,
    val leftFootTiltDeg: Float,
    val rightFootTiltDeg: Float,
)

internal fun computePetPose(
    mood: PetMood,
    reaction: PetReaction,
    isSleeping: Boolean,
    isPressed: Boolean,
    isWalking: Boolean,
    isPlayingSpin: Boolean,
    walkPhase: Float,
    reactionPhase: Float,
    talkBounce: Float,
    chewPhase: Float,
): PetPose {
    val sin1 = sin(reactionPhase)
    val sin2 = sin(reactionPhase * 2f)
    val sin4 = sin(reactionPhase * 4f)
    val walkSin = sin(walkPhase)
    val walkCos = cos(walkPhase)

    return when {
        isSleeping -> PetPose(
            bodySwayDeg = sin1 * 1.0f,
            bodyBobYFactor = 0.015f,
            earDroopDeg = 28f,
            earBounceFactor = 0f,
            wingFlapDeg = -10f,
            tailWagDeg = -6f,
            leftArmDeg = 22f,
            rightArmDeg = -22f,
            armReachInward = 0.06f,
            leftFootLift = 0f,
            rightFootLift = 0f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = 0f,
            rightFootTiltDeg = 0f,
        )
        isPlayingSpin -> PetPose(
            bodySwayDeg = sin4 * 12f,
            bodyBobYFactor = -abs(sin4) * 0.11f,
            earDroopDeg = -14f,
            earBounceFactor = abs(sin4) * 0.08f,
            wingFlapDeg = 28f * sin4,
            tailWagDeg = 22f * sin4,
            leftArmDeg = -52f + sin4 * 18f,
            rightArmDeg = 52f - sin4 * 18f,
            armReachInward = -0.04f,
            leftFootLift = max(0f, sin4) * 0.10f,
            rightFootLift = max(0f, -sin4) * 0.10f,
            leftFootStrideX = sin4 * 0.06f,
            rightFootStrideX = -sin4 * 0.06f,
            leftFootTiltDeg = -12f,
            rightFootTiltDeg = 12f,
        )
        reaction is PetReaction.GrowingUp -> PetPose(
            bodySwayDeg = sin4 * 7f,
            bodyBobYFactor = -abs(sin4) * 0.08f,
            earDroopDeg = -14f,
            earBounceFactor = abs(sin4) * 0.08f,
            wingFlapDeg = 26f * sin4,
            tailWagDeg = 18f * sin4,
            leftArmDeg = -56f + sin4 * 16f,
            rightArmDeg = 56f - sin4 * 16f,
            armReachInward = -0.04f,
            leftFootLift = abs(sin4) * 0.09f,
            rightFootLift = abs(sin4) * 0.09f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = -14f,
            rightFootTiltDeg = 14f,
        )
        reaction is PetReaction.HappyPetting || isPressed -> PetPose(
            bodySwayDeg = sin2 * 4.5f,
            bodyBobYFactor = -abs(sin2) * 0.045f,
            earDroopDeg = -10f,
            earBounceFactor = abs(sin2) * 0.05f,
            wingFlapDeg = 18f * sin4,
            tailWagDeg = 16f * sin4,
            leftArmDeg = -40f + sin4 * 16f,
            rightArmDeg = 40f - sin4 * 16f,
            armReachInward = -0.02f,
            leftFootLift = max(0f, sin4) * 0.07f,
            rightFootLift = max(0f, -sin4) * 0.07f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = sin4 * 8f,
            rightFootTiltDeg = -sin4 * 8f,
        )
        reaction is PetReaction.AngryCrying -> PetPose(
            bodySwayDeg = sin4 * 5f,
            bodyBobYFactor = -abs(sin4) * 0.03f,
            earDroopDeg = 24f,
            earBounceFactor = -0.02f,
            wingFlapDeg = -12f + sin4 * 8f,
            tailWagDeg = sin4 * 16f,
            leftArmDeg = -45f + sin4 * 12f,
            rightArmDeg = 45f - sin4 * 12f,
            armReachInward = 0.10f,
            leftFootLift = max(0f, sin4) * 0.06f,
            rightFootLift = max(0f, -sin4) * 0.06f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = -8f,
            rightFootTiltDeg = 8f,
        )
        reaction is PetReaction.Flying -> PetPose(
            bodySwayDeg = sin2 * 3.5f,
            bodyBobYFactor = -0.20f - abs(sin2) * 0.08f,
            earDroopDeg = -16f,
            earBounceFactor = 0.08f,
            wingFlapDeg = 38f * sin4,
            tailWagDeg = 20f * sin2,
            leftArmDeg = -68f + sin4 * 10f,
            rightArmDeg = 68f - sin4 * 10f,
            armReachInward = -0.04f,
            leftFootLift = 0.12f,
            rightFootLift = 0.12f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = -18f,
            rightFootTiltDeg = 18f,
        )
        reaction is PetReaction.Sliding -> PetPose(
            bodySwayDeg = 8f,
            bodyBobYFactor = -0.06f,
            earDroopDeg = -18f,
            earBounceFactor = 0.06f,
            wingFlapDeg = 24f,
            tailWagDeg = 14f,
            leftArmDeg = -62f,
            rightArmDeg = 62f,
            armReachInward = -0.05f,
            leftFootLift = 0.08f,
            rightFootLift = 0.08f,
            leftFootStrideX = 0.14f,
            rightFootStrideX = 0.14f,
            leftFootTiltDeg = -12f,
            rightFootTiltDeg = 12f,
        )
        reaction is PetReaction.Swimming -> PetPose(
            bodySwayDeg = sin2 * 4f,
            bodyBobYFactor = 0.04f + sin4 * 0.02f,
            earDroopDeg = -6f,
            earBounceFactor = 0.04f,
            wingFlapDeg = 14f + sin4 * 6f,
            tailWagDeg = sin4 * 16f,
            leftArmDeg = sin4 * 32f,
            rightArmDeg = -sin4 * 32f,
            armReachInward = 0.04f,
            leftFootLift = max(0f, sin4) * 0.11f,
            rightFootLift = max(0f, -sin4) * 0.11f,
            leftFootStrideX = sin2 * 0.05f,
            rightFootStrideX = -sin2 * 0.05f,
            leftFootTiltDeg = sin4 * 10f,
            rightFootTiltDeg = -sin4 * 10f,
        )
        reaction is PetReaction.Showering || reaction is PetReaction.Soaping -> PetPose(
            bodySwayDeg = sin4 * 5.0f,
            bodyBobYFactor = -abs(sin2) * 0.035f,
            earDroopDeg = 8f,
            earBounceFactor = abs(sin4) * 0.04f,
            wingFlapDeg = 12f * sin4,
            tailWagDeg = 12f * sin2,
            leftArmDeg = -32f + sin4 * 20f,
            rightArmDeg = 32f + sin4 * 20f,
            armReachInward = 0.02f,
            leftFootLift = max(0f, sin4) * 0.05f,
            rightFootLift = max(0f, -sin4) * 0.05f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = sin4 * 7f,
            rightFootTiltDeg = sin4 * 7f,
        )
        reaction is PetReaction.AnticipatingFood -> PetPose(
            bodySwayDeg = sin2 * 2.8f,
            bodyBobYFactor = -0.03f - abs(sin2) * 0.025f,
            earDroopDeg = -14f,
            earBounceFactor = 0.04f,
            wingFlapDeg = 12f * abs(sin2),
            tailWagDeg = 14f * sin4,
            leftArmDeg = -32f,
            rightArmDeg = 32f,
            armReachInward = 0.14f,
            leftFootLift = max(0f, sin4) * 0.04f,
            rightFootLift = max(0f, -sin4) * 0.04f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = -5f,
            rightFootTiltDeg = 5f,
        )
        reaction is PetReaction.Eating -> PetPose(
            bodySwayDeg = sin2 * 2.4f,
            bodyBobYFactor = -chewPhase * 0.022f,
            earDroopDeg = -4f + chewPhase * 7f,
            earBounceFactor = chewPhase * 0.035f,
            wingFlapDeg = chewPhase * 10f,
            tailWagDeg = 10f * sin2,
            leftArmDeg = 10f + chewPhase * 14f,
            rightArmDeg = -10f - chewPhase * 14f,
            armReachInward = 0.15f,
            leftFootLift = 0f,
            rightFootLift = 0f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = chewPhase * 4f,
            rightFootTiltDeg = -chewPhase * 4f,
        )
        reaction is PetReaction.Talking -> {
            val wave = sin(talkBounce * PI.toFloat())
            PetPose(
                bodySwayDeg = sin2 * 3.0f,
                bodyBobYFactor = -wave * 0.028f,
                earDroopDeg = -6f + wave * 6f,
                earBounceFactor = wave * 0.035f,
                wingFlapDeg = wave * 15f,
                tailWagDeg = sin2 * 10f,
                leftArmDeg = -20f - wave * 20f,
                rightArmDeg = 20f + wave * 20f,
                armReachInward = 0f,
                leftFootLift = max(0f, sin2) * 0.035f,
                rightFootLift = max(0f, -sin2) * 0.035f,
                leftFootStrideX = 0f,
                rightFootStrideX = 0f,
                leftFootTiltDeg = -3f,
                rightFootTiltDeg = 3f,
            )
        }
        reaction is PetReaction.Listening -> PetPose(
            bodySwayDeg = 4.2f + sin2 * 2.0f,
            bodyBobYFactor = -abs(sin2) * 0.018f,
            earDroopDeg = -16f,
            earBounceFactor = 0.05f + abs(sin2) * 0.025f,
            wingFlapDeg = 8f + abs(sin2) * 6f,
            tailWagDeg = sin2 * 8f,
            leftArmDeg = -28f + sin2 * 8f,
            rightArmDeg = 26f - sin2 * 8f,
            armReachInward = 0.06f,
            leftFootLift = 0f,
            rightFootLift = 0f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = 0f,
            rightFootTiltDeg = 0f,
        )
        isWalking -> PetPose(
            bodySwayDeg = walkSin * 4.5f,
            bodyBobYFactor = -abs(walkCos) * 0.045f,
            earDroopDeg = -4f + abs(walkSin) * 5f,
            earBounceFactor = abs(walkCos) * 0.04f,
            wingFlapDeg = 10f * walkSin,
            tailWagDeg = 14f * walkCos,
            leftArmDeg = walkSin * 24f,
            rightArmDeg = -walkSin * 24f,
            armReachInward = 0f,
            leftFootLift = max(0f, walkSin) * 0.095f,
            rightFootLift = max(0f, -walkSin) * 0.095f,
            leftFootStrideX = walkCos * 0.11f,
            rightFootStrideX = -walkCos * 0.11f,
            leftFootTiltDeg = walkCos * 12f,
            rightFootTiltDeg = -walkCos * 12f,
        )
        // Calm resting emotional postures when standing still (face still animates naturally!)
        mood == PetMood.SAD || mood == PetMood.DIRTY -> PetPose(
            bodySwayDeg = 0f,
            bodyBobYFactor = 0.025f,
            earDroopDeg = 34f,
            earBounceFactor = -0.02f,
            wingFlapDeg = -14f,
            tailWagDeg = -10f,
            leftArmDeg = 30f,
            rightArmDeg = -30f,
            armReachInward = 0.05f,
            leftFootLift = 0f,
            rightFootLift = 0f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = 4f,
            rightFootTiltDeg = -4f,
        )
        mood == PetMood.HUNGRY -> PetPose(
            bodySwayDeg = 0f,
            bodyBobYFactor = 0.015f,
            earDroopDeg = 20f,
            earBounceFactor = 0f,
            wingFlapDeg = -8f,
            tailWagDeg = -5f,
            leftArmDeg = 20f,
            rightArmDeg = -20f,
            armReachInward = 0.20f,
            leftFootLift = 0f,
            rightFootLift = 0f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = 0f,
            rightFootTiltDeg = 0f,
        )
        mood == PetMood.TIRED -> PetPose(
            bodySwayDeg = 0f,
            bodyBobYFactor = 0.02f,
            earDroopDeg = 26f,
            earBounceFactor = -0.01f,
            wingFlapDeg = -12f,
            tailWagDeg = -8f,
            leftArmDeg = 22f,
            rightArmDeg = -22f,
            armReachInward = 0.04f,
            leftFootLift = 0f,
            rightFootLift = 0f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = 0f,
            rightFootTiltDeg = 0f,
        )
        mood == PetMood.HAPPY -> PetPose(
            bodySwayDeg = 0f,
            bodyBobYFactor = 0f,
            earDroopDeg = -6f,
            earBounceFactor = 0f,
            wingFlapDeg = 4f,
            tailWagDeg = 4f,
            leftArmDeg = -10f,
            rightArmDeg = 10f,
            armReachInward = 0f,
            leftFootLift = 0f,
            rightFootLift = 0f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = 0f,
            rightFootTiltDeg = 0f,
        )
        else -> PetPose(
            bodySwayDeg = 0f,
            bodyBobYFactor = 0f,
            earDroopDeg = 0f,
            earBounceFactor = 0f,
            wingFlapDeg = 0f,
            tailWagDeg = 0f,
            leftArmDeg = 6f,
            rightArmDeg = -6f,
            armReachInward = 0f,
            leftFootLift = 0f,
            rightFootLift = 0f,
            leftFootStrideX = 0f,
            rightFootStrideX = 0f,
            leftFootTiltDeg = 0f,
            rightFootTiltDeg = 0f,
        )
    }
}

internal fun DrawScope.drawDragonTail3D(
    center: Offset,
    petRadius: Float,
    skin: PetSkin,
    pose: PetPose,
    facingSign: Float,
) {
    // Fluffy 3D baby chick tail feathers!
    val side = -facingSign
    val tailBase = Offset(center.x + side * petRadius * 0.44f, center.y + petRadius * 0.40f)
    rotate(degrees = side * (pose.tailWagDeg * 1.2f), pivot = tailBase) {
        // 3 cute layered rounded down-feathers
        for (i in -1..1) {
            val angle = side * (18f + i * 16f)
            val plumeW = petRadius * 0.22f
            val plumeH = petRadius * 0.32f
            rotate(degrees = angle, pivot = tailBase) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(skin.highlightColor, skin.bodyColor, skin.shadowColor),
                        center = Offset(tailBase.x + side * plumeW * 0.3f, tailBase.y - plumeH * 0.4f),
                        radius = plumeH * 0.9f,
                    ),
                    topLeft = Offset(tailBase.x + (if (side > 0) 0f else -plumeW), tailBase.y - plumeH),
                    size = Size(plumeW, plumeH),
                )
                drawOval(
                    color = skin.shadowColor.copy(alpha = 0.55f),
                    topLeft = Offset(tailBase.x + (if (side > 0) 0f else -plumeW), tailBase.y - plumeH),
                    size = Size(plumeW, plumeH),
                    style = Stroke(width = petRadius * 0.020f),
                )
            }
        }
    }
}

internal fun DrawScope.drawDragonWings3D(
    center: Offset,
    petRadius: Float,
    skin: PetSkin,
    pose: PetPose,
) {
    val leftBase = Offset(center.x - petRadius * 0.46f, center.y + petRadius * 0.12f)
    val rightBase = Offset(center.x + petRadius * 0.46f, center.y + petRadius * 0.12f)
    val outlineColor = skin.shadowColor.copy(alpha = 0.65f)

    // Left fluffy baby chick wing (soft rounded feathery down)
    rotate(degrees = -16f - pose.wingFlapDeg, pivot = leftBase) {
        val wingW = petRadius * 0.52f
        val wingH = petRadius * 0.42f
        val leftWingPath = Path().apply {
            moveTo(leftBase.x, leftBase.y)
            cubicTo(
                leftBase.x - wingW * 0.6f, leftBase.y - wingH * 0.4f,
                leftBase.x - wingW, leftBase.y + wingH * 0.1f,
                leftBase.x - wingW * 0.85f, leftBase.y + wingH * 0.65f,
            )
            quadraticTo(
                leftBase.x - wingW * 0.5f, leftBase.y + wingH * 0.85f,
                leftBase.x - wingW * 0.3f, leftBase.y + wingH * 0.6f,
            )
            quadraticTo(
                leftBase.x - wingW * 0.1f, leftBase.y + wingH * 0.5f,
                leftBase.x, leftBase.y + wingH * 0.2f,
            )
            close()
        }
        drawPath(
            path = leftWingPath,
            brush = Brush.radialGradient(
                colors = listOf(skin.highlightColor, skin.bodyColor, skin.shadowColor),
                center = Offset(leftBase.x - wingW * 0.4f, leftBase.y + wingH * 0.1f),
                radius = wingW,
            ),
        )
        drawPath(
            path = leftWingPath,
            color = outlineColor,
            style = Stroke(width = petRadius * 0.024f),
        )
        // Soft down-feather scallop lines
        for (s in 1..2) {
            drawArc(
                color = Color.White.copy(alpha = 0.45f),
                startAngle = 160f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(leftBase.x - wingW * (0.35f + s * 0.22f), leftBase.y + wingH * 0.15f),
                size = Size(wingW * 0.35f, wingH * 0.40f),
                style = Stroke(width = petRadius * 0.020f, cap = StrokeCap.Round),
            )
        }
    }

    // Right fluffy baby chick wing
    rotate(degrees = 16f + pose.wingFlapDeg, pivot = rightBase) {
        val wingW = petRadius * 0.52f
        val wingH = petRadius * 0.42f
        val rightWingPath = Path().apply {
            moveTo(rightBase.x, rightBase.y)
            cubicTo(
                rightBase.x + wingW * 0.6f, rightBase.y - wingH * 0.4f,
                rightBase.x + wingW, rightBase.y + wingH * 0.1f,
                rightBase.x + wingW * 0.85f, rightBase.y + wingH * 0.65f,
            )
            quadraticTo(
                rightBase.x + wingW * 0.5f, rightBase.y + wingH * 0.85f,
                rightBase.x + wingW * 0.3f, rightBase.y + wingH * 0.6f,
            )
            quadraticTo(
                rightBase.x + wingW * 0.1f, rightBase.y + wingH * 0.5f,
                rightBase.x, rightBase.y + wingH * 0.2f,
            )
            close()
        }
        drawPath(
            path = rightWingPath,
            brush = Brush.radialGradient(
                colors = listOf(skin.highlightColor, skin.bodyColor, skin.shadowColor),
                center = Offset(rightBase.x + wingW * 0.4f, rightBase.y + wingH * 0.1f),
                radius = wingW,
            ),
        )
        drawPath(
            path = rightWingPath,
            color = outlineColor,
            style = Stroke(width = petRadius * 0.024f),
        )
        for (s in 1..2) {
            drawArc(
                color = Color.White.copy(alpha = 0.45f),
                startAngle = 240f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(rightBase.x + wingW * (0.15f + s * 0.18f), rightBase.y + wingH * 0.15f),
                size = Size(wingW * 0.35f, wingH * 0.40f),
                style = Stroke(width = petRadius * 0.020f, cap = StrokeCap.Round),
            )
        }
    }
}

internal fun DrawScope.drawDragonHornsAndEars3D(
    center: Offset,
    petRadius: Float,
    skin: PetSkin,
    pose: PetPose,
) {
    val headTopY = center.y - petRadius * 0.84f - petRadius * pose.earBounceFactor

    // Cute 3D Fluffy Baby Chick Head Crest / Feather Tuft (فکل پرهای کیوت بالای سر جوجه)
    val tuftBase = Offset(center.x, headTopY)
    // Center tall fluffy plume
    val centerPlume = Path().apply {
        moveTo(tuftBase.x - petRadius * 0.08f, tuftBase.y + petRadius * 0.04f)
        cubicTo(
            tuftBase.x - petRadius * 0.10f, tuftBase.y - petRadius * 0.24f,
            tuftBase.x + petRadius * 0.06f, tuftBase.y - petRadius * 0.32f,
            tuftBase.x + petRadius * 0.08f, tuftBase.y - petRadius * 0.28f,
        )
        cubicTo(
            tuftBase.x + petRadius * 0.08f, tuftBase.y - petRadius * 0.16f,
            tuftBase.x + petRadius * 0.09f, tuftBase.y - petRadius * 0.04f,
            tuftBase.x + petRadius * 0.08f, tuftBase.y + petRadius * 0.04f,
        )
        close()
    }
    drawPath(
        path = centerPlume,
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.90f), skin.highlightColor, skin.bodyColor),
            startY = tuftBase.y - petRadius * 0.32f,
            endY = tuftBase.y,
        ),
    )
    drawPath(
        path = centerPlume,
        color = skin.shadowColor.copy(alpha = 0.65f),
        style = Stroke(width = petRadius * 0.022f),
    )

    // Left side cute feather sprout
    val leftPlume = Path().apply {
        moveTo(tuftBase.x - petRadius * 0.05f, tuftBase.y + petRadius * 0.03f)
        quadraticTo(
            tuftBase.x - petRadius * 0.18f, tuftBase.y - petRadius * 0.18f,
            tuftBase.x - petRadius * 0.14f, tuftBase.y - petRadius * 0.22f,
        )
        quadraticTo(
            tuftBase.x - petRadius * 0.06f, tuftBase.y - petRadius * 0.10f,
            tuftBase.x, tuftBase.y + petRadius * 0.02f,
        )
        close()
    }
    drawPath(
        path = leftPlume,
        brush = Brush.verticalGradient(listOf(skin.highlightColor, skin.bodyColor)),
    )
    drawPath(
        path = leftPlume,
        color = skin.shadowColor.copy(alpha = 0.65f),
        style = Stroke(width = petRadius * 0.020f),
    )

    // Right side cute feather sprout
    val rightPlume = Path().apply {
        moveTo(tuftBase.x + petRadius * 0.05f, tuftBase.y + petRadius * 0.03f)
        quadraticTo(
            tuftBase.x + petRadius * 0.18f, tuftBase.y - petRadius * 0.18f,
            tuftBase.x + petRadius * 0.14f, tuftBase.y - petRadius * 0.22f,
        )
        quadraticTo(
            tuftBase.x + petRadius * 0.06f, tuftBase.y - petRadius * 0.10f,
            tuftBase.x, tuftBase.y + petRadius * 0.02f,
        )
        close()
    }
    drawPath(
        path = rightPlume,
        brush = Brush.verticalGradient(listOf(skin.highlightColor, skin.bodyColor)),
    )
    drawPath(
        path = rightPlume,
        color = skin.shadowColor.copy(alpha = 0.65f),
        style = Stroke(width = petRadius * 0.020f),
    )

    // Fluffy cheek feather tufts on left and right for extra baby chick charm
    val leftCheekX = center.x - petRadius * 0.54f
    val rightCheekX = center.x + petRadius * 0.54f
    val cheekFluffY = center.y - petRadius * 0.18f
    drawOval(
        color = skin.highlightColor.copy(alpha = 0.75f),
        topLeft = Offset(leftCheekX - petRadius * 0.08f, cheekFluffY),
        size = Size(petRadius * 0.16f, petRadius * 0.22f),
    )
    drawOval(
        color = skin.highlightColor.copy(alpha = 0.75f),
        topLeft = Offset(rightCheekX - petRadius * 0.08f, cheekFluffY),
        size = Size(petRadius * 0.16f, petRadius * 0.22f),
    )
}

internal fun DrawScope.drawDragonTorsoAndHead3D(
    center: Offset,
    petRadius: Float,
    skin: PetSkin,
) {
    // 1. Plump, round, cuddly 3D baby chick body (spherical down-feather ball)
    val bodyCenter = Offset(center.x, center.y + petRadius * 0.32f)
    val bodyRadiusX = petRadius * 0.78f
    val bodyRadiusY = petRadius * 0.62f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(skin.highlightColor, skin.bodyColor, skin.shadowColor),
            center = Offset(bodyCenter.x - bodyRadiusX * 0.20f, bodyCenter.y - bodyRadiusY * 0.18f),
            radius = bodyRadiusX * 1.15f,
        ),
        topLeft = Offset(bodyCenter.x - bodyRadiusX, bodyCenter.y - bodyRadiusY),
        size = Size(bodyRadiusX * 2f, bodyRadiusY * 2f),
    )
    drawOval(
        color = skin.shadowColor.copy(alpha = 0.60f),
        topLeft = Offset(bodyCenter.x - bodyRadiusX, bodyCenter.y - bodyRadiusY),
        size = Size(bodyRadiusX * 2f, bodyRadiusY * 2f),
        style = Stroke(width = petRadius * 0.026f),
    )

    // 2. Soft pastel cream down-feather bib on breast
    val bibCenter = Offset(center.x, center.y + petRadius * 0.38f)
    val bibW = petRadius * 0.68f
    val bibH = petRadius * 0.52f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFDF5), Color(0xFFFFF4D4), Color(0xFFFBE4B5)),
            center = Offset(bibCenter.x - bibW * 0.12f, bibCenter.y - bibH * 0.15f),
            radius = bibW * 0.65f,
        ),
        topLeft = Offset(bibCenter.x - bibW / 2f, bibCenter.y - bibH / 2f),
        size = Size(bibW, bibH),
    )

    // Down-feather breast scallop textures
    for (r in 0..1) {
        val rowY = bibCenter.y + bibH * (0.02f + r * 0.26f)
        val scallopW = bibW * (0.36f - r * 0.06f)
        val arcPath = Path().apply {
            moveTo(bibCenter.x - scallopW, rowY)
            quadraticTo(bibCenter.x, rowY + petRadius * 0.05f, bibCenter.x + scallopW, rowY)
        }
        drawPath(
            path = arcPath,
            color = skin.shadowColor.copy(alpha = 0.22f),
            style = Stroke(width = petRadius * 0.018f, cap = StrokeCap.Round),
        )
    }

    // 3. Huge, adorable, spherical 3D baby chick head (chubby puffed cheeks)
    val headCenter = Offset(center.x, center.y - petRadius * 0.32f)
    val headRadiusX = petRadius * 0.66f
    val headRadiusY = petRadius * 0.58f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(skin.highlightColor, skin.bodyColor, skin.shadowColor),
            center = Offset(headCenter.x - headRadiusX * 0.22f, headCenter.y - headRadiusY * 0.25f),
            radius = headRadiusX * 1.25f,
        ),
        topLeft = Offset(headCenter.x - headRadiusX, headCenter.y - headRadiusY),
        size = Size(headRadiusX * 2f, headRadiusY * 2f),
    )
    drawOval(
        color = skin.shadowColor.copy(alpha = 0.60f),
        topLeft = Offset(headCenter.x - headRadiusX, headCenter.y - headRadiusY),
        size = Size(headRadiusX * 2f, headRadiusY * 2f),
        style = Stroke(width = petRadius * 0.026f),
    )

    // 4. Forehead glossy specular down shine
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(headCenter.x - headRadiusX * 0.28f, headCenter.y - headRadiusY * 0.32f),
            radius = headRadiusX * 0.35f,
        ),
        topLeft = Offset(headCenter.x - headRadiusX * 0.55f, headCenter.y - headRadiusY * 0.55f),
        size = Size(headRadiusX * 0.55f, headRadiusY * 0.32f),
    )
}
