package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PetCatalog
import com.example.model.PetMood
import com.example.model.PetProfile
import com.example.model.PetReaction
import com.example.model.PetRoom
import com.example.ui.theme.CoinGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class FloatingParticle(
    val id: Long,
    val symbol: String,
    val startX: Float,
    val startY: Float,
    val isCoinHeart: Boolean = false,
    val coinLabel: String? = null,
)

@Composable
fun PetCharacterStage(
    pet: PetProfile,
    currentRoom: PetRoom,
    reaction: PetReaction,
    onPetStroked: () -> Unit,
    onPetPoked: () -> Unit = {},
    onFlyStarted: () -> Unit = {},
    onSlideTapped: () -> Unit = {},
    onPoolTapped: () -> Unit = {},
    onBallFlingToPet: () -> Unit = {},
    onPetBoredPassBall: () -> Unit = {},
    onHeartTapped: () -> Unit = {},
    onPlayToyReward: () -> Unit = {},
    onRoomPropTapped: (PetRoom) -> Unit = {},
    bathFoamLevel: Float = 0f,
    isShowering: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val skin = remember(pet.skinId) { PetCatalog.findSkin(pet.skinId) }
    val mood = pet.derivedMood()
    val isSleeping = pet.sleeping || reaction is PetReaction.Sleeping

    var isPressed by remember { mutableStateOf(false) }
    var isDraggingMove by remember { mutableStateOf(false) }
    var dragTiltTarget by remember { mutableFloatStateOf(0f) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    var moveOffsetX by remember { mutableFloatStateOf(0f) }
    var moveOffsetY by remember { mutableFloatStateOf(0f) }
    var walkTarget by remember { mutableStateOf<Offset?>(null) }
    var isWalking by remember { mutableStateOf(false) }
    var isPlayingSpin by remember { mutableStateOf(false) }
    var facingSign by remember { mutableFloatStateOf(1f) }
    var walkPhase by remember { mutableFloatStateOf(0f) }
    var gazeOffset by remember { mutableStateOf(Offset.Zero) }
    var ambientGaze by remember { mutableStateOf(Offset.Zero) }
    var blinkClosed by remember { mutableStateOf(false) }
    val particles = remember { mutableStateListOf<FloatingParticle>() }
    var particleCounter by remember { mutableStateOf(0L) }
    var lastBallInteractionMs by remember { mutableStateOf(System.currentTimeMillis()) }

    // Interactive rolling toy ball inside the room
    var toyBallRelX by remember { mutableFloatStateOf(0.78f) }
    var toyBallRelY by remember { mutableFloatStateOf(0.80f) }

    fun spawnHeartAt(
        relativeX: Float,
        relativeY: Float,
        symbolOverride: String? = null,
        isCoinHeart: Boolean = false,
        coinLabel: String? = null,
    ) {
        particleCounter++
        val symbol = symbolOverride ?: if (particleCounter % 2L == 0L) "💖" else "❤️"
        particles.add(
            FloatingParticle(
                id = particleCounter,
                symbol = symbol,
                startX = relativeX,
                startY = relativeY,
                isCoinHeart = isCoinHeart,
                coinLabel = coinLabel,
            )
        )
        if (particles.size > 20) particles.removeAt(0)
    }

    fun getDepthScale(yOffset: Float, size: IntSize): Float {
        if (size.height <= 0) return 1f
        val normY = (yOffset / (size.height * 0.25f)).coerceIn(-1f, 1f)
        return (1f + normY * 0.085f).coerceIn(0.88f, 1.08f)
    }

    fun isPointOnPetBody(
        point: Offset,
        size: IntSize,
        xOffset: Float,
        yOffset: Float,
        growthScale: Float,
    ): Boolean {
        if (size.width <= 0 || size.height <= 0) return false
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        val baseRadius = minOf(w, h) * 0.25f
        val petRadius = baseRadius * growthScale * getDepthScale(yOffset, size)
        val defaultCenterY = h * 0.66f + (baseRadius - petRadius) * 0.42f
        val centerX = w / 2f + xOffset
        val centerY = defaultCenterY + yOffset
        val dx = (point.x - centerX) / (petRadius * 0.96f).coerceAtLeast(1f)
        val dy = (point.y - centerY) / (petRadius * 1.08f).coerceAtLeast(1f)
        return (dx * dx + dy * dy) <= 1.0f
    }

    fun clampFloorOffset(x: Float, y: Float, size: IntSize, growthScale: Float): Offset {
        if (size.width <= 0 || size.height <= 0) return Offset.Zero
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        val baseRadius = minOf(w, h) * 0.25f
        val petRadius = baseRadius * growthScale
        val defaultCenterX = w / 2f
        val defaultCenterY = h * 0.66f + (baseRadius - petRadius) * 0.42f

        val minX = petRadius * 0.85f
        val maxX = (w - petRadius * 0.85f).coerceAtLeast(minX)
        // Walkable floor depth spans comfortably across the room floor & low stage
        val minY = (h * 0.48f).coerceAtLeast(petRadius * 1.1f)
        val maxY = (h * 0.84f).coerceAtLeast(minY)
        return Offset(
            x = x.coerceIn(minX - defaultCenterX, maxX - defaultCenterX),
            y = y.coerceIn(minY - defaultCenterY, maxY - defaultCenterY),
        )
    }

    // Re-clamp position on screen resize / growth
    LaunchedEffect(stageSize, pet.level) {
        if (stageSize.width > 0 && stageSize.height > 0) {
            val clamped = clampFloorOffset(moveOffsetX, moveOffsetY, stageSize, pet.growthScale())
            moveOffsetX = clamped.x
            moveOffsetY = clamped.y
        }
    }

    // Natural eye blinking (even during idle moods)
    LaunchedEffect(isSleeping) {
        if (isSleeping) return@LaunchedEffect
        while (isActive) {
            delay(Random.nextLong(2_100L, 4_200L))
            blinkClosed = true
            delay(135L)
            blinkClosed = false
            if (Random.nextFloat() < 0.22f) {
                delay(140L)
                blinkClosed = true
                delay(110L)
                blinkClosed = false
            }
        }
    }

    // Living natural ambient glances so Pouchi's face feels attentive & dynamic
    LaunchedEffect(isSleeping) {
        while (isActive) {
            if (isSleeping) {
                ambientGaze = Offset.Zero
                delay(1_000L)
            } else {
                delay(Random.nextLong(2_000L, 4_000L))
                ambientGaze = Offset(
                    x = (Random.nextFloat() - 0.5f) * 0.9f,
                    y = (Random.nextFloat() - 0.5f) * 0.45f,
                )
                delay(Random.nextLong(900L, 1_800L))
                ambientGaze = Offset.Zero
            }
        }
    }

    // Autonomous walking & playful moments around the room when awake & idle
    LaunchedEffect(isSleeping, currentRoom, stageSize) {
        while (isActive) {
            delay(Random.nextLong(4_200L, 7_800L))
            if (!isSleeping &&
                reaction is PetReaction.Idle &&
                !isPressed &&
                !isDraggingMove &&
                walkTarget == null &&
                stageSize.width > 0
            ) {
                if (Random.nextFloat() < 0.28f && currentRoom != PetRoom.BEDROOM) {
                    isPlayingSpin = true
                    spawnHeartAt(0f, -0.25f, symbolOverride = if (currentRoom == PetRoom.GAMES) "🎮" else "✨")
                    delay(950L)
                    isPlayingSpin = false
                } else {
                    val w = stageSize.width.toFloat()
                    val h = stageSize.height.toFloat()
                    val rx = w * (0.20f + Random.nextFloat() * 0.60f) - w / 2f
                    val ry = h * (0.56f + Random.nextFloat() * 0.20f) - h * 0.66f
                    walkTarget = clampFloorOffset(rx, ry, stageSize, pet.growthScale())
                }
            }
        }
    }

    // Smooth walking step loop toward walkTarget
    LaunchedEffect(walkTarget, isSleeping) {
        val target = walkTarget ?: run {
            isWalking = false
            return@LaunchedEffect
        }
        if (isSleeping) {
            walkTarget = null
            isWalking = false
            return@LaunchedEffect
        }
        isWalking = true
        while (isActive) {
            val dx = target.x - moveOffsetX
            val dy = target.y - moveOffsetY
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (dist < 6f) {
                moveOffsetX = target.x
                moveOffsetY = target.y
                walkTarget = null
                isWalking = false
                break
            }
            if (abs(dx) > 4f) {
                facingSign = if (dx >= 0f) 1f else -1f
            }
            val step = minOf(dist, 5.2f)
            moveOffsetX += (dx / dist) * step
            moveOffsetY += (dy / dist) * step
            walkPhase = (walkPhase + 0.34f) % (2f * PI.toFloat())
            // Occasionally spin gracefully while walking
            if (Random.nextFloat() < 0.014f && !isPlayingSpin) {
                isPlayingSpin = true
            }
            delay(16L)
        }
    }

    // Flight loop: glide across the room in soaring loops with wing flaps
    LaunchedEffect(reaction) {
        if (reaction is PetReaction.Flying) {
            val startX = moveOffsetX
            val startY = moveOffsetY
            val duration = 3_000L
            val startTime = System.currentTimeMillis()
            while (isActive && reaction is PetReaction.Flying) {
                val elapsed = System.currentTimeMillis() - startTime
                if (elapsed >= duration) break
                val t = (elapsed.toFloat() / duration).coerceIn(0f, 1f)
                // Smooth soaring sine path across the screen
                val flightSway = sin(t * 3f * PI.toFloat()) * (stageSize.width * 0.28f).coerceAtLeast(40f)
                moveOffsetX = startX + flightSway
                moveOffsetY = startY - sin(t * PI.toFloat()) * (stageSize.height * 0.30f).coerceAtLeast(60f)
                facingSign = if (flightSway >= 0f) 1f else -1f
                delay(16L)
            }
            moveOffsetY = startY
        }
    }

    // Two-way interactive ball pass when pet gets bored
    LaunchedEffect(currentRoom, isSleeping) {
        if (currentRoom == PetRoom.LIVING || currentRoom == PetRoom.GAMES) {
            while (isActive) {
                delay(2_000L)
                val now = System.currentTimeMillis()
                if (!isSleeping &&
                    reaction is PetReaction.Idle &&
                    !isWalking &&
                    now - lastBallInteractionMs > 8_000L
                ) {
                    lastBallInteractionMs = now
                    // Pouchi passes the ball toward the user!
                    toyBallRelX = 0.30f + Random.nextFloat() * 0.40f
                    toyBallRelY = 0.80f + Random.nextFloat() * 0.08f
                    spawnHeartAt(0f, -0.20f, symbolOverride = "⚽😃")
                    onPetBoredPassBall()
                }
            }
        }
    }

    // Sleep "Zzz" bubbles
    LaunchedEffect(isSleeping) {
        while (isSleeping) {
            delay(1_150L)
            particleCounter++
            particles.add(
                FloatingParticle(
                    id = particleCounter,
                    symbol = if (particleCounter % 2L == 0L) "💤" else "✨",
                    startX = Random.nextFloat() * 0.3f - 0.05f,
                    startY = -0.35f,
                )
            )
            if (particles.size > 12) particles.removeAt(0)
        }
    }

    // Star confetti when Pouchi grows
    LaunchedEffect(pet.level) {
        if (pet.level > 1L) {
            repeat(8) { idx ->
                particleCounter++
                particles.add(
                    FloatingParticle(
                        id = particleCounter,
                        symbol = if (idx % 2 == 0) "⭐" else "🎉",
                        startX = (idx - 3.5f) * 0.11f,
                        startY = -0.15f,
                    )
                )
            }
            if (particles.size > 18) particles.removeRange(0, particles.size - 18)
        }
    }

    val isActiveReaction = isSleeping || isPressed || isDraggingMove || isWalking || isPlayingSpin || reaction !is PetReaction.Idle
    val infiniteTransition = rememberInfiniteTransition(label = "pet_life")

    // Dynamic mood wave animates facial expressiveness subtly even when resting calmly!
    val moodWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "moodWave",
    )

    val reactionPhaseRaw by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "reactionPhase",
    )
    val reactionPhase = if (isActiveReaction) reactionPhaseRaw else 0f

    val breatheScaleRaw by infiniteTransition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.022f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSleeping) 2200 else 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )
    val breatheScale = if (isActiveReaction) breatheScaleRaw else 1f

    val chewPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 260, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "chew",
    )

    val talkBounce by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "talk",
    )

    val showerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shower",
    )

    val animatedGrowthScale by animateFloatAsState(
        targetValue = pet.growthScale(),
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 200f),
        label = "growthScale",
    )

    val depthScale by animateFloatAsState(
        targetValue = getDepthScale(moveOffsetY, stageSize),
        animationSpec = tween(durationMillis = 120),
        label = "depthScale",
    )

    val squishX by animateFloatAsState(
        targetValue = when {
            isPressed -> 1.08f
            isPlayingSpin -> 1.06f
            reaction is PetReaction.HappyPetting -> 1.05f
            reaction is PetReaction.GrowingUp -> 1.09f
            reaction is PetReaction.Eating -> 1.03f + chewPhase * 0.04f
            reaction is PetReaction.Talking -> 1.03f - talkBounce * 0.03f
            mood == PetMood.SAD || mood == PetMood.TIRED -> 1.02f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        label = "squishX",
    )

    val squishY by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.92f
            isPlayingSpin -> 1.06f
            reaction is PetReaction.HappyPetting -> 0.95f
            reaction is PetReaction.GrowingUp -> 1.09f
            reaction is PetReaction.Eating -> 0.97f - chewPhase * 0.03f
            reaction is PetReaction.Talking -> 0.98f + talkBounce * 0.04f
            mood == PetMood.SAD || mood == PetMood.TIRED -> 0.97f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        label = "squishY",
    )

    val dragTiltDeg by animateFloatAsState(
        targetValue = if (isDraggingMove) dragTiltTarget else 0f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 360f),
        label = "dragTiltDeg",
    )

    val pose = computePetPose(
        mood = mood,
        reaction = reaction,
        isSleeping = isSleeping,
        isPressed = isPressed,
        isWalking = isWalking,
        isPlayingSpin = isPlayingSpin,
        walkPhase = walkPhase,
        reactionPhase = reactionPhase,
        talkBounce = talkBounce,
        chewPhase = chewPhase,
    )

    val effectiveGaze = when {
        gazeOffset != Offset.Zero -> gazeOffset
        isWalking -> Offset(facingSign * 0.42f, 0.05f)
        isSleeping -> Offset.Zero
        mood == PetMood.SAD || mood == PetMood.TIRED -> Offset(ambientGaze.x * 0.4f, 0.25f)
        else -> ambientGaze
    }

    val currentBaseRadius = if (stageSize.width > 0 && stageSize.height > 0) {
        minOf(stageSize.width, stageSize.height) * 0.25f
    } else 0f
    val currentPetRadius = currentBaseRadius * animatedGrowthScale * depthScale
    val anchorShiftX = moveOffsetX
    val anchorShiftY = moveOffsetY + (stageSize.height * 0.16f) + (currentBaseRadius - currentPetRadius) * 0.42f

    Box(
        modifier = modifier
            .onSizeChanged { stageSize = it }
            .semantics { contentDescription = "${pet.name} - ${mood.labelFa}" }
            .pointerInput(pet.userId, pet.sleeping, pet.level, currentRoom, toyBallRelX, toyBallRelY) {
                detectTapGestures(
                    onPress = { offset ->
                        val hitBody = isPointOnPetBody(offset, stageSize, moveOffsetX, moveOffsetY, pet.growthScale())
                        if (hitBody) {
                            isPressed = true
                            val relX = ((offset.x / size.width.coerceAtLeast(1)) - 0.5f).coerceIn(-0.4f, 0.4f)
                            val relY = ((offset.y / size.height.coerceAtLeast(1)) - 0.5f).coerceIn(-0.4f, 0.4f)
                            gazeOffset = Offset(relX * 2f, relY * 2f)
                            tryAwaitRelease()
                            isPressed = false
                            gazeOffset = Offset.Zero
                        }
                    },
                    onTap = { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)

                        // 1. Tapping / Poking Pouchi's body -> Pouchi gets angry and cries!
                        if (isPointOnPetBody(offset, stageSize, moveOffsetX, moveOffsetY, pet.growthScale())) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            spawnHeartAt(
                                relativeX = 0f,
                                relativeY = -0.22f,
                                symbolOverride = "💢😢",
                            )
                            onPetPoked()
                            return@detectTapGestures
                        }

                        // 2. Interactive 3D Slide in Games Room
                        if (currentRoom == PetRoom.GAMES && offset.x < w * 0.40f && offset.y > h * 0.18f && offset.y < h * 0.62f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val targetX = w * 0.20f - w / 2f
                            val targetY = h * 0.54f - h * 0.66f
                            walkTarget = clampFloorOffset(targetX, targetY, stageSize, pet.growthScale())
                            spawnHeartAt(-0.25f, -0.15f, symbolOverride = "🛝✨")
                            onSlideTapped()
                            return@detectTapGestures
                        }

                        // 3. Interactive 3D Splash Pool in Games Room
                        if (currentRoom == PetRoom.GAMES && offset.x > w * 0.52f && offset.y > h * 0.48f && offset.y < h * 0.88f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val targetX = w * 0.72f - w / 2f
                            val targetY = h * 0.62f - h * 0.66f
                            walkTarget = clampFloorOffset(targetX, targetY, stageSize, pet.growthScale())
                            spawnHeartAt(0.25f, -0.10f, symbolOverride = "🏊‍♂️💦")
                            onPoolTapped()
                            return@detectTapGestures
                        }

                        // 4. Two-Way Toy Ball: User passes ball to Pouchi, Pouchi intercepts and kicks it back!
                        val ballCenter = Offset(w * toyBallRelX, h * toyBallRelY)
                        if ((currentRoom == PetRoom.LIVING || currentRoom == PetRoom.GAMES) &&
                            hypot((offset.x - ballCenter.x).toDouble(), (offset.y - ballCenter.y).toDouble()) < 58.0
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            lastBallInteractionMs = System.currentTimeMillis()
                            // Pass ball towards Pouchi's feet
                            val petRelX = ((w / 2f + moveOffsetX) / w).coerceIn(0.18f, 0.82f)
                            val petRelY = ((h * 0.66f + moveOffsetY + currentPetRadius * 0.6f) / h).coerceIn(0.55f, 0.88f)
                            toyBallRelX = petRelX
                            toyBallRelY = petRelY
                            spawnHeartAt(0f, -0.20f, symbolOverride = "⚽✨", isCoinHeart = true, coinLabel = "+۲🪙")
                            onBallFlingToPet()
                            // Pouchi does a playful return kick!
                            scope.launch {
                                delay(450L)
                                isPlayingSpin = true
                                delay(220L)
                                toyBallRelX = if (petRelX > 0.5f) 0.22f + Random.nextFloat() * 0.18f else 0.66f + Random.nextFloat() * 0.18f
                                toyBallRelY = 0.78f + Random.nextFloat() * 0.08f
                            }
                            return@detectTapGestures
                        }

                        // 5. Tapping kitchen / bathroom / bedroom furniture area opens room action directly
                        if (currentRoom != PetRoom.LIVING && currentRoom != PetRoom.GAMES && offset.y < h * 0.48f) {
                            onRoomPropTapped(currentRoom)
                            return@detectTapGestures
                        }

                        // 6. Tap anywhere on the room floor -> Pouchi walks gracefully to that spot!
                        if (!isSleeping) {
                            val rawOffsetX = offset.x - w / 2f
                            val rawOffsetY = offset.y - h * 0.66f
                            walkTarget = clampFloorOffset(rawOffsetX, rawOffsetY, stageSize, pet.growthScale())
                            spawnHeartAt(
                                relativeX = ((offset.x - (w / 2f + moveOffsetX)) / (w * 0.5f)).coerceIn(-0.45f, 0.45f),
                                relativeY = 0.20f,
                                symbolOverride = "🐾",
                            )
                        }
                    },
                    onDoubleTap = { offset ->
                        // Double-tapping Pouchi launches 3D flight mode!
                        if (isPointOnPetBody(offset, stageSize, moveOffsetX, moveOffsetY, pet.growthScale()) && !isSleeping) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            spawnHeartAt(0f, -0.35f, symbolOverride = "🚀✨")
                            onFlyStarted()
                        }
                    }
                )
            }
            .pointerInput(pet.userId, pet.level) {
                var rubDist = 0f
                var startedOnBody = false
                detectDragGestures(
                    onDragStart = { startOffset ->
                        startedOnBody = isPointOnPetBody(startOffset, stageSize, moveOffsetX, moveOffsetY, pet.growthScale())
                        if (startedOnBody) {
                            isPressed = true
                            rubDist = 0f
                            walkTarget = null
                            isWalking = false
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        isPressed = false
                        isDraggingMove = false
                        dragTiltTarget = 0f
                        gazeOffset = Offset.Zero
                        rubDist = 0f
                        startedOnBody = false
                    },
                    onDragCancel = {
                        isPressed = false
                        isDraggingMove = false
                        dragTiltTarget = 0f
                        gazeOffset = Offset.Zero
                        rubDist = 0f
                        startedOnBody = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val overBody = isPointOnPetBody(
                            point = change.position,
                            size = stageSize,
                            xOffset = moveOffsetX,
                            yOffset = moveOffsetY,
                            growthScale = pet.growthScale(),
                        )
                        if (startedOnBody && overBody) {
                            // Direct finger rubbing on Pouchi's body = gentle petting + hearts & coins!
                            isPressed = true
                            val relX = ((change.position.x - (size.width / 2f + moveOffsetX)) / (size.width.coerceAtLeast(1) * 0.5f)).coerceIn(-0.50f, 0.50f)
                            val relY = ((change.position.y - (size.height * 0.60f + moveOffsetY)) / (size.height.coerceAtLeast(1) * 0.5f)).coerceIn(-0.50f, 0.40f)
                            gazeOffset = Offset(relX * 1.4f, relY * 1.4f)
                            rubDist += dragAmount.getDistance()
                            if (rubDist >= 30f) {
                                rubDist = 0f
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                spawnHeartAt(
                                    relativeX = (relX + (Random.nextFloat() - 0.5f) * 0.25f).coerceIn(-0.50f, 0.50f),
                                    relativeY = (relY - 0.14f).coerceIn(-0.50f, 0.15f),
                                    isCoinHeart = true,
                                    coinLabel = "+۳🪙",
                                )
                                onPetStroked()
                            }
                        } else if (startedOnBody && !overBody) {
                            // Dragging smoothly outside body silhouette moves Pouchi around!
                            isDraggingMove = true
                            val clamped = clampFloorOffset(
                                x = moveOffsetX + dragAmount.x,
                                y = moveOffsetY + dragAmount.y,
                                size = stageSize,
                                growthScale = pet.growthScale(),
                            )
                            moveOffsetX = clamped.x
                            moveOffsetY = clamped.y
                            if (abs(dragAmount.x) > 1.5f) {
                                facingSign = if (dragAmount.x >= 0f) 1f else -1f
                            }
                            dragTiltTarget = (dragAmount.x * 0.45f).coerceIn(-9f, 9f)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        LaunchedEffect(isPlayingSpin) {
            if (isPlayingSpin) {
                delay(1_050L)
                isPlayingSpin = false
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val baseRadius = minOf(w, h) * 0.25f
            val petRadius = baseRadius * animatedGrowthScale * depthScale
            val defaultCenterY = h * 0.66f + (baseRadius - petRadius) * 0.42f
            val baseCenter = Offset(
                x = w / 2f + moveOffsetX,
                y = defaultCenterY + moveOffsetY,
            )
            val animatedCenter = Offset(
                x = baseCenter.x,
                y = baseCenter.y + pose.bodyBobYFactor * petRadius,
            )

            // Interactive floor toy ball in Living & Games rooms
            if (currentRoom == PetRoom.LIVING || currentRoom == PetRoom.GAMES) {
                val ballCenter = Offset(w * toyBallRelX, h * toyBallRelY)
                val ballR = minOf(w, h) * 0.044f
                drawOval(
                    color = Color.Black.copy(alpha = 0.18f),
                    topLeft = Offset(ballCenter.x - ballR * 0.9f, ballCenter.y + ballR * 0.72f),
                    size = Size(ballR * 1.8f, ballR * 0.45f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFD54F), Color(0xFFFF7043), Color(0xFFD84315)),
                        center = Offset(ballCenter.x - ballR * 0.28f, ballCenter.y - ballR * 0.28f),
                        radius = ballR * 1.3f,
                    ),
                    radius = ballR,
                    center = ballCenter,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.45f),
                    radius = ballR * 0.24f,
                    center = Offset(ballCenter.x - ballR * 0.30f, ballCenter.y - ballR * 0.30f),
                )
            }

            // Soft 3D ground contact shadow beneath Pouchi
            val jumpLift = (-pose.bodyBobYFactor).coerceAtLeast(0f) * 1.3f
            val liftFactor = (((-moveOffsetY) / (h * 0.35f).coerceAtLeast(1f)) + jumpLift).coerceIn(0f, 1f)
            val shadowY = defaultCenterY + moveOffsetY + petRadius * 0.84f
            val shadowWidth = petRadius * 1.56f * (1f - liftFactor * 0.25f)
            val shadowAlpha = (if (isSleeping) 0.30f else 0.17f) * (1f - liftFactor * 0.38f)
            drawOval(
                color = Color.Black.copy(alpha = shadowAlpha),
                topLeft = Offset(baseCenter.x - shadowWidth / 2f, shadowY),
                size = Size(shadowWidth, petRadius * 0.26f),
            )

            // Listening pulse rings
            if (reaction is PetReaction.Listening) {
                for (ring in 0..2) {
                    val phase = (showerPhase + ring * 0.33f) % 1f
                    val ringRadius = petRadius * (1.02f + phase * 0.58f)
                    val ringAlpha = (1f - phase) * 0.45f
                    drawCircle(
                        color = Color(0xFF26C6DA).copy(alpha = ringAlpha),
                        radius = ringRadius,
                        center = animatedCenter,
                        style = Stroke(width = petRadius * 0.04f),
                    )
                }
            }

            // Cozy sleeping blanket
            if (isSleeping) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF7986CB), Color(0xFF4C5AA8))
                    ),
                    topLeft = Offset(animatedCenter.x - petRadius * 0.92f, animatedCenter.y + petRadius * 0.26f),
                    size = Size(petRadius * 1.84f, petRadius * 0.68f),
                    cornerRadius = CornerRadius(petRadius * 0.34f, petRadius * 0.34f),
                )
            }

            rotate(degrees = dragTiltDeg + pose.bodySwayDeg, pivot = animatedCenter) {
                scale(
                    scaleX = squishX * breatheScale,
                    scaleY = squishY * (2f - breatheScale),
                    pivot = Offset(animatedCenter.x, animatedCenter.y + petRadius * 0.72f),
                ) {
                    // 1. 3D Sweeping Dragon Tail
                    drawDragonTail3D(
                        center = animatedCenter,
                        petRadius = petRadius,
                        skin = skin,
                        pose = pose,
                        facingSign = facingSign,
                    )

                    // 2. Translucent 3D Scalloped Wings
                    drawDragonWings3D(
                        center = animatedCenter,
                        petRadius = petRadius,
                        skin = skin,
                        pose = pose,
                    )

                    // 3. Elfin Dragon Ear-Fins & Curved Ivory Horns
                    drawDragonHornsAndEars3D(
                        center = animatedCenter,
                        petRadius = petRadius,
                        skin = skin,
                        pose = pose,
                    )

                    // 4. Articulated Striding 3D Dragon Feet
                    drawPetFeet3D(
                        center = animatedCenter,
                        petRadius = petRadius,
                        skin = skin,
                        pose = pose,
                    )

                    // 5. Harmonious 3D Sculpted Baby Dragon Head, Neck & Pear Torso
                    drawDragonTorsoAndHead3D(
                        center = animatedCenter,
                        petRadius = petRadius,
                        skin = skin,
                    )

                    // 6. Equipped Clothing Outfit
                    drawPetOutfit(
                        outfitId = pet.outfitId,
                        center = animatedCenter,
                        petRadius = petRadius,
                    )

                    // 7. Dirt smudges when needing a bath
                    if (pet.hygiene < 55L) {
                        val dirtAlpha = ((55L - pet.hygiene).toFloat() / 55f).coerceIn(0.15f, 0.70f)
                        val dirtColor = Color(0xFF6D4C41).copy(alpha = dirtAlpha)
                        drawOval(
                            color = dirtColor,
                            topLeft = Offset(animatedCenter.x - petRadius * 0.42f, animatedCenter.y + petRadius * 0.36f),
                            size = Size(petRadius * 0.22f, petRadius * 0.12f),
                        )
                        drawOval(
                            color = dirtColor,
                            topLeft = Offset(animatedCenter.x + petRadius * 0.18f, animatedCenter.y - petRadius * 0.56f),
                            size = Size(petRadius * 0.20f, petRadius * 0.11f),
                        )
                    }

                    // 8. Soft Rosy Kawaii Cheeks on Sculpted Head
                    val cheekY = animatedCenter.y - petRadius * 0.16f
                    val isCheekGlow = reaction is PetReaction.HappyPetting ||
                        reaction is PetReaction.GrowingUp ||
                        isPressed ||
                        mood == PetMood.HAPPY
                    val blushAlpha = when {
                        reaction is PetReaction.HappyPetting || isPressed -> 0.85f
                        mood == PetMood.HAPPY -> 0.68f
                        mood == PetMood.SAD || mood == PetMood.TIRED -> 0.28f
                        else -> 0.46f
                    }
                    drawOval(
                        color = skin.cheekColor.copy(alpha = blushAlpha),
                        topLeft = Offset(animatedCenter.x - petRadius * 0.48f, cheekY),
                        size = Size(petRadius * 0.22f, petRadius * 0.12f),
                    )
                    drawOval(
                        color = skin.cheekColor.copy(alpha = blushAlpha),
                        topLeft = Offset(animatedCenter.x + petRadius * 0.26f, cheekY),
                        size = Size(petRadius * 0.22f, petRadius * 0.12f),
                    )
                    if (isCheekGlow) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f),
                            radius = petRadius * 0.022f,
                            center = Offset(animatedCenter.x - petRadius * 0.39f, cheekY + petRadius * 0.04f),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f),
                            radius = petRadius * 0.022f,
                            center = Offset(animatedCenter.x + petRadius * 0.35f, cheekY + petRadius * 0.04f),
                        )
                    }

                    // 9. Expressive Crystal Eyes with Natural Blinking & Living Mood Wave
                    val eyeY = animatedCenter.y - petRadius * 0.34f
                    val eyeOffsetX = petRadius * 0.24f
                    val eyeRadius = petRadius * 0.148f
                    val isHappySquint = reaction is PetReaction.HappyPetting ||
                        reaction is PetReaction.GrowingUp ||
                        isPressed
                    val isExcited = mood == PetMood.HAPPY ||
                        reaction is PetReaction.AnticipatingFood ||
                        reaction is PetReaction.Talking ||
                        reaction is PetReaction.Listening

                    drawPetEye(
                        center = Offset(animatedCenter.x - eyeOffsetX, eyeY),
                        radius = eyeRadius,
                        isLeftEye = true,
                        isSleeping = isSleeping,
                        isHappySquint = isHappySquint,
                        isAngryCrying = reaction is PetReaction.AngryCrying,
                        isBlink = blinkClosed,
                        isSad = mood == PetMood.SAD,
                        isHungry = mood == PetMood.HUNGRY,
                        isTired = mood == PetMood.TIRED,
                        isDirty = mood == PetMood.DIRTY,
                        isExcited = isExcited,
                        moodWave = moodWave,
                        gaze = effectiveGaze,
                        outlineColor = Color(0xFF2D1E16),
                    )
                    drawPetEye(
                        center = Offset(animatedCenter.x + eyeOffsetX, eyeY),
                        radius = eyeRadius,
                        isLeftEye = false,
                        isSleeping = isSleeping,
                        isHappySquint = isHappySquint,
                        isAngryCrying = reaction is PetReaction.AngryCrying,
                        isBlink = blinkClosed,
                        isSad = mood == PetMood.SAD,
                        isHungry = mood == PetMood.HUNGRY,
                        isTired = mood == PetMood.TIRED,
                        isDirty = mood == PetMood.DIRTY,
                        isExcited = isExcited,
                        moodWave = moodWave,
                        gaze = effectiveGaze,
                        outlineColor = Color(0xFF2D1E16),
                    )

                    // 10. Cute Snout Nostrils & Living Dynamic Mouth
                    drawDragonSnoutDetails(
                        center = animatedCenter,
                        petRadius = petRadius,
                        outlineColor = Color(0xFF2D1E16),
                    )
                    drawPetMouth(
                        center = Offset(animatedCenter.x, animatedCenter.y - petRadius * 0.07f),
                        petRadius = petRadius,
                        reaction = reaction,
                        mood = mood,
                        isSleeping = isSleeping,
                        isPressed = isPressed,
                        chewPhase = chewPhase,
                        talkBounce = talkBounce,
                        reactionPhase = reactionPhase,
                        moodWave = moodWave,
                    )

                    // 11. Articulated 3D Dragon Forearms
                    drawPetArms3D(
                        center = animatedCenter,
                        petRadius = petRadius,
                        skin = skin,
                        pose = pose,
                    )

                    // 12. Head/Neck Accessories
                    drawPetAccessory(
                        accessoryId = pet.accessoryId,
                        center = animatedCenter,
                        petRadius = petRadius,
                        eyeY = eyeY,
                        eyeOffsetX = eyeOffsetX,
                        eyeRadius = eyeRadius,
                    )

                    // 13. Bath Soap Foam Bubbles
                    if (bathFoamLevel > 0.02f) {
                        val bubbleSpots = listOf(
                            Triple(-0.42f, -0.34f, 0.16f),
                            Triple(0.38f, -0.30f, 0.15f),
                            Triple(0.02f, -0.74f, 0.18f),
                            Triple(-0.48f, 0.22f, 0.18f),
                            Triple(0.46f, 0.24f, 0.17f),
                            Triple(-0.16f, 0.48f, 0.20f),
                            Triple(0.20f, 0.46f, 0.18f),
                            Triple(0.0f, 0.05f, 0.14f),
                        )
                        val visibleCount = (bubbleSpots.size * bathFoamLevel.coerceIn(0f, 1f))
                            .roundToInt()
                            .coerceAtLeast(1)
                        bubbleSpots.take(visibleCount).forEach { (rx, ry, rr) ->
                            val bx = animatedCenter.x + petRadius * rx
                            val by = animatedCenter.y + petRadius * ry
                            val br = petRadius * rr * (0.7f + 0.3f * bathFoamLevel)
                            drawCircle(
                                color = Color.White.copy(alpha = 0.88f),
                                radius = br,
                                center = Offset(bx, by),
                            )
                            drawCircle(
                                color = Color(0xFF80DEEA).copy(alpha = 0.55f),
                                radius = br,
                                center = Offset(bx, by),
                                style = Stroke(width = 2.5f),
                            )
                        }
                    }
                }
            }

            // Shower stream drops
            if (isShowering) {
                for (col in -3..3) {
                    val sx = animatedCenter.x + col * petRadius * 0.24f
                    for (row in 0..4) {
                        val frac = ((row * 0.20f) + showerPhase) % 1f
                        val sy = (animatedCenter.y - petRadius * 1.40f) + frac * (petRadius * 2.3f)
                        drawLine(
                            color = Color(0xFF4FC3F7).copy(alpha = 0.82f),
                            start = Offset(sx, sy),
                            end = Offset(sx, sy + petRadius * 0.16f),
                            strokeWidth = 5f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }

        // Floating hearts / sparkles / Zzz particles (no emotional text boxes!)
        particles.forEach { particle ->
            FloatingParticleItem(
                particle = particle,
                anchorShiftX = anchorShiftX,
                anchorShiftY = anchorShiftY,
                onTapCoinHeart = {
                    if (particle.isCoinHeart) {
                        onHeartTapped()
                        particles.removeAll { it.id == particle.id }
                        spawnHeartAt(particle.startX, particle.startY - 0.1f, symbolOverride = "🪙+۲")
                    }
                },
                onFinished = { particles.removeAll { it.id == particle.id } },
            )
        }

        // Food near Pouchi's mouth when anticipating / eating
        when (reaction) {
            is PetReaction.AnticipatingFood -> {
                Text(
                    text = reaction.emoji,
                    fontSize = 36.sp,
                    modifier = Modifier.offset {
                        IntOffset(
                            x = anchorShiftX.roundToInt(),
                            y = (anchorShiftY - currentPetRadius * 0.05f).roundToInt(),
                        )
                    },
                )
            }
            is PetReaction.Eating -> {
                Text(
                    text = reaction.emoji,
                    fontSize = 32.sp,
                    modifier = Modifier.offset {
                        IntOffset(
                            x = anchorShiftX.roundToInt(),
                            y = (anchorShiftY - currentPetRadius * 0.10f - (chewPhase * 12f)).roundToInt(),
                        )
                    },
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun FloatingParticleItem(
    particle: FloatingParticle,
    anchorShiftX: Float,
    anchorShiftY: Float,
    onTapCoinHeart: () -> Unit,
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(particle.id) {
        progress.animateTo(
            1f,
            animationSpec = tween(
                durationMillis = if (particle.isCoinHeart) 1450 else 1050,
                easing = FastOutSlowInEasing,
            ),
        )
        onFinished()
    }
    val p = progress.value
    val driftX = sin(p * 5f) * 16f
    val alpha = (1f - p * 0.9f).coerceIn(0f, 1f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (anchorShiftX + (particle.startX * 260f) + driftX).roundToInt(),
                    y = (anchorShiftY + (particle.startY * 220f) - p * 185f).roundToInt(),
                )
            }
            .then(
                if (particle.isCoinHeart) {
                    Modifier.clickable(onClick = onTapCoinHeart)
                } else {
                    Modifier
                }
            ),
    ) {
        Text(
            text = particle.symbol,
            fontSize = (22 + (1f - p) * 7).sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = alpha),
        )
        if (!particle.coinLabel.isNullOrBlank()) {
            Text(
                text = particle.coinLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = CoinGold.copy(alpha = alpha),
            )
        }
    }
}
