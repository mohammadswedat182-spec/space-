package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.pow
import kotlin.math.roundToLong

@Keep
@IgnoreExtraProperties
data class PlayerProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val commanderName: String = "رائد الفضاء",
    val coins: Long = 0L,
    val currentPlanetIndex: Int = 0,
    val highestPlanetIndex: Int = 0,
    val backpackFuel: Long = 0L,
    val rocketFuel: Long = 0L,
    val shovelLevel: Int = 1,
    val backpackLevel: Int = 1,
    val rocketLevel: Int = 1,
    val autoDroneLevel: Int = 0,
    val multiplierLevel: Int = 0,
    val magnetLevel: Int = 0,
    val totalFuelCollected: Long = 0L,
    val totalLaunches: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val commanderName: String = "رائد الفضاء",
    val highestPlanetIndex: Int = 0,
    val rocketLevel: Int = 1,
    val totalLaunches: Long = 0L,
    val totalFuelCollected: Long = 0L,
    val publicVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PlanetConfig(
    val index: Int,
    val nameAr: String,
    val subtitleAr: String,
    val fuelNameAr: String,
    val minRocketLevel: Int,
    val unlockAltitudeKm: Long,
    val launchFuelRequired: Long,
    val baseYieldPerDig: Long,
    val coinPerFuel: Long,
    val launchRewardCoins: Long,
    val skyTop: Color,
    val skyBottom: Color,
    val groundTop: Color,
    val groundBottom: Color,
    val crystalColor: Color,
    val accentPlanetColor: Color
)

enum class UpgradeType {
    SHOVEL,
    BACKPACK,
    ROCKET,
    ONLINE_DRONE,
    ONLINE_MULTIPLIER,
    ONLINE_MAGNET
}

data class FloatingBurst(
    val id: Long,
    val label: String,
    val color: Color,
    val offsetXFraction: Float,
    val isCritical: Boolean = false
)

object PlanetCatalog {
    val planets: List<PlanetConfig> = listOf(
        PlanetConfig(
            index = 0,
            nameAr = "الأردن",
            subtitleAr = "قاعدة الانطلاق في الأردن",
            fuelNameAr = "وقود الصحراء",
            minRocketLevel = 1,
            unlockAltitudeKm = 0L,
            launchFuelRequired = 50L,
            baseYieldPerDig = 1L,
            coinPerFuel = 2L,
            launchRewardCoins = 45L,
            skyTop = Color(0xFF071333),
            skyBottom = Color(0xFF10316B),
            groundTop = Color(0xFFD49B54),
            groundBottom = Color(0xFF7F5327),
            crystalColor = Color(0xFF22E6FF),
            accentPlanetColor = Color(0xFF4CC9F0)
        ),
        PlanetConfig(
            index = 1,
            nameAr = "القمر",
            subtitleAr = "فوهات الهيليوم اللامعة",
            fuelNameAr = "هيليوم-٣",
            minRocketLevel = 2,
            unlockAltitudeKm = 100_000L,
            launchFuelRequired = 55L,
            baseYieldPerDig = 3L,
            coinPerFuel = 4L,
            launchRewardCoins = 220L,
            skyTop = Color(0xFF090D22),
            skyBottom = Color(0xFF1D274D),
            groundTop = Color(0xFF5D6785),
            groundBottom = Color(0xFF333B54),
            crystalColor = Color(0xFF7DF9FF),
            accentPlanetColor = Color(0xFFD9E2F5)
        ),
        PlanetConfig(
            index = 2,
            nameAr = "المريخ",
            subtitleAr = "الصحراء الحمراء الغنية",
            fuelNameAr = "ميثان أحمر",
            minRocketLevel = 4,
            unlockAltitudeKm = 500_000L,
            launchFuelRequired = 50L,
            baseYieldPerDig = 7L,
            coinPerFuel = 8L,
            launchRewardCoins = 750L,
            skyTop = Color(0xFF1F0A1B),
            skyBottom = Color(0xFF521E28),
            groundTop = Color(0xFFB84A32),
            groundBottom = Color(0xFF6B251A),
            crystalColor = Color(0xFFFFB703),
            accentPlanetColor = Color(0xFFFF6B4A)
        ),
        PlanetConfig(
            index = 3,
            nameAr = "المشتري",
            subtitleAr = "أقمار العواصف الكهرومغناطيسية",
            fuelNameAr = "بلازما العواصف",
            minRocketLevel = 6,
            unlockAltitudeKm = 2_000_000L,
            launchFuelRequired = 45L,
            baseYieldPerDig = 18L,
            coinPerFuel = 16L,
            launchRewardCoins = 2200L,
            skyTop = Color(0xFF191230),
            skyBottom = Color(0xFF4C2E4F),
            groundTop = Color(0xFF9D6B53),
            groundBottom = Color(0xFF543326),
            crystalColor = Color(0xFFE0AAFF),
            accentPlanetColor = Color(0xFFF4A261)
        ),
        PlanetConfig(
            index = 4,
            nameAr = "زحل",
            subtitleAr = "مناجم الحلقات الذهبية",
            fuelNameAr = "بلورات الحلقات",
            minRocketLevel = 9,
            unlockAltitudeKm = 6_000_000L,
            launchFuelRequired = 40L,
            baseYieldPerDig = 45L,
            coinPerFuel = 32L,
            launchRewardCoins = 6500L,
            skyTop = Color(0xFF0E1428),
            skyBottom = Color(0xFF332E59),
            groundTop = Color(0xFFAE9258),
            groundBottom = Color(0xFF5C4B28),
            crystalColor = Color(0xFFFFD166),
            accentPlanetColor = Color(0xFFE9C46A)
        ),
        PlanetConfig(
            index = 5,
            nameAr = "نبتون",
            subtitleAr = "أعماق الجليد الكمّي",
            fuelNameAr = "جليد كمّي",
            minRocketLevel = 12,
            unlockAltitudeKm = 15_000_000L,
            launchFuelRequired = 35L,
            baseYieldPerDig = 110L,
            coinPerFuel = 65L,
            launchRewardCoins = 18000L,
            skyTop = Color(0xFF050A24),
            skyBottom = Color(0xFF0F2B6B),
            groundTop = Color(0xFF1E6091),
            groundBottom = Color(0xFF0B2F4A),
            crystalColor = Color(0xFF64DFDF),
            accentPlanetColor = Color(0xFF48BFE3)
        )
    )

    fun getPlanet(index: Int): PlanetConfig {
        return planets.getOrElse(index.coerceIn(0, planets.lastIndex)) { planets.first() }
    }

    fun highestPlanetForAltitude(altitudeKm: Long): PlanetConfig {
        return planets.lastOrNull { altitudeKm >= it.unlockAltitudeKm } ?: planets.first()
    }
}

object GameEconomy {
    const val MAX_SHOVEL_LEVEL = 20
    const val MAX_BACKPACK_LEVEL = 20
    const val MAX_ROCKET_LEVEL = 15
    const val MAX_ONLINE_UPGRADE_LEVEL = 10

    fun formatKm(km: Long): String {
        return java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(km) + " كم"
    }

    fun shovelFuelPerDig(planetIndex: Int, shovelLevel: Int): Long {
        val planet = PlanetCatalog.getPlanet(planetIndex)
        val scaled = (planet.baseYieldPerDig * (1.0 + (shovelLevel - 1) * 0.65)).roundToLong()
        return maxOf(scaled, planet.baseYieldPerDig + (shovelLevel - 1).toLong()).coerceAtLeast(1L)
    }

    fun backpackCapacity(backpackLevel: Int): Long {
        val exp = (5.0 * 1.55.pow(backpackLevel - 1)).roundToLong()
        val linear = 5L + (backpackLevel - 1).toLong() * 3L
        return maxOf(exp, linear).coerceAtLeast(5L)
    }

    fun autoDroneFuelPerTick(planetIndex: Int, autoDroneLevel: Int): Long {
        if (autoDroneLevel <= 0) return 0L
        val planet = PlanetCatalog.getPlanet(planetIndex)
        return ((planet.baseYieldPerDig * 0.5) * autoDroneLevel).roundToLong().coerceAtLeast(autoDroneLevel.toLong())
    }

    fun coinMultiplierFactor(multiplierLevel: Int): Double {
        return 1.0 + multiplierLevel * 0.35
    }

    fun criticalChancePercent(magnetLevel: Int): Int {
        return (5 + magnetLevel * 6).coerceAtMost(70)
    }

    fun coinsEarnedForFuel(planetIndex: Int, fuelAmount: Long, multiplierLevel: Int): Long {
        val planet = PlanetCatalog.getPlanet(planetIndex)
        return (fuelAmount * planet.coinPerFuel * 0.5 * coinMultiplierFactor(multiplierLevel))
            .roundToLong()
            .coerceAtLeast(if (fuelAmount > 0L) 1L else 0L)
    }

    fun rocketThrustMultiplier(rocketLevel: Int): Double {
        return 1.35.pow(rocketLevel - 1)
    }

    fun launchAltitudeKm(planetIndex: Int, rocketFuel: Long, rocketLevel: Int): Long {
        if (rocketFuel <= 0L) return 0L
        val planetBoost = 2.5.pow(planetIndex)
        val rocketBoost = rocketThrustMultiplier(rocketLevel)
        val fuelPower = rocketFuel.toDouble().pow(1.22) * 850.0
        return (fuelPower * planetBoost * rocketBoost).roundToLong().coerceAtLeast(1000L)
    }

    fun launchCoinsReward(
        planetIndex: Int,
        rocketFuel: Long,
        rocketLevel: Int,
        multiplierLevel: Int
    ): Long {
        if (rocketFuel <= 0L) return 0L
        val planet = PlanetCatalog.getPlanet(planetIndex)
        val altitudeKm = launchAltitudeKm(planetIndex, rocketFuel, rocketLevel)
        val altitudeBonus = (altitudeKm.toDouble() / 1000.0).pow(0.72) * 3.5
        val baseFuelCoins = rocketFuel.toDouble() * planet.coinPerFuel.toDouble() * 1.5
        return ((baseFuelCoins + altitudeBonus) * coinMultiplierFactor(multiplierLevel))
            .roundToLong()
            .coerceAtLeast(1L)
    }

    fun launchAltitudeVisualScale(planetIndex: Int, rocketFuel: Long, rocketLevel: Int = 1): Float {
        if (rocketFuel <= 0L) return 1.0f
        val alt = launchAltitudeKm(planetIndex, rocketFuel, rocketLevel).toDouble()
        val ratio = alt / 100_000.0
        return (0.8f + 0.75f * kotlin.math.ln(1.0 + ratio * 2.5).toFloat()).coerceIn(0.8f, 3.8f)
    }

    fun upgradeCost(type: UpgradeType, currentLevel: Int): Long {
        return when (type) {
            UpgradeType.SHOVEL -> (30.0 * 1.75.pow(currentLevel - 1)).roundToLong()
            UpgradeType.BACKPACK -> (35.0 * 1.8.pow(currentLevel - 1)).roundToLong()
            UpgradeType.ROCKET -> (60.0 * 1.95.pow(currentLevel - 1)).roundToLong()
            UpgradeType.ONLINE_DRONE -> (120.0 * 2.1.pow(currentLevel)).roundToLong()
            UpgradeType.ONLINE_MULTIPLIER -> (150.0 * 2.2.pow(currentLevel)).roundToLong()
            UpgradeType.ONLINE_MAGNET -> (135.0 * 2.1.pow(currentLevel)).roundToLong()
        }
    }

    fun maxLevel(type: UpgradeType): Int = when (type) {
        UpgradeType.SHOVEL -> MAX_SHOVEL_LEVEL
        UpgradeType.BACKPACK -> MAX_BACKPACK_LEVEL
        UpgradeType.ROCKET -> MAX_ROCKET_LEVEL
        UpgradeType.ONLINE_DRONE,
        UpgradeType.ONLINE_MULTIPLIER,
        UpgradeType.ONLINE_MAGNET -> MAX_ONLINE_UPGRADE_LEVEL
    }

    fun currentLevel(progress: PlayerProgress, type: UpgradeType): Int = when (type) {
        UpgradeType.SHOVEL -> progress.shovelLevel
        UpgradeType.BACKPACK -> progress.backpackLevel
        UpgradeType.ROCKET -> progress.rocketLevel
        UpgradeType.ONLINE_DRONE -> progress.autoDroneLevel
        UpgradeType.ONLINE_MULTIPLIER -> progress.multiplierLevel
        UpgradeType.ONLINE_MAGNET -> progress.magnetLevel
    }

    fun shovelTierName(level: Int): String = when {
        level >= 16 -> "مجرفة الثقب الأسود"
        level >= 11 -> "مجرفة البلازما الكمية"
        level >= 7 -> "مجرفة الليزر الفضائي"
        level >= 4 -> "مجرفة التيتانيوم"
        level >= 2 -> "مجرفة الفولاذ المعزز"
        else -> "مجرفة الاستكشاف الأولى"
    }

    fun backpackTierName(level: Int): String = when {
        level >= 16 -> "حقيبة البُعد الموازي"
        level >= 11 -> "خزان الضغط الكمي"
        level >= 7 -> "حقيبة البلازما المبردة"
        level >= 4 -> "شنطة التيتانيوم المزدوجة"
        level >= 2 -> "شنطة الوقود المضغوط"
        else -> "الشنطة الميدانية الخفيفة"
    }

    fun rocketTierName(level: Int): String = when {
        level >= 12 -> "سفينة نبتون النجمية"
        level >= 9 -> "طراد حلقات زحل"
        level >= 6 -> "مدمرة عواصف المشتري"
        level >= 4 -> "مركبة المريخ النفاثة"
        level >= 2 -> "صاروخ القمر المطور"
        else -> "كبسولة الأردن الأولى"
    }
}
