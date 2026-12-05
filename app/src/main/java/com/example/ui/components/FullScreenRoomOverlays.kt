package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Assistant
import androidx.compose.material.icons.rounded.Bathtub
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.Soap
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FoodItem
import com.example.model.MiniGameType
import com.example.model.PetAccessory
import com.example.model.PetCatalog
import com.example.model.PetOutfit
import com.example.model.PetProfile
import com.example.model.PetRoom
import com.example.model.PetSkin
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EnergyColor
import com.example.ui.theme.HygieneColor
import com.example.ui.theme.NightAccent

enum class RoomModalType(val titleFa: String) {
    KITCHEN("آشپزخانه و خوراک"),
    BATHROOM("حمام و نظافت"),
    BEDROOM("اتاق خواب"),
    GAMES("بازی‌های سکه‌ساز"),
    SHOP("فروشگاه پوچی"),
    TALK("گفتگو و دستیار صوتی"),
}

@Composable
fun PouchiUnifiedBottomBar(
    currentRoom: PetRoom,
    isNightMode: Boolean,
    isStandbyRunning: Boolean,
    messageCount: Int,
    onSelectRoom: (PetRoom) -> Unit,
    onOpenCurrentRoomTools: () -> Unit,
    onOpenTalkModal: () -> Unit,
    onOpenTextChat: () -> Unit,
    onOpenAssistant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barBg = if (isNightMode) Color(0xFF181E3E).copy(alpha = 0.96f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = barBg,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Room Controls Launcher
            item(key = "room_tools") {
                BottomBarOptionChip(
                    label = "امکانات",
                    icon = Icons.Rounded.Tune,
                    selected = false,
                    accent = MaterialTheme.colorScheme.primary,
                    isHighlightedPill = true,
                    isNightMode = isNightMode,
                    onClick = onOpenCurrentRoomTools,
                    testTag = "bottom_room_tools",
                )
            }

            // All Room Names
            items(PetRoom.entries, key = { it.name }) { room ->
                val icon = when (room) {
                    PetRoom.LIVING -> Icons.Rounded.Home
                    PetRoom.KITCHEN -> Icons.Rounded.Restaurant
                    PetRoom.BATHROOM -> Icons.Rounded.Bathtub
                    PetRoom.BEDROOM -> Icons.Rounded.Bedtime
                    PetRoom.GAMES -> Icons.Rounded.SportsEsports
                    PetRoom.SHOP -> Icons.Rounded.ShoppingBag
                }
                BottomBarOptionChip(
                    label = room.titleFa,
                    icon = icon,
                    selected = room == currentRoom,
                    accent = MaterialTheme.colorScheme.primary,
                    isHighlightedPill = false,
                    isNightMode = isNightMode,
                    onClick = { onSelectRoom(room) },
                    testTag = "nav_${room.name.lowercase()}",
                )
            }

            // Voice Talk
            item(key = "talk_modal") {
                BottomBarOptionChip(
                    label = "صحبت",
                    icon = Icons.Rounded.Mic,
                    selected = false,
                    accent = Color(0xFF00897B),
                    isHighlightedPill = false,
                    isNightMode = isNightMode,
                    onClick = onOpenTalkModal,
                    testTag = "bottom_talk_button",
                )
            }

            // Separate Smart Text Chat
            item(key = "text_chat") {
                BottomBarOptionChip(
                    label = if (messageCount > 0) "چت ($messageCount)" else "چت",
                    icon = Icons.Rounded.Forum,
                    selected = false,
                    accent = Color(0xFF5E35B1),
                    isHighlightedPill = false,
                    isNightMode = isNightMode,
                    onClick = onOpenTextChat,
                    testTag = "bottom_text_chat_button",
                )
            }

            // Standby Assistant Settings
            item(key = "assistant") {
                BottomBarOptionChip(
                    label = if (isStandbyRunning) "بیدارباش" else "دستیار",
                    icon = Icons.Rounded.Assistant,
                    selected = isStandbyRunning,
                    accent = Color(0xFFE65100),
                    isHighlightedPill = false,
                    isNightMode = isNightMode,
                    onClick = onOpenAssistant,
                    testTag = "bottom_assistant_button",
                )
            }
        }
    }
}

@Composable
private fun BottomBarOptionChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    isHighlightedPill: Boolean,
    isNightMode: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val bgColor = when {
        selected -> accent
        isHighlightedPill -> accent.copy(alpha = 0.16f)
        isNightMode -> Color(0xFF28315C)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val fgColor = when {
        selected -> Color.White
        isHighlightedPill -> accent
        isNightMode -> Color.White.copy(alpha = 0.90f)
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        modifier = Modifier
            .height(54.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                fontWeight = if (selected || isHighlightedPill) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun FullScreenRoomModal(
    modalType: RoomModalType,
    pet: PetProfile,
    messageCount: Int,
    wakeWord: String,
    isStandbyRunning: Boolean,
    isAiResponding: Boolean,
    aiError: String?,
    bathFoamLevel: Float,
    isShowering: Boolean,
    onClose: () -> Unit,
    onFeedTap: (FoodItem) -> Unit,
    onGoToShop: () -> Unit,
    onSoapTap: () -> Unit,
    onShowerTap: () -> Unit,
    onQuickBath: () -> Unit,
    onToggleSleep: () -> Unit,
    onLaunchGame: (MiniGameType) -> Unit,
    onBuyFood: (FoodItem) -> Unit,
    onSelectOutfit: (PetOutfit) -> Unit,
    onSelectSkin: (PetSkin) -> Unit,
    onSelectAccessory: (PetAccessory) -> Unit,
    onSendVoiceMessage: (String) -> Unit,
    onOpenTextChat: () -> Unit,
    onOpenAssistant: () -> Unit,
    onVoiceListeningChanged: (Boolean) -> Unit,
    onDismissAiError: () -> Unit,
    onNotice: (String) -> Unit,
) {
    BackHandler(onBack = onClose)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Clean Full-Screen Modal Top Bar
            Surface(
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("close_fullscreen_room_modal"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "بازگشت به اتاق",
                            )
                        }
                        Text(
                            text = modalType.titleFa,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(18.dp))
                            Text("${pet.coins}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                when (modalType) {
                    RoomModalType.KITCHEN -> FullScreenKitchenContent(
                        pet = pet,
                        onFeed = { food ->
                            onFeedTap(food)
                            onClose()
                        },
                        onGoToShop = onGoToShop,
                    )
                    RoomModalType.BATHROOM -> FullScreenBathroomContent(
                        pet = pet,
                        bathFoamLevel = bathFoamLevel,
                        isShowering = isShowering,
                        onSoapTap = onSoapTap,
                        onShowerTap = {
                            onShowerTap()
                            onClose()
                        },
                        onQuickBath = {
                            onQuickBath()
                            onClose()
                        },
                    )
                    RoomModalType.BEDROOM -> FullScreenBedroomContent(
                        pet = pet,
                        onToggleSleep = {
                            onToggleSleep()
                            onClose()
                        },
                    )
                    RoomModalType.GAMES -> FullScreenGamesContent(
                        onLaunchGame = { game ->
                            onClose()
                            onLaunchGame(game)
                        },
                    )
                    RoomModalType.SHOP -> FullScreenShopContent(
                        pet = pet,
                        onBuyFood = onBuyFood,
                        onSelectOutfit = onSelectOutfit,
                        onSelectSkin = onSelectSkin,
                        onSelectAccessory = onSelectAccessory,
                    )
                    RoomModalType.TALK -> LivingAndTalkPanel(
                        messageCount = messageCount,
                        wakeWord = wakeWord,
                        isStandbyRunning = isStandbyRunning,
                        isAiResponding = isAiResponding,
                        aiError = aiError,
                        onSendVoiceOrQuickMessage = { msg ->
                            onSendVoiceMessage(msg)
                            onClose()
                        },
                        onOpenTextChat = {
                            onClose()
                            onOpenTextChat()
                        },
                        onOpenAssistant = {
                            onClose()
                            onOpenAssistant()
                        },
                        onVoiceListeningChanged = onVoiceListeningChanged,
                        onDismissAiError = onDismissAiError,
                        onNotice = onNotice,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
        }
    }
}

@Composable
private fun FullScreenKitchenContent(
    pet: PetProfile,
    onFeed: (FoodItem) -> Unit,
    onGoToShop: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "خوراکی انتخاب کن تا پوچی بخورد و بزرگ‌تر شود!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onGoToShop) { Text("خرید غذا از فروشگاه") }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(PetCatalog.foods, key = { it.id }) { food ->
                val qty = pet.foodInventory[food.id] ?: 0L
                Surface(
                    onClick = { onFeed(food) },
                    enabled = qty > 0L,
                    shape = RoundedCornerShape(22.dp),
                    color = if (qty > 0L) food.accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.testTag("fs_food_card_${food.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(food.emoji, fontSize = 38.sp)
                        Text(food.nameFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("+${food.hungerRestore}% سیری • +${food.xpGain} تجربه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (qty > 0L) food.accentColor else MaterialTheme.colorScheme.outline,
                        ) {
                            Text("موجودی: $qty", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenBathroomContent(
    pet: PetProfile,
    bathFoamLevel: Float,
    isShowering: Boolean,
    onSoapTap: () -> Unit,
    onShowerTap: () -> Unit,
    onQuickBath: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("وضعیت تمیزی پوچی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${pet.hygiene}%", style = MaterialTheme.typography.titleMedium, color = HygieneColor, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { (pet.hygiene / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp)),
                    color = HygieneColor,
                    trackColor = HygieneColor.copy(alpha = 0.2f),
                    strokeCap = StrokeCap.Round,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                onClick = onSoapTap,
                enabled = !isShowering,
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFFFCE4EC),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Rounded.Soap, contentDescription = null, tint = Color(0xFFE91E63), modifier = Modifier.size(34.dp))
                    Column {
                        Text(if (bathFoamLevel > 0.1f) "افزودن کف بیشتر 🧼" else "صابون زدن 🧼", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF880E4F))
                        Text("کف صابون روی بدن پوچی جمع می‌شود", style = MaterialTheme.typography.labelMedium, color = Color(0xFF880E4F).copy(alpha = 0.78f))
                    }
                }
            }
            Surface(
                onClick = onShowerTap,
                enabled = !isShowering,
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFFE0F7FA),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Rounded.Shower, contentDescription = null, tint = HygieneColor, modifier = Modifier.size(34.dp))
                    Column {
                        Text("دوش آب گرم 🚿", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF006064))
                        Text("آب‌کشی کف‌ها و مشاهده دوش در اتاق", style = MaterialTheme.typography.labelMedium, color = Color(0xFF006064).copy(alpha = 0.78f))
                    }
                }
            }
            Surface(
                onClick = onQuickBath,
                enabled = !isShowering,
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFFE8F5E9),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Rounded.Bathtub, contentDescription = null, tint = Color(0xFF26A69A), modifier = Modifier.size(34.dp))
                    Column {
                        Text("حمام کامل با وان حباب 🛁", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF004D40))
                        Text("تمیز شدن فوری و کامل پوچی", style = MaterialTheme.typography.labelMedium, color = Color(0xFF004D40).copy(alpha = 0.78f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenBedroomContent(
    pet: PetProfile,
    onToggleSleep: () -> Unit,
) {
    val isSleeping = pet.sleeping
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (isSleeping) Color(0xFF1F264A) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(if (isSleeping) "🌙" else "☀️", fontSize = 54.sp)
                Text(
                    text = "انرژی فعلی پوچی: ${pet.energy}%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isSleeping) Color.White else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (isSleeping) stringResource(R.string.pet_hint_sleep) else "چراغ خواب را خاموش کن تا پوچی آرام بخوابد و انرژی بگیرد.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = if (isSleeping) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onToggleSleep,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSleeping) NightAccent else EnergyColor,
                        contentColor = if (isSleeping) Color(0xFF1F1B00) else Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Icon(if (isSleeping) Icons.Rounded.Lightbulb else Icons.Rounded.Bedtime, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSleeping) "${stringResource(R.string.lamp_on)} • ${stringResource(R.string.wake_up)}" else "${stringResource(R.string.lamp_off)} • ${stringResource(R.string.go_to_sleep)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun FullScreenGamesContent(
    onLaunchGame: (MiniGameType) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(MiniGameType.entries, key = { it.name }) { game ->
            Surface(
                onClick = { onLaunchGame(game) },
                shape = RoundedCornerShape(24.dp),
                color = game.accentColor.copy(alpha = 0.14f),
                modifier = Modifier.testTag("launch_game_${game.name.lowercase()}"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(game.emoji, fontSize = 34.sp)
                        Surface(shape = CircleShape, color = game.accentColor) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = game.titleFa, tint = Color.White, modifier = Modifier.padding(6.dp).size(20.dp))
                        }
                    }
                    Text(game.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(game.subtitleFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun FullScreenShopContent(
    pet: PetProfile,
    onBuyFood: (FoodItem) -> Unit,
    onSelectOutfit: (PetOutfit) -> Unit,
    onSelectSkin: (PetSkin) -> Unit,
    onSelectAccessory: (PetAccessory) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("خوراک", "پوشاک", "اکسسوری", "رنگ")

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tabs.forEachIndexed { idx, title ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.weight(1f),
        ) {
            when (selectedTab) {
                0 -> items(PetCatalog.foods, key = { it.id }) { food ->
                    val qty = pet.foodInventory[food.id] ?: 0L
                    ShopItemTile(emoji = food.emoji, title = food.nameFa, subtitle = "موجودی: $qty", price = food.priceCoins, owned = false, equipped = false, onClick = { onBuyFood(food) })
                }
                1 -> items(PetCatalog.outfits, key = { it.id }) { outfit ->
                    ShopItemTile(emoji = outfit.emoji, title = outfit.nameFa, subtitle = null, price = outfit.priceCoins, owned = pet.unlockedOutfits.contains(outfit.id), equipped = pet.outfitId == outfit.id, onClick = { onSelectOutfit(outfit) })
                }
                2 -> items(PetCatalog.accessories, key = { it.id }) { acc ->
                    ShopItemTile(emoji = acc.emoji, title = acc.nameFa, subtitle = null, price = acc.priceCoins, owned = pet.unlockedAccessories.contains(acc.id), equipped = pet.accessoryId == acc.id, onClick = { onSelectAccessory(acc) })
                }
                else -> items(PetCatalog.skins, key = { it.id }) { skin ->
                    val owned = pet.unlockedSkins.contains(skin.id)
                    val equipped = pet.skinId == skin.id
                    Surface(
                        onClick = { onSelectSkin(skin) },
                        shape = RoundedCornerShape(22.dp),
                        color = if (equipped) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = CircleShape, color = skin.bodyColor, modifier = Modifier.size(40.dp)) {}
                            Text(skin.nameFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            ShopBadge(price = skin.priceCoins, owned = owned, equipped = equipped)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopItemTile(
    emoji: String,
    title: String,
    subtitle: String?,
    price: Long,
    owned: Boolean,
    equipped: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (equipped) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    ) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(emoji, fontSize = 36.sp)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ShopBadge(price = price, owned = owned, equipped = equipped)
        }
    }
}

@Composable
private fun ShopBadge(price: Long, owned: Boolean, equipped: Boolean) {
    when {
        equipped -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text("فعال", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        owned -> Text("دارایی شما", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold)
        else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(16.dp))
            Text("$price", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}
