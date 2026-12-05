package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PetProfile
import com.example.model.PetRoom
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EnergyColor
import com.example.ui.theme.HappinessColor
import com.example.ui.theme.HungerColor
import com.example.ui.theme.HygieneColor
import com.example.ui.theme.NightBackgroundBottom
import com.example.ui.theme.NightBackgroundTop

@Composable
fun RoomBackdrop(
    room: PetRoom,
    isSleeping: Boolean,
    modifier: Modifier = Modifier,
) {
    val isNight = isSleeping && (room == PetRoom.BEDROOM || room == PetRoom.LIVING)
    val topColor by animateColorAsState(
        targetValue = when {
            isNight -> NightBackgroundTop
            room == PetRoom.KITCHEN -> Color(0xFFFFF1E0)
            room == PetRoom.GAMES -> Color(0xFFE8F5E9)
            room == PetRoom.BATHROOM -> Color(0xFFE0F7FA)
            room == PetRoom.BEDROOM -> Color(0xFFEDE7F6)
            room == PetRoom.SHOP -> Color(0xFFF3E5F5)
            else -> Color(0xFFFFEFE3)
        },
        animationSpec = tween(550),
        label = "bgTop",
    )
    val bottomColor by animateColorAsState(
        targetValue = when {
            isNight -> NightBackgroundBottom
            room == PetRoom.KITCHEN -> Color(0xFFFFDFC4)
            room == PetRoom.GAMES -> Color(0xFFC8E6C9)
            room == PetRoom.BATHROOM -> Color(0xFFB2EBF2)
            room == PetRoom.BEDROOM -> Color(0xFFDCD3F5)
            room == PetRoom.SHOP -> Color(0xFFE1BEE7)
            else -> Color(0xFFFFDFC8)
        },
        animationSpec = tween(550),
        label = "bgBottom",
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
    ) {
        when (room) {
            PetRoom.LIVING -> drawLivingRoomScene(isNight = isNight, nightSkyColor = topColor)
            PetRoom.KITCHEN -> drawKitchenScene()
            PetRoom.BATHROOM -> drawBathroomScene()
            PetRoom.GAMES -> drawGamesRoomScene()
            PetRoom.BEDROOM -> drawBedroomScene(isNight = isNight)
            PetRoom.SHOP -> drawShopScene()
        }
    }
}

@Composable
fun TopPetHud(
    pet: PetProfile,
    isMuted: Boolean,
    isNightMode: Boolean,
    onRenameClick: () -> Unit,
    onToggleMute: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardColor = if (isNightMode) Color(0xFF22294D).copy(alpha = 0.90f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
    val contentColor = if (isNightMode) Color.White else MaterialTheme.colorScheme.onSurface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Pet Name + Level badge
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardColor,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clickable(onClick = onRenameClick)
                    .testTag("pet_name_chip"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${pet.level}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Text(
                        text = pet.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.rename_pet),
                        tint = contentColor.copy(alpha = 0.65f),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Coins pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cardColor,
                    tonalElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = CoinGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${pet.coins}",
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = cardColor,
                    tonalElevation = 2.dp,
                ) {
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("mute_button"),
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(if (isMuted) R.string.sound_off else R.string.sound_on),
                            tint = contentColor,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = cardColor,
                    tonalElevation = 2.dp,
                ) {
                    IconButton(
                        onClick = onSignOutClick,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.sign_out),
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Vital Stats Row (Hunger, Happiness, Energy, Hygiene)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            VitalStatPill(
                label = stringResource(R.string.stat_hunger),
                value = pet.hunger,
                icon = Icons.Rounded.Restaurant,
                accent = HungerColor,
                cardColor = cardColor,
                textColor = contentColor,
                modifier = Modifier.weight(1f),
            )
            VitalStatPill(
                label = stringResource(R.string.stat_happiness),
                value = pet.happiness,
                icon = Icons.Rounded.Favorite,
                accent = HappinessColor,
                cardColor = cardColor,
                textColor = contentColor,
                modifier = Modifier.weight(1f),
            )
            VitalStatPill(
                label = stringResource(R.string.stat_energy),
                value = pet.energy,
                icon = Icons.Rounded.Bolt,
                accent = EnergyColor,
                cardColor = cardColor,
                textColor = contentColor,
                modifier = Modifier.weight(1f),
            )
            VitalStatPill(
                label = stringResource(R.string.stat_hygiene),
                value = pet.hygiene,
                icon = Icons.Rounded.WaterDrop,
                accent = HygieneColor,
                cardColor = cardColor,
                textColor = contentColor,
                modifier = Modifier.weight(1f),
            )
        }

        // Growth Stage & XP Progress Bar
        val stage = pet.growthStage()
        val xpNeeded = pet.xpRequiredForNextLevel().coerceAtLeast(1L)
        val xpProgress by animateFloatAsState(
            targetValue = (pet.xp.toFloat() / xpNeeded.toFloat()).coerceIn(0f, 1f),
            animationSpec = tween(450),
            label = "xpGrowthProgress",
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cardColor,
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("growth_progress_card"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${stage.emoji} مرحله رشد: ${stage.labelFa}",
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                )
                LinearProgressIndicator(
                    progress = { xpProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    strokeCap = StrokeCap.Round,
                )
                Text(
                    text = "${pet.xp}/${xpNeeded}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun VitalStatPill(
    label: String,
    value: Long,
    icon: ImageVector,
    accent: Color,
    cardColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = (value / 100f).coerceIn(0f, 1f),
        animationSpec = tween(400),
        label = label,
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = cardColor,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${value}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = accent.copy(alpha = 0.2f),
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun PetSpeechBubble(
    text: String?,
    isThinking: Boolean,
    isNightMode: Boolean,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = !text.isNullOrBlank(),
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(220)),
        modifier = modifier,
    ) {
        Surface(
            onClick = onDismiss,
            shape = RoundedCornerShape(22.dp),
            color = if (isNightMode) Color(0xFF28315C) else Color.White.copy(alpha = 0.96f),
            shadowElevation = 4.dp,
            modifier = Modifier.padding(horizontal = 22.dp),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isThinking && text == "دارم فکر می‌کنم…") "پوچی در حال فکر کردن است…" else text.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isNightMode) Color.White else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
