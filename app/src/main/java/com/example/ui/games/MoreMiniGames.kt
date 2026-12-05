package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MiniGameType
import com.example.model.PetSkin
import com.example.ui.theme.CoinGold
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

// -----------------------------------------------------------------------------
// 4. BUBBLE POP (حباب‌ترکونی)
// -----------------------------------------------------------------------------

private enum class BubbleKind { NORMAL, GOLD_COIN, SPIKY }

private data class FloatingBubble(
    val id: Long,
    var x: Float,
    var y: Float,
    val radiusFrac: Float,
    val speed: Float,
    val kind: BubbleKind,
    val color: Color,
)

@Composable
internal fun BubblePopMiniGame(
    onExit: () -> Unit,
    onComplete: (Long, Long) -> Unit,
) {
    var timeLeftSec by remember { mutableIntStateOf(25) }
    var lives by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var coinsEarned by remember { mutableLongStateOf(0L) }
    var isFinished by remember { mutableStateOf(false) }
    var roundSeed by remember { mutableIntStateOf(0) }
    var frameTick by remember { mutableLongStateOf(0L) }
    val bubbles = remember { mutableStateListOf<FloatingBubble>() }
    var nextId by remember { mutableLongStateOf(1L) }

    val palette = remember {
        listOf(
            Color(0xFF4DD0E1),
            Color(0xFFF06292),
            Color(0xFFBA68C8),
            Color(0xFF81C784),
        )
    }

    LaunchedEffect(roundSeed) {
        bubbles.clear()
        frameTick = 0L
        timeLeftSec = 25
        lives = 3
        score = 0
        coinsEarned = 0L
        isFinished = false

        var spawnAccum = 0L
        var secAccum = 0L
        val frameMs = 16L
        while (!isFinished) {
            delay(frameMs)
            spawnAccum += frameMs
            secAccum += frameMs
            if (secAccum >= 1000L) {
                secAccum = 0L
                timeLeftSec--
                if (timeLeftSec <= 0) {
                    isFinished = true
                    break
                }
            }
            if (spawnAccum >= 430L) {
                spawnAccum = 0L
                val roll = Random.nextFloat()
                val kind = when {
                    roll < 0.16f -> BubbleKind.SPIKY
                    roll < 0.45f -> BubbleKind.GOLD_COIN
                    else -> BubbleKind.NORMAL
                }
                bubbles.add(
                    FloatingBubble(
                        id = nextId++,
                        x = Random.nextFloat().coerceIn(0.12f, 0.88f),
                        y = 1.08f,
                        radiusFrac = if (kind == BubbleKind.GOLD_COIN) 0.068f else 0.078f,
                        speed = 0.0055f + Random.nextFloat() * 0.0045f,
                        kind = kind,
                        color = palette.random(),
                    )
                )
            }

            val iter = bubbles.listIterator()
            while (iter.hasNext()) {
                val b = iter.next()
                b.y -= b.speed
                if (b.y < -0.10f) {
                    iter.remove()
                }
            }
            frameTick++
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(
            title = MiniGameType.BUBBLE_POP.titleFa,
            coinsEarned = coinsEarned,
            extraStat = "⏱ ${timeLeftSec}ث",
            lives = lives,
            onExit = onExit,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFE0F7FA), Color(0xFFB2EBF2), Color(0xFF80DEEA))
                    )
                )
                .pointerInput(isFinished) {
                    if (isFinished) return@pointerInput
                    detectTapGestures { tap ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val minDim = minOf(w, h)
                        val hit = bubbles.lastOrNull { b ->
                            val bx = b.x * w
                            val by = b.y * h
                            val br = b.radiusFrac * minDim * 1.25f
                            hypot(tap.x - bx, tap.y - by) <= br
                        }
                        if (hit != null) {
                            bubbles.remove(hit)
                            when (hit.kind) {
                                BubbleKind.NORMAL -> {
                                    score += 10
                                    coinsEarned += 2L
                                }
                                BubbleKind.GOLD_COIN -> {
                                    score += 25
                                    coinsEarned += 5L
                                }
                                BubbleKind.SPIKY -> {
                                    lives--
                                    if (lives <= 0) isFinished = true
                                }
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick
                val w = size.width
                val h = size.height
                val minDim = minOf(w, h)

                bubbles.forEach { b ->
                    val center = Offset(b.x * w, b.y * h)
                    val r = b.radiusFrac * minDim
                    when (b.kind) {
                        BubbleKind.NORMAL -> {
                            drawCircle(color = b.color.copy(alpha = 0.72f), radius = r, center = center)
                            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = r, center = center, style = Stroke(width = 3f))
                            drawCircle(color = Color.White.copy(alpha = 0.75f), radius = r * 0.24f, center = Offset(center.x - r * 0.35f, center.y - r * 0.35f))
                        }
                        BubbleKind.GOLD_COIN -> {
                            drawCircle(color = CoinGold.copy(alpha = 0.88f), radius = r, center = center)
                            drawCircle(color = Color(0xFFFFF59D), radius = r * 0.56f, center = center)
                            drawCircle(color = Color.White, radius = r, center = center, style = Stroke(width = 3.5f))
                        }
                        BubbleKind.SPIKY -> {
                            drawCircle(color = Color(0xFF37474F), radius = r, center = center)
                            drawCircle(color = Color(0xFFFF5252), radius = r * 0.32f, center = center)
                        }
                    }
                }
            }

            if (!isFinished) {
                Text(
                    text = "حباب‌های رنگی و طلایی رو بترکون! تیره رو نزن!",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF006064),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp),
                )
            }

            if (isFinished) {
                val finalCoins = coinsEarned.coerceAtLeast(8L)
                val finalXp = (15L + finalCoins / 2L).coerceAtMost(65L)
                GameFinishedOverlay(
                    scoreText = "امتیاز: $score",
                    coinsEarned = finalCoins,
                    xpEarned = finalXp,
                    onReplay = { roundSeed++ },
                    onClaimAndExit = { onComplete(finalCoins, finalXp) },
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 5. CRITTER TAP (موش‌کوبی سریع)
// -----------------------------------------------------------------------------

private enum class BurrowSlotKind { EMPTY, CRITTER, STAR, BOMB }

@Composable
internal fun CritterTapMiniGame(
    onExit: () -> Unit,
    onComplete: (Long, Long) -> Unit,
) {
    var timeLeftSec by remember { mutableIntStateOf(25) }
    var lives by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var coinsEarned by remember { mutableLongStateOf(0L) }
    var isFinished by remember { mutableStateOf(false) }
    var roundSeed by remember { mutableIntStateOf(0) }
    val slots = remember { mutableStateListOf(*Array(9) { BurrowSlotKind.EMPTY }) }

    LaunchedEffect(roundSeed) {
        for (i in 0..8) slots[i] = BurrowSlotKind.EMPTY
        timeLeftSec = 25
        lives = 3
        score = 0
        coinsEarned = 0L
        isFinished = false

        var stepAccum = 0L
        var secAccum = 0L
        while (!isFinished) {
            delay(100L)
            stepAccum += 100L
            secAccum += 100L
            if (secAccum >= 1000L) {
                secAccum = 0L
                timeLeftSec--
                if (timeLeftSec <= 0) {
                    isFinished = true
                    break
                }
            }
            if (stepAccum >= 650L) {
                stepAccum = 0L
                // Clear old slots and spawn 2-3 new targets
                for (i in 0..8) slots[i] = BurrowSlotKind.EMPTY
                val count = Random.nextInt(2, 4)
                val chosen = (0..8).shuffled().take(count)
                chosen.forEach { idx ->
                    val roll = Random.nextFloat()
                    slots[idx] = when {
                        roll < 0.18f -> BurrowSlotKind.BOMB
                        roll < 0.42f -> BurrowSlotKind.STAR
                        else -> BurrowSlotKind.CRITTER
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(
            title = MiniGameType.CRITTER_TAP.titleFa,
            coinsEarned = coinsEarned,
            extraStat = "⏱ ${timeLeftSec}ث",
            lives = lives,
            onExit = onExit,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFF8E1), Color(0xFFFFE082))
                    )
                )
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "سریع روی 🐹 و ⭐ بزن، مراقب 💣 باش!",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF5D4037),
                    fontWeight = FontWeight.Bold,
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(9) { idx ->
                        val slot = slots[idx]
                        Surface(
                            onClick = {
                                if (isFinished || slot == BurrowSlotKind.EMPTY) return@Surface
                                slots[idx] = BurrowSlotKind.EMPTY
                                when (slot) {
                                    BurrowSlotKind.CRITTER -> {
                                        score += 15
                                        coinsEarned += 3L
                                    }
                                    BurrowSlotKind.STAR -> {
                                        score += 30
                                        coinsEarned += 6L
                                    }
                                    BurrowSlotKind.BOMB -> {
                                        lives--
                                        if (lives <= 0) isFinished = true
                                    }
                                    BurrowSlotKind.EMPTY -> Unit
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            color = when (slot) {
                                BurrowSlotKind.EMPTY -> Color(0xFF8D6E63).copy(alpha = 0.25f)
                                BurrowSlotKind.BOMB -> Color(0xFFFFEBEE)
                                BurrowSlotKind.STAR -> Color(0xFFFFFDE7)
                                BurrowSlotKind.CRITTER -> Color.White
                            },
                            shadowElevation = if (slot == BurrowSlotKind.EMPTY) 0.dp else 4.dp,
                            modifier = Modifier.aspectRatio(1f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                val emoji = when (slot) {
                                    BurrowSlotKind.EMPTY -> "🕳️"
                                    BurrowSlotKind.CRITTER -> "🐹"
                                    BurrowSlotKind.STAR -> "⭐"
                                    BurrowSlotKind.BOMB -> "💣"
                                }
                                Text(
                                    text = emoji,
                                    fontSize = if (slot == BurrowSlotKind.EMPTY) 26.sp else 38.sp,
                                )
                            }
                        }
                    }
                }
            }

            if (isFinished) {
                val finalCoins = coinsEarned.coerceAtLeast(8L)
                val finalXp = (15L + finalCoins / 2L).coerceAtMost(65L)
                GameFinishedOverlay(
                    scoreText = "امتیاز: $score",
                    coinsEarned = finalCoins,
                    xpEarned = finalXp,
                    onReplay = { roundSeed++ },
                    onClaimAndExit = { onComplete(finalCoins, finalXp) },
                )
            }
        }
    }
}


