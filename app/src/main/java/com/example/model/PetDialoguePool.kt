package com.example.model

import kotlin.random.Random

/**
 * Rich combinatorial Persian dialogue generator so Pouchi responds with vast, non-repeating variety
 * across petting, feeding, bathing, sleeping, waking, mini-games, and room transitions.
 */
object PetDialoguePool {
    private var lastGenerated: String = ""

    private val petOpeners = listOf(
        "آخیش!",
        "وای چه حس نازی!",
        "قربون دستای مهربونت برم!",
        "اوه چه نوازش لطیفی!",
        "آفرین به این همه مهر!",
        "دلم پر از آرامش شد!",
        "بال‌های اژدهایی‌م از ذوق باز شد!",
        "وای قلقلکم اومد!",
        "همیشه همین‌قدر خوب مراقبمی!",
        "عاشق این نوازشاتم!",
    )

    private val petMiddles = listOf(
        "انرژی مثبتت بهم رسید",
        "پر از قلب و سکه شدم",
        "حس می‌کنم قوی‌تر و شادتر شدم",
        "دمم داره از خوشحالی تکون می‌خوره",
        "نور ستاره‌ها توی چشمام برق زد",
        "حالم از این بهتر نمیشد",
        "حس یه اژدهای کوچولوی خوشبخت رو دارم",
        "قلبم تندتند از ذوق می‌زنه",
        "تموم خستگیم پر کشید",
        "دلم می‌خواد یه پرواز کوچیک بکنم",
    )

    private val petEnders = listOf(
        "💖",
        "🐉✨",
        "🪙🌸",
        "💕",
        "بازم پیشم بمون!",
        "تو بهترین دوست دنیایی!",
        "بیا سکه هدیه بگیر!",
        "ستاره آسمونم شدی ⭐",
    )

    private val feedOpeners = listOf(
        "به به!",
        "واااای!",
        "نوش جونم!",
        "چه دستپختی!",
        "ممنونم رفیق!",
        "دهنم آب افتاد!",
        "بهترین میان‌وعده دنیا بود!",
    )

    private val feedReactions = listOf(
        "طعمش بی‌نظیر بود",
        "انرژی اژدهایی‌م چند برابر شد",
        "شکمم حسابی کیف کرد",
        "حس می‌کنم دارم قد می‌کشم",
        "دلم تازه شد و جون گرفتم",
        "یه مزه بهشتی داشت",
    )

    private val soapLines = listOf(
        "آخجون کف صابون! پوستم داره نفس می‌کشه 🫧",
        "حباب‌های سفید چه قلقلکی میدن! بیشتر کف بزن! 🧼",
        "بوی گل و تمیزی کل حمام رو برداشته! 🌸",
        "بال‌هام هم کف صابونی شد! حالا آماده‌ی دوش آبم 🚿",
        "چه حمام باحالی! کف صابون مثل برف نرمه ❄️",
        "فلس‌های اژدهایی‌م زیر کف صابون دارن برق می‌زنن ✨",
    )

    private val showerLines = listOf(
        "به به! آب گرم چه حس تمیزی و سبکی میده! 🚿",
        "هورا! حسابی تمیز و درخشان شدم! ✨",
        "قطره‌های آب روی بال‌هام می‌رقصن! 💧",
        "تموم گرد و غبارم شسته شد و سرحال شدم! 🌟",
        "مثل یه اژدهای کوچولوی نو و خوشبو شدم! 🫧",
    )

    private val sleepLines = listOf(
        "شب بخیر دوست خوبم… زیر پتو لالا می‌کنم 💤",
        "چشمام داره گرم میشه… میرم توی رویاهای قشنگ 🌙",
        "بال‌هام رو جمع می‌کنم و یکم استراحت می‌کنم ⭐",
        "توی خواب هم حواسم بهت هست… شب خوش ✨",
        "آخ چه جای نرم و گرمی! لالا تا سرحال بیدار شم 🛌",
    )

    private val wakeLines = listOf(
        "صبح بخیر! چه خواب شیرینی بود، پرانرژی برگشتم! ☀️",
        "سرحال و آماده شیطنت و بازی‌ام! 🌟",
        "آفتاب زده و من بیدار شدم! بریم ماجراجویی! 🐉",
        "انرژیم صد در صد شد! چه کاری برات انجام بدم؟ ✨",
        "چشمام باز شد و اولین کسی که دیدم تویی! 💖",
    )

    private val gameWinLines = listOf(
        "ایول! چه رکوردی زدیم و چقدر سکه بردیم! 🏆",
        "با هم غیرقابل شکستیم! بریم فروشگاه خرید کنیم! 🪙",
        "آفرین به این سرعت و دقتت! دلم کلی شاد شد 🎉",
        "هم بازی فوق‌العاده‌ای بود هم جایزه‌اش عالی بود! ⭐",
        "به به! سکه‌هامون داره حسابی زیاد میشه! 🐉💰",
    )

    private fun pickUnique(candidate: () -> String): String {
        repeat(6) {
            val line = candidate()
            if (line != lastGenerated) {
                lastGenerated = line
                return line
            }
        }
        val fallback = candidate()
        lastGenerated = fallback
        return fallback
    }

    fun nextPettingLine(pet: PetProfile): String = pickUnique {
        val stageNote = when {
            pet.hunger <= 25L -> "فقط یکمم گشنمه!"
            pet.hygiene <= 30L -> "راستی بعدش یه حموم بریم؟"
            pet.energy <= 25L -> "کم‌کم خوابمم میاد!"
            Random.nextFloat() < 0.25f -> "سطح ${pet.level} کنار تو خیلی میچسبه!"
            else -> petEnders.random()
        }
        "${petOpeners.random()} ${petMiddles.random()}؛ $stageNote"
    }

    fun nextFeedLine(foodName: String): String = pickUnique {
        "${feedOpeners.random()} این $foodName ${feedReactions.random()}! 😋"
    }

    fun nextSoapLine(foamLevel: Float): String = pickUnique {
        if (foamLevel >= 0.72f) {
            listOf(
                "کف صابون عالی شد! حالا دوش آب رو باز کن تا آبکشی شم 🚿",
                "سرتاپام کف سفید شده! نوبت دوش آب گرمه 💧",
                "چه حباب‌های تپلی! حالا با دوش آب منو بشور 🛁",
            ).random()
        } else {
            soapLines.random()
        }
    }

    fun nextShowerLine(coinsReward: Long): String = pickUnique {
        "${showerLines.random()} (+$coinsReward سکه)"
    }

    fun nextSleepLine(): String = pickUnique { sleepLines.random() }
    fun nextWakeLine(): String = pickUnique { wakeLines.random() }
    fun nextGameWinLine(coinsEarned: Long): String = pickUnique {
        "${gameWinLines.random()} (+$coinsEarned سکه)"
    }
}
