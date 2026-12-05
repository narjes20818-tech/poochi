package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PetProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "پوچی",
    val hunger: Long = 80L,
    val happiness: Long = 85L,
    val energy: Long = 85L,
    val hygiene: Long = 90L,
    val coins: Long = 120L,
    val xp: Long = 0L,
    val level: Long = 1L,
    val sleeping: Boolean = false,
    val skinId: String = "caramel",
    val accessoryId: String = "none",
    val outfitId: String = "none",
    val unlockedSkins: List<String> = listOf("caramel"),
    val unlockedAccessories: List<String> = listOf("none"),
    val unlockedOutfits: List<String> = listOf("none"),
    val foodInventory: Map<String, Long> = defaultFoodInventory(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun xpRequiredForNextLevel(): Long = level * 100L

    fun growthStage(): GrowthStage = when {
        level <= 2L -> GrowthStage.BABY
        level <= 4L -> GrowthStage.KID
        level <= 7L -> GrowthStage.TEEN
        else -> GrowthStage.ADULT
    }

    /**
     * Smoothly scales Pouchi's physical size from cute tiny baby (0.64x) up to full giant adult (1.12x).
     */
    fun growthScale(): Float {
        val steps = (level - 1L).coerceIn(0L, 10L).toFloat()
        return 0.52f + (steps * 0.038f)
    }

    fun derivedMood(): PetMood = when {
        sleeping -> PetMood.SLEEPING
        energy <= 15L -> PetMood.TIRED
        hunger <= 15L -> PetMood.HUNGRY
        hygiene <= 15L -> PetMood.DIRTY
        happiness <= 15L -> PetMood.FROWNING
        happiness >= 55L -> PetMood.HAPPY
        else -> PetMood.CONTENT
    }

    companion object {
        fun defaultFoodInventory(): Map<String, Long> = mapOf(
            "apple" to 4L,
            "carrot" to 3L,
            "cake" to 2L,
            "juice" to 2L,
            "pizza" to 1L,
            "icecream" to 1L,
            "kebab" to 1L,
            "potion" to 1L,
            "growth_potion" to 2L,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class PetChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "pet",
    val text: String = "",
    val mood: String? = null,
    val imageUrl: String? = null,
    val audioUrl: String? = null,
    val audioTitle: String? = null,
    val audioArtist: String? = null,
    val audioArtworkUrl: String? = null,
    val sourceTitles: List<String> = emptyList(),
    val sourceUrls: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class PetRoom(val titleFa: String) {
    LIVING("خانه"),
    KITCHEN("آشپزخانه"),
    GAMES("بازی‌ها"),
    BATHROOM("حمام"),
    BEDROOM("خواب"),
    SHOP("فروشگاه"),
}

enum class MiniGameType(
    val titleFa: String,
    val subtitleFa: String,
    val emoji: String,
    val accentColor: Color,
) {
    FOOD_DROP(
        titleFa = "میوه‌چین",
        subtitleFa = "میوه و سکه بگیر، بمب‌ها رو رد کن!",
        emoji = "🍓",
        accentColor = Color(0xFFFF7043),
    ),
    SKY_JUMP(
        titleFa = "پرش آسمانی",
        subtitleFa = "روی ابرها بپر و سکه‌های آسمان رو جمع کن!",
        emoji = "☁️",
        accentColor = Color(0xFF29B6F6),
    ),
    MEMORY_MATCH(
        titleFa = "جفت‌یابی بامزه",
        subtitleFa = "کارت‌های مشابه رو پیدا کن و جایزه بگیر!",
        emoji = "🃏",
        accentColor = Color(0xFFAB47BC),
    ),
    BUBBLE_POP(
        titleFa = "حباب‌ترکونی",
        subtitleFa = "حباب‌های رنگی و سکه‌ای رو بترکون!",
        emoji = "🫧",
        accentColor = Color(0xFF26C6DA),
    ),
    CRITTER_TAP(
        titleFa = "موش‌کوبی سریع",
        subtitleFa = "تند ضربه بزن و ستاره‌ها رو جمع کن!",
        emoji = "🐹",
        accentColor = Color(0xFFFFA726),
    ),
}

enum class GrowthStage(val labelFa: String, val emoji: String) {
    BABY("نوزاد", "🐣"),
    KID("کودک", "🌱"),
    TEEN("نوجوان", "🌟"),
    ADULT("بزرگسال", "👑"),
}

enum class PetMood(val labelFa: String) {
    HAPPY("سرحال و خوشحال"),
    CONTENT("آرام و راضی"),
    HUNGRY("گرسنه"),
    DIRTY("نیاز به حمام"),
    TIRED("خواب‌آلود"),
    SLEEPING("در خواب ناز"),
    SAD("نیاز به نوازش"),
    CRYING("گریان"),
    ANGRY("عصبانی"),
    LAUGHING("خندان"),
    FROWNING("اخمو"),
}

data class FoodItem(
    val id: String,
    val nameFa: String,
    val emoji: String,
    val hungerRestore: Long,
    val happinessBoost: Long,
    val energyBoost: Long,
    val xpGain: Long,
    val priceCoins: Long,
    val accentColor: Color,
)

data class PetSkin(
    val id: String,
    val nameFa: String,
    val bodyColor: Color,
    val highlightColor: Color,
    val shadowColor: Color,
    val cheekColor: Color,
    val priceCoins: Long,
)

data class PetAccessory(
    val id: String,
    val nameFa: String,
    val emoji: String,
    val priceCoins: Long,
)

data class PetOutfit(
    val id: String,
    val nameFa: String,
    val emoji: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val priceCoins: Long,
)

object PetCatalog {
    val foods: List<FoodItem> = listOf(
        FoodItem("apple", "سیب سرخ", "🍎", hungerRestore = 18, happinessBoost = 6, energyBoost = 4, xpGain = 22, priceCoins = 10, accentColor = Color(0xFFE53935)),
        FoodItem("carrot", "هویج تازه", "🥕", hungerRestore = 15, happinessBoost = 4, energyBoost = 6, xpGain = 20, priceCoins = 8, accentColor = Color(0xFFFB8C00)),
        FoodItem("juice", "آب‌میوه", "🧃", hungerRestore = 12, happinessBoost = 10, energyBoost = 12, xpGain = 24, priceCoins = 14, accentColor = Color(0xFFFDD835)),
        FoodItem("cake", "کیک توت‌فرنگی", "🍰", hungerRestore = 24, happinessBoost = 18, energyBoost = 6, xpGain = 32, priceCoins = 22, accentColor = Color(0xFFEC407A)),
        FoodItem("pizza", "پیتزا داغ", "🍕", hungerRestore = 32, happinessBoost = 15, energyBoost = 4, xpGain = 35, priceCoins = 28, accentColor = Color(0xFFFF7043)),
        FoodItem("icecream", "بستنی قیفی", "🍦", hungerRestore = 16, happinessBoost = 22, energyBoost = 5, xpGain = 28, priceCoins = 20, accentColor = Color(0xFFAB47BC)),
        FoodItem("kebab", "کباب لقمه", "🥙", hungerRestore = 38, happinessBoost = 16, energyBoost = 8, xpGain = 42, priceCoins = 34, accentColor = Color(0xFF8D6E63)),
        FoodItem("potion", "معجون انرژی", "✨", hungerRestore = 10, happinessBoost = 14, energyBoost = 45, xpGain = 30, priceCoins = 45, accentColor = Color(0xFF26A69A)),
        FoodItem("growth_potion", "شربت رشد", "🧪", hungerRestore = 12, happinessBoost = 20, energyBoost = 15, xpGain = 120, priceCoins = 35, accentColor = Color(0xFF7E57C2)),
    )

    val skins: List<PetSkin> = listOf(
        PetSkin(
            id = "caramel",
            nameFa = "کارامل طلایی",
            bodyColor = Color(0xFFE8A856),
            highlightColor = Color(0xFFFFD89C),
            shadowColor = Color(0xFFC27B2E),
            cheekColor = Color(0xFFFF7B7B),
            priceCoins = 0,
        ),
        PetSkin(
            id = "mint",
            nameFa = "نعنایی",
            bodyColor = Color(0xFF66C7A6),
            highlightColor = Color(0xFFB4F5DD),
            shadowColor = Color(0xFF3E9B7C),
            cheekColor = Color(0xFFFF8A9D),
            priceCoins = 60,
        ),
        PetSkin(
            id = "berry",
            nameFa = "توت‌فرنگی",
            bodyColor = Color(0xFFF07DA6),
            highlightColor = Color(0xFFFFC1D8),
            shadowColor = Color(0xFFC8507C),
            cheekColor = Color(0xFFFF4D6D),
            priceCoins = 80,
        ),
        PetSkin(
            id = "lavender",
            nameFa = "اسطوخودوس",
            bodyColor = Color(0xFF9C89E8),
            highlightColor = Color(0xFFD6CEFF),
            shadowColor = Color(0xFF6F5CC4),
            cheekColor = Color(0xFFFF88B7),
            priceCoins = 100,
        ),
        PetSkin(
            id = "sunny",
            nameFa = "آفتابی",
            bodyColor = Color(0xFFF6C445),
            highlightColor = Color(0xFFFFECA6),
            shadowColor = Color(0xFFD19A1B),
            cheekColor = Color(0xFFFF756B),
            priceCoins = 90,
        ),
    )

    val accessories: List<PetAccessory> = listOf(
        PetAccessory("none", "بدون اکسسوری", "✨", 0),
        PetAccessory("bow", "پاپیون قرمز", "🎀", 45),
        PetAccessory("glasses", "عینک آفتابی", "🕶️", 70),
        PetAccessory("crown", "تاج طلایی", "👑", 120),
        PetAccessory("wizard", "کلاه جادوگر", "🎩", 110),
    )

    val outfits: List<PetOutfit> = listOf(
        PetOutfit("none", "بدون لباس", "🫧", Color(0xFFCFD8DC), Color(0xFFECEFF1), 0),
        PetOutfit("striped_tee", "تی‌شرت راه‌راه", "👕", Color(0xFF29B6F6), Color(0xFFFFFFFF), 50),
        PetOutfit("hoodie", "هودی اسپرت", "🧥", Color(0xFFEF5350), Color(0xFFFFCDD2), 95),
        PetOutfit("overalls", "سرهمی جین", "👖", Color(0xFF3949AB), Color(0xFFFFD54F), 130),
        PetOutfit("superhero", "لباس قهرمان", "🦸", Color(0xFF1E88E5), Color(0xFFE53935), 180),
        PetOutfit("royal_robe", "ردای سلطنتی", "👘", Color(0xFF6A1B9A), Color(0xFFFFD54F), 220),
    )

    fun findSkin(id: String): PetSkin = skins.firstOrNull { it.id == id } ?: skins.first()
    fun findAccessory(id: String): PetAccessory = accessories.firstOrNull { it.id == id } ?: accessories.first()
    fun findOutfit(id: String): PetOutfit = outfits.firstOrNull { it.id == id } ?: outfits.first()
    fun findFood(id: String): FoodItem? = foods.firstOrNull { it.id == id }
}

sealed interface PetUiState<out T> {
    data object Loading : PetUiState<Nothing>
    data class Success<T>(val data: T) : PetUiState<T>
    data class Error(val message: String) : PetUiState<Nothing>
}

sealed interface PetReaction {
    data object Idle : PetReaction
    data object HappyPetting : PetReaction
    data object AngryCrying : PetReaction
    data object Flying : PetReaction
    data object Sliding : PetReaction
    data object Swimming : PetReaction
    data class AnticipatingFood(val emoji: String) : PetReaction
    data class Eating(val emoji: String) : PetReaction
    data object Talking : PetReaction
    data object Listening : PetReaction
    data object Sleeping : PetReaction
    data object GrowingUp : PetReaction
    data object Soaping : PetReaction
    data object Showering : PetReaction
}

enum class VoiceStyle(
    val id: String,
    val labelFa: String,
    val emoji: String,
    val ttsPitch: Float,
    val ttsRate: Float,
    val geminiToneHint: String,
) {
    PLAYFUL(
        id = "playful",
        labelFa = "بامزه و پرانرژی",
        emoji = "🌟",
        ttsPitch = 1.25f,
        ttsRate = 1.04f,
        geminiToneHint = "cheerful, bright, cute, and lively young companion tone",
    ),
    WARM(
        id = "warm",
        labelFa = "مهربان و آرام",
        emoji = "🌸",
        ttsPitch = 1.06f,
        ttsRate = 0.94f,
        geminiToneHint = "warm, gentle, caring, and soothing tone",
    ),
    SMART(
        id = "smart",
        labelFa = "باسواد و دقیق",
        emoji = "🧠",
        ttsPitch = 0.96f,
        ttsRate = 1.00f,
        geminiToneHint = "clear, articulate, confident, and helpful assistant tone",
    ),
    CUTE(
        id = "cute",
        labelFa = "کودکانه و ناز",
        emoji = "🐣",
        ttsPitch = 1.38f,
        ttsRate = 1.08f,
        geminiToneHint = "extra adorable, high-pitched, sweet playful pet voice",
    );

    companion object {
        fun fromId(id: String?): VoiceStyle = entries.firstOrNull { it.id == id } ?: PLAYFUL
    }
}

sealed interface AssistantCommand {
    data class SetAlarm(val hour: Int, val minute: Int, val label: String) : AssistantCommand
    data class SetTimer(val seconds: Int, val label: String) : AssistantCommand
    data class DialNumber(val phoneNumber: String) : AssistantCommand
    data class ComposeSms(val phoneNumber: String, val body: String) : AssistantCommand
    data class ToggleFlashlight(val turnOn: Boolean) : AssistantCommand
    data class OpenDocumentPicker(val mimeType: String) : AssistantCommand
    data object OpenPhotoPicker : AssistantCommand
    data class OpenSettings(val section: String) : AssistantCommand
    data class OpenMaps(val query: String) : AssistantCommand
    data class CreateCalendarEvent(val title: String) : AssistantCommand
    data object OpenCamera : AssistantCommand
    data class OpenUrl(val url: String) : AssistantCommand
}

