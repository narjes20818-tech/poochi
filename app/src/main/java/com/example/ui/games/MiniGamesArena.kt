package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MiniGameType
import com.example.model.PetCatalog
import com.example.model.PetProfile
import com.example.model.PetSkin
import com.example.ui.theme.CoinGold
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

@Composable
fun GamesHubPanel(
    onLaunchGame: (MiniGameType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "بازی کن، سکه جمع کن و برای پوچی خوراک و پوشاک بخر!",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "${MiniGameType.entries.size} بازی",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(MiniGameType.entries, key = { it.name }) { game ->
                    Surface(
                        onClick = { onLaunchGame(game) },
                        shape = RoundedCornerShape(22.dp),
                        color = game.accentColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .width(154.dp)
                            .testTag("launch_game_${game.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(game.emoji, fontSize = 28.sp)
                                Surface(
                                    shape = CircleShape,
                                    color = game.accentColor,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = game.titleFa,
                                        tint = Color.White,
                                        modifier = Modifier
                                            .padding(4.dp)
                                            .size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = game.titleFa,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = game.subtitleFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MiniGameScreenOverlay(
    gameType: MiniGameType,
    pet: PetProfile,
    onExit: () -> Unit,
    onGameComplete: (coinsEarned: Long, xpEarned: Long) -> Unit,
) {
    BackHandler(onBack = onExit)
    val skin = remember(pet.skinId) { PetCatalog.findSkin(pet.skinId) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        when (gameType) {
            MiniGameType.FOOD_DROP -> FoodDropMiniGame(
                skin = skin,
                onExit = onExit,
                onComplete = onGameComplete,
            )
            MiniGameType.SKY_JUMP -> SkyJumpMiniGame(
                skin = skin,
                onExit = onExit,
                onComplete = onGameComplete,
            )
            MiniGameType.MEMORY_MATCH -> MemoryMatchMiniGame(
                onExit = onExit,
                onComplete = onGameComplete,
            )
            MiniGameType.BUBBLE_POP -> BubblePopMiniGame(
                onExit = onExit,
                onComplete = onGameComplete,
            )
            MiniGameType.CRITTER_TAP -> CritterTapMiniGame(
                onExit = onExit,
                onComplete = onGameComplete,
            )
        }
    }
}

// -----------------------------------------------------------------------------
// 1. FOOD & COIN DROP CATCHER (میوه‌چین)
// -----------------------------------------------------------------------------

private enum class DropKind { FRUIT, COIN, BOMB }

private data class FallingDrop(
    val id: Long,
    var x: Float,
    var y: Float,
    val speed: Float,
    val kind: DropKind,
)

@Composable
private fun FoodDropMiniGame(
    skin: PetSkin,
    onExit: () -> Unit,
    onComplete: (Long, Long) -> Unit,
) {
    var playerX by remember { mutableFloatStateOf(0.5f) }
    var timeLeftSec by remember { mutableIntStateOf(30) }
    var lives by remember { mutableIntStateOf(3) }
    var coinsEarned by remember { mutableLongStateOf(0L) }
    var score by remember { mutableIntStateOf(0) }
    var isFinished by remember { mutableStateOf(false) }
    var roundSeed by remember { mutableIntStateOf(0) }
    var frameTick by remember { mutableLongStateOf(0L) }
    val drops = remember { mutableStateListOf<FallingDrop>() }
    var nextId by remember { mutableLongStateOf(1L) }

    LaunchedEffect(roundSeed) {
        drops.clear()
        frameTick = 0L
        timeLeftSec = 30
        lives = 3
        coinsEarned = 0L
        score = 0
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
            if (spawnAccum >= 850L) {
                spawnAccum = 0L
                val roll = Random.nextFloat()
                val kind = when {
                    roll < 0.18f -> DropKind.BOMB
                    roll < 0.55f -> DropKind.COIN
                    else -> DropKind.FRUIT
                }
                drops.add(
                    FallingDrop(
                        id = nextId++,
                        x = Random.nextFloat().coerceIn(0.08f, 0.92f),
                        y = -0.05f,
                        speed = 0.0032f + Random.nextFloat() * 0.0024f,
                        kind = kind,
                    )
                )
            }

            val iter = drops.listIterator()
            while (iter.hasNext()) {
                val item = iter.next()
                item.y += item.speed
                val caught = item.y in 0.78f..0.90f && abs(item.x - playerX) < 0.12f
                if (caught) {
                    iter.remove()
                    when (item.kind) {
                        DropKind.FRUIT -> {
                            score += 10
                            coinsEarned += 2L
                        }
                        DropKind.COIN -> {
                            score += 20
                            coinsEarned += 5L
                        }
                        DropKind.BOMB -> {
                            lives--
                            if (lives <= 0) {
                                isFinished = true
                            }
                        }
                    }
                } else if (item.y > 1.05f) {
                    iter.remove()
                }
            }
            frameTick++
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(
            title = MiniGameType.FOOD_DROP.titleFa,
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
                        listOf(Color(0xFFFFF3E0), Color(0xFFFFE0B2))
                    )
                )
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        playerX = (change.position.x / size.width).coerceIn(0.1f, 0.9f)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        playerX = (offset.x / size.width).coerceIn(0.1f, 0.9f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick
                val w = size.width
                val h = size.height

                // Draw falling items
                drops.forEach { item ->
                    val cx = item.x * w
                    val cy = item.y * h
                    when (item.kind) {
                        DropKind.FRUIT -> {
                            drawCircle(color = Color(0xFFE53935), radius = 24f, center = Offset(cx, cy))
                            drawCircle(color = Color(0xFF66BB6A), radius = 8f, center = Offset(cx + 6f, cy - 22f))
                        }
                        DropKind.COIN -> {
                            drawCircle(color = CoinGold, radius = 24f, center = Offset(cx, cy))
                            drawCircle(color = Color(0xFFFFF176), radius = 14f, center = Offset(cx, cy))
                        }
                        DropKind.BOMB -> {
                            drawCircle(color = Color(0xFF263238), radius = 24f, center = Offset(cx, cy))
                            drawCircle(color = Color(0xFFFF5722), radius = 8f, center = Offset(cx + 14f, cy - 20f))
                        }
                    }
                }

                // Draw Pouchi catcher
                drawMiniPouchi(
                    center = Offset(playerX * w, h * 0.85f),
                    radius = minOf(w, h) * 0.085f,
                    skin = skin,
                )
            }

            if (!isFinished) {
                Text(
                    text = "پوچی رو به چپ و راست بکش!",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF6D4C41),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp),
                )
            }

            if (isFinished) {
                GameFinishedOverlay(
                    scoreText = "امتیاز: $score",
                    coinsEarned = coinsEarned.coerceAtLeast(6L),
                    xpEarned = (15L + coinsEarned / 2L).coerceAtMost(60L),
                    onReplay = { roundSeed++ },
                    onClaimAndExit = {
                        onComplete(coinsEarned.coerceAtLeast(6L), (15L + coinsEarned / 2L).coerceAtMost(60L))
                    },
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 2. SKY JUMP (پرش آسمانی)
// -----------------------------------------------------------------------------

private data class CloudPlatform(
    var x: Float,
    var y: Float,
    val width: Float,
    var isSpring: Boolean,
    var hasCoin: Boolean,
)

@Composable
private fun SkyJumpMiniGame(
    skin: PetSkin,
    onExit: () -> Unit,
    onComplete: (Long, Long) -> Unit,
) {
    var playerX by remember { mutableFloatStateOf(0.5f) }
    var playerY by remember { mutableFloatStateOf(0.75f) }
    var velY by remember { mutableFloatStateOf(-0.025f) }
    var heightScore by remember { mutableIntStateOf(0) }
    var coinsCollected by remember { mutableLongStateOf(0L) }
    var isFinished by remember { mutableStateOf(false) }
    var roundSeed by remember { mutableIntStateOf(0) }
    var frameTick by remember { mutableLongStateOf(0L) }
    val platforms = remember { mutableStateListOf<CloudPlatform>() }

    LaunchedEffect(roundSeed) {
        platforms.clear()
        frameTick = 0L
        playerX = 0.5f
        playerY = 0.72f
        velY = -0.028f
        heightScore = 0
        coinsCollected = 0L
        isFinished = false

        // Base safety platform + vertical cloud ladder
        platforms.add(CloudPlatform(x = 0.5f, y = 0.88f, width = 0.34f, isSpring = false, hasCoin = false))
        for (i in 1..9) {
            platforms.add(
                CloudPlatform(
                    x = Random.nextFloat().coerceIn(0.15f, 0.85f),
                    y = 0.88f - i * 0.11f,
                    width = 0.24f,
                    isSpring = i % 4 == 0,
                    hasCoin = i % 2 == 1,
                )
            )
        }

        while (!isFinished) {
            delay(16L)
            velY += 0.0011f // Gravity
            playerY += velY

            // Bounce on platforms while falling down
            if (velY > 0f) {
                for (plat in platforms) {
                    val onX = abs(playerX - plat.x) < (plat.width * 0.62f)
                    val onY = playerY in (plat.y - 0.045f)..(plat.y + 0.025f)
                    if (onX && onY) {
                        velY = if (plat.isSpring) -0.038f else -0.026f
                        if (plat.hasCoin) {
                            plat.hasCoin = false
                            coinsCollected += 4L
                        }
                        break
                    }
                }
            }

            // Camera scroll upward
            if (playerY < 0.42f && velY < 0f) {
                val shift = 0.42f - playerY
                playerY = 0.42f
                heightScore += (shift * 220f).toInt()
                platforms.forEach { it.y += shift }

                // Recycle platforms that fell off bottom
                var nextHighestY = platforms.minOfOrNull { it.y } ?: 0.2f
                platforms.forEach { plat ->
                    if (plat.y > 1.03f) {
                        nextHighestY -= 0.11f + Random.nextFloat() * 0.03f
                        plat.y = nextHighestY
                        plat.x = Random.nextFloat().coerceIn(0.14f, 0.86f)
                        plat.isSpring = Random.nextFloat() < 0.22f
                        plat.hasCoin = Random.nextFloat() < 0.55f
                    }
                }
            }

            if (playerY > 1.06f) {
                isFinished = true
            }
            frameTick++
        }
    }

    val totalCoins = (coinsCollected + (heightScore / 12L)).coerceAtLeast(8L)

    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(
            title = MiniGameType.SKY_JUMP.titleFa,
            coinsEarned = totalCoins,
            extraStat = "ارتفاع: $heightScore",
            lives = null,
            onExit = onExit,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF4FC3F7), Color(0xFFB3E5FC), Color(0xFFE1F5FE))
                    )
                )
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        playerX = (change.position.x / size.width).coerceIn(0.08f, 0.92f)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        playerX = (offset.x / size.width).coerceIn(0.08f, 0.92f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick
                val w = size.width
                val h = size.height

                platforms.forEach { plat ->
                    val px = plat.x * w
                    val py = plat.y * h
                    val pw = plat.width * w
                    drawRoundRect(
                        color = if (plat.isSpring) Color(0xFFFFCA28) else Color.White,
                        topLeft = Offset(px - pw / 2f, py),
                        size = Size(pw, 26f),
                        cornerRadius = CornerRadius(14f, 14f),
                    )
                    if (plat.hasCoin) {
                        drawCircle(
                            color = CoinGold,
                            radius = 18f,
                            center = Offset(px, py - 24f),
                        )
                    }
                }

                drawMiniPouchi(
                    center = Offset(playerX * w, playerY * h),
                    radius = minOf(w, h) * 0.075f,
                    skin = skin,
                )
            }

            if (!isFinished) {
                Text(
                    text = "انگشتت رو چپ و راست ببر تا روی ابرها بپری!",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF01579B),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp),
                )
            }

            if (isFinished) {
                GameFinishedOverlay(
                    scoreText = "رکورد ارتفاع: $heightScore",
                    coinsEarned = totalCoins,
                    xpEarned = (18L + totalCoins / 2L).coerceAtMost(70L),
                    onReplay = { roundSeed++ },
                    onClaimAndExit = {
                        onComplete(totalCoins, (18L + totalCoins / 2L).coerceAtMost(70L))
                    },
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 3. MEMORY MATCH (جفت‌یابی بامزه)
// -----------------------------------------------------------------------------

private data class MemoryCard(
    val id: Int,
    val emoji: String,
    val isFlipped: Boolean = false,
    val isMatched: Boolean = false,
)

@Composable
private fun MemoryMatchMiniGame(
    onExit: () -> Unit,
    onComplete: (Long, Long) -> Unit,
) {
    var roundSeed by remember { mutableIntStateOf(0) }
    var cards by remember(roundSeed) {
        val symbols = listOf("🍎", "🍰", "👑", "🎀", "🧪", "⭐")
        val deck = (symbols + symbols).shuffled().mapIndexed { index, s ->
            MemoryCard(id = index, emoji = s)
        }
        mutableStateOf(deck)
    }
    var firstSelectedId by remember(roundSeed) { mutableStateOf<Int?>(null) }
    var isChecking by remember(roundSeed) { mutableStateOf(false) }
    var moves by remember(roundSeed) { mutableIntStateOf(0) }

    val matchedCount = cards.count { it.isMatched } / 2
    val isFinished = matchedCount == 6
    val coinsEarned = maxOf(22L, 70L - moves * 2L)

    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(
            title = MiniGameType.MEMORY_MATCH.titleFa,
            coinsEarned = coinsEarned,
            extraStat = "حرکت: $moves",
            lives = null,
            onExit = onExit,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFFF3E5F5))
                .padding(18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "جفت‌های پیدا شده: $matchedCount از ۶",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF4A148C),
                    fontWeight = FontWeight.Bold,
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(cards, key = { it.id }) { card ->
                        val scale by animateFloatAsState(
                            targetValue = if (card.isFlipped || card.isMatched) 1f else 0.96f,
                            animationSpec = tween(180),
                            label = "cardFlip",
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = when {
                                card.isMatched -> Color(0xFFC8E6C9)
                                card.isFlipped -> Color.White
                                else -> Color(0xFF8E24AA)
                            },
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .aspectRatio(1f * scale.coerceAtLeast(0.95f))
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = !isChecking && !card.isFlipped && !card.isMatched) {
                                    val updated = cards.map {
                                        if (it.id == card.id) it.copy(isFlipped = true) else it
                                    }
                                    cards = updated
                                    val firstId = firstSelectedId
                                    if (firstId == null) {
                                        firstSelectedId = card.id
                                    } else {
                                        moves++
                                        val firstCard = updated.first { it.id == firstId }
                                        if (firstCard.emoji == card.emoji) {
                                            cards = updated.map {
                                                if (it.id == firstId || it.id == card.id) it.copy(isMatched = true) else it
                                            }
                                            firstSelectedId = null
                                        } else {
                                            isChecking = true
                                        }
                                    }
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (card.isFlipped || card.isMatched) card.emoji else "❓",
                                    fontSize = 34.sp,
                                )
                            }
                        }
                    }
                }
            }

            // Flip mismatch back after brief peek
            LaunchedEffect(isChecking) {
                if (isChecking) {
                    delay(650L)
                    cards = cards.map { if (it.isMatched) it else it.copy(isFlipped = false) }
                    firstSelectedId = null
                    isChecking = false
                }
            }

            if (isFinished) {
                GameFinishedOverlay(
                    scoreText = "تعداد حرکت: $moves",
                    coinsEarned = coinsEarned,
                    xpEarned = 30L,
                    onReplay = { roundSeed++ },
                    onClaimAndExit = { onComplete(coinsEarned, 30L) },
                )
            }
        }
    }
}

@Composable
internal fun GameTopBar(
    title: String,
    coinsEarned: Long,
    extraStat: String,
    lives: Int?,
    onExit: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExit) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "بازگشت",
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (lives != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(lives.coerceAtLeast(0)) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFE53935),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = extraStat,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoinGold.copy(alpha = 0.2f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = CoinGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "+$coinsEarned",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun GameFinishedOverlay(
    scoreText: String,
    coinsEarned: Long,
    xpEarned: Long,
    onReplay: () -> Unit,
    onClaimAndExit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("آفرین!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(scoreText, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CoinGold.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "🪙 +$coinsEarned سکه   •   ⭐ +$xpEarned رشد",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onClaimAndExit,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text("دریافت سکه و بازگشت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onReplay,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("بازی دوباره", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

internal fun DrawScope.drawMiniPouchi(
    center: Offset,
    radius: Float,
    skin: PetSkin,
) {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(skin.highlightColor, skin.bodyColor, skin.shadowColor),
            center = Offset(center.x - radius * 0.2f, center.y - radius * 0.3f),
            radius = radius * 1.4f,
        ),
        topLeft = Offset(center.x - radius, center.y - radius * 0.9f),
        size = Size(radius * 2f, radius * 1.8f),
    )
    // Eyes
    drawCircle(color = Color.White, radius = radius * 0.24f, center = Offset(center.x - radius * 0.34f, center.y - radius * 0.15f))
    drawCircle(color = Color.White, radius = radius * 0.24f, center = Offset(center.x + radius * 0.34f, center.y - radius * 0.15f))
    drawCircle(color = Color(0xFF141824), radius = radius * 0.12f, center = Offset(center.x - radius * 0.34f, center.y - radius * 0.15f))
    drawCircle(color = Color(0xFF141824), radius = radius * 0.12f, center = Offset(center.x + radius * 0.34f, center.y - radius * 0.15f))
}
