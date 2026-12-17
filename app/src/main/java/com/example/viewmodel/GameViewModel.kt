package com.example.viewmodel

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.model.FloatingBurst
import com.example.model.GameEconomy
import com.example.model.LeaderboardEntry
import com.example.model.PlanetCatalog
import com.example.model.PlayerProgress
import com.example.model.UpgradeType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class LaunchCelebration(
    val fromPlanetName: String,
    val toPlanetName: String,
    val unlockedNewPlanet: Boolean,
    val altitudeKm: Long,
    val bonusCoins: Long
)

class GameViewModel(
    private val repository: GameRepository,
    private val currentUserId: String,
    private val defaultCommanderName: String
) : ViewModel() {

    private val _localProgress = MutableStateFlow<PlayerProgress?>(null)
    val localProgress: StateFlow<PlayerProgress?> = _localProgress.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow(true)
    val cloudSyncStatus: StateFlow<Boolean> = _cloudSyncStatus.asStateFlow()

    private val _bursts = MutableStateFlow<List<FloatingBurst>>(emptyList())
    val bursts: StateFlow<List<FloatingBurst>> = _bursts.asStateFlow()

    private val _digPulse = MutableStateFlow(0L)
    val digPulse: StateFlow<Long> = _digPulse.asStateFlow()

    private val _isLaunching = MutableStateFlow(false)
    val isLaunching: StateFlow<Boolean> = _isLaunching.asStateFlow()

    private val _launchCelebration = MutableStateFlow<LaunchCelebration?>(null)
    val launchCelebration: StateFlow<LaunchCelebration?> = _launchCelebration.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _nearCrystalId = MutableStateFlow<Int?>(null)
    val nearCrystalId: StateFlow<Int?> = _nearCrystalId.asStateFlow()

    private val _nearRocketPad = MutableStateFlow(false)
    val nearRocketPad: StateFlow<Boolean> = _nearRocketPad.asStateFlow()

    private var syncJob: Job? = null
    private var hasInitializedProfile = false
    private var burstCounter = 0L

    val cloudPlayerState: StateFlow<UiState<PlayerProgress?>> =
        repository.observePlayerProgress(currentUserId)
            .map<PlayerProgress?, UiState<PlayerProgress?>> { progress ->
                if (progress != null && !hasInitializedProfile) {
                    hasInitializedProfile = true
                    _localProgress.value = applyOnlineIdleBonus(progress)
                } else if (progress != null && _localProgress.value == null) {
                    _localProgress.value = progress
                }
                UiState.Success(progress)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing player progress", rootError)
                emit(UiState.Error(rootError.message ?: "تعذر تحميل بياناتك السحابية"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard()
            .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing leaderboard", rootError)
                emit(UiState.Error(rootError.message ?: "تعذر تحميل لوحة الرواد"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    init {
        initializeProfile()
        startAutoDroneLoop()
    }

    fun initializeProfile() {
        viewModelScope.launch {
            val result = repository.ensurePlayerProfile(currentUserId, defaultCommanderName)
            result.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "تعذر مزامنة الملف السحابي"
            }
        }
    }

    private fun applyOnlineIdleBonus(progress: PlayerProgress): PlayerProgress {
        if (progress.autoDroneLevel <= 0 || progress.updatedAt == null) return progress
        val nowSeconds = System.currentTimeMillis() / 1000L
        val lastSeconds = progress.updatedAt.seconds
        val elapsedSeconds = (nowSeconds - lastSeconds).coerceIn(0L, 1800L)
        if (elapsedSeconds < 10L) return progress

        val ticks = elapsedSeconds / 3L
        val fuelPerTick = GameEconomy.autoDroneFuelPerTick(progress.currentPlanetIndex, progress.autoDroneLevel)
        val capacity = GameEconomy.backpackCapacity(progress.backpackLevel)
        val spaceLeft = (capacity - progress.backpackFuel).coerceAtLeast(0L)
        val gained = (ticks * fuelPerTick).coerceAtMost(spaceLeft)
        if (gained <= 0L) return progress

        _feedbackMessage.value = "جمع الدرون السحابي +$gained وقود أثناء اتصالك السابق!"
        return progress.copy(
            backpackFuel = progress.backpackFuel + gained,
            totalFuelCollected = progress.totalFuelCollected + gained
        )
    }

    private fun startAutoDroneLoop() {
        viewModelScope.launch {
            while (true) {
                delay(2500L)
                val current = _localProgress.value ?: continue
                if (current.autoDroneLevel <= 0 || _isLaunching.value) continue
                val capacity = GameEconomy.backpackCapacity(current.backpackLevel)
                if (current.backpackFuel >= capacity) continue

                val tickGain = GameEconomy.autoDroneFuelPerTick(current.currentPlanetIndex, current.autoDroneLevel)
                val actualGain = tickGain.coerceAtMost(capacity - current.backpackFuel)
                if (actualGain > 0L) {
                    val updated = current.copy(
                        backpackFuel = current.backpackFuel + actualGain,
                        totalFuelCollected = current.totalFuelCollected + actualGain
                    )
                    _localProgress.value = updated
                    emitBurst("+$actualGain درون", Color(0xFF2EE59D), isCritical = false)
                    scheduleDebouncedSync()
                }
            }
        }
    }

    fun updateProximity(nearCrystalId: Int?, nearRocketPad: Boolean) {
        _nearCrystalId.value = nearCrystalId
        _nearRocketPad.value = nearRocketPad
    }

    fun digFuel() {
        val current = _localProgress.value ?: return
        if (_isLaunching.value) return
        if (_nearCrystalId.value == null) {
            _feedbackMessage.value = "حرّك الشخصية نحو إحدى البلورات المتوهجة للحفر!"
            return
        }

        val capacity = GameEconomy.backpackCapacity(current.backpackLevel)
        if (current.backpackFuel >= capacity) {
            _feedbackMessage.value = "الشنطة ممتلئة! امشِ نحو الصاروخ وفرّغ الوقود."
            return
        }

        val baseYield = GameEconomy.shovelFuelPerDig(current.currentPlanetIndex, current.shovelLevel)
        val critChance = GameEconomy.criticalChancePercent(current.magnetLevel)
        val isCrit = Random.nextInt(100) < critChance
        val rawGain = if (isCrit) baseYield * 3L else baseYield
        val actualGain = rawGain.coerceAtMost(capacity - current.backpackFuel)

        val updated = current.copy(
            backpackFuel = current.backpackFuel + actualGain,
            totalFuelCollected = current.totalFuelCollected + actualGain
        )
        _localProgress.value = updated
        _digPulse.value = _digPulse.value + 1L

        val planet = PlanetCatalog.getPlanet(current.currentPlanetIndex)
        val label = if (isCrit) "ضربة ذهبية +$actualGain!" else "+$actualGain ${planet.fuelNameAr}"
        emitBurst(
            label = label,
            color = if (isCrit) Color(0xFFFFD166) else planet.crystalColor,
            isCritical = isCrit
        )
        scheduleDebouncedSync()
    }

    fun fillRocket() {
        val current = _localProgress.value ?: return
        if (_isLaunching.value) return
        if (!_nearRocketPad.value) {
            _feedbackMessage.value = "امشِ بالشخصية إلى منصة الصاروخ لتعبئته!"
            return
        }
        if (current.backpackFuel <= 0L) {
            _feedbackMessage.value = "الشنطة فارغة! امشِ نحو البلورات واحفر بالمجرفة."
            return
        }

        val transferred = current.backpackFuel
        val coinsEarned = GameEconomy.coinsEarnedForFuel(
            planetIndex = current.currentPlanetIndex,
            fuelAmount = transferred,
            multiplierLevel = current.multiplierLevel
        )
        val updated = current.copy(
            backpackFuel = 0L,
            rocketFuel = current.rocketFuel + transferred,
            coins = current.coins + coinsEarned
        )
        _localProgress.value = updated
        emitBurst("+$coinsEarned عملة نجم", Color(0xFFFFD166), isCritical = true)
        syncImmediately(updated)
    }

    fun launchRocket() {
        val current = _localProgress.value ?: return
        if (_isLaunching.value) return

        val planet = PlanetCatalog.getPlanet(current.currentPlanetIndex)
        if (current.rocketFuel <= 0L) {
            _feedbackMessage.value = "عبّئ الصاروخ بالوقود أولاً لينطلق ويرتفع في الفضاء!"
            return
        }

        val fuelBurned = current.rocketFuel
        val altitudeKm = GameEconomy.launchAltitudeKm(
            planetIndex = current.currentPlanetIndex,
            rocketFuel = fuelBurned,
            rocketLevel = current.rocketLevel
        )
        val visualScale = GameEconomy.launchAltitudeVisualScale(
            planetIndex = current.currentPlanetIndex,
            rocketFuel = fuelBurned,
            rocketLevel = current.rocketLevel
        )
        val animDurationMs = (1300L + (visualScale * 380L).toLong()).coerceIn(1400L, 2700L)

        viewModelScope.launch {
            _isLaunching.value = true
            delay(animDurationMs)

            val reachedPlanet = PlanetCatalog.highestPlanetForAltitude(altitudeKm)
            val destinationIndex = maxOf(current.currentPlanetIndex, reachedPlanet.index)
            val destinationPlanet = PlanetCatalog.getPlanet(destinationIndex)
            val newHighest = maxOf(current.highestPlanetIndex, destinationIndex)
            val unlockedNew = destinationIndex > current.highestPlanetIndex
            val advancedPlanet = destinationIndex > current.currentPlanetIndex

            val altitudeCoins = GameEconomy.launchCoinsReward(
                planetIndex = current.currentPlanetIndex,
                rocketFuel = fuelBurned,
                rocketLevel = current.rocketLevel,
                multiplierLevel = current.multiplierLevel
            )
            val planetBonus = if (advancedPlanet) destinationPlanet.launchRewardCoins else 0L
            val totalCoinsEarned = altitudeCoins + planetBonus

            val updated = current.copy(
                coins = current.coins + totalCoinsEarned,
                currentPlanetIndex = destinationIndex,
                highestPlanetIndex = newHighest,
                rocketFuel = 0L,
                totalLaunches = current.totalLaunches + 1L
            )
            _localProgress.value = updated
            _isLaunching.value = false
            _launchCelebration.value = LaunchCelebration(
                fromPlanetName = planet.nameAr,
                toPlanetName = destinationPlanet.nameAr,
                unlockedNewPlanet = unlockedNew || advancedPlanet,
                altitudeKm = altitudeKm,
                bonusCoins = totalCoinsEarned
            )
            val nextPlanet = PlanetCatalog.planets.getOrNull(destinationIndex + 1)
            if (!advancedPlanet && nextPlanet != null) {
                _feedbackMessage.value = "ارتفع الصاروخ ${GameEconomy.formatKm(altitudeKm)}! (+$totalCoinsEarned نجمة). للوصول إلى ${nextPlanet.nameAr} تحتاج ارتفاع ${GameEconomy.formatKm(nextPlanet.unlockAltitudeKm)}."
            }
            syncImmediately(updated)
        }
    }

    fun dismissLaunchCelebration() {
        _launchCelebration.value = null
    }

    fun buyUpgrade(type: UpgradeType) {
        val current = _localProgress.value ?: return
        val currentLevel = GameEconomy.currentLevel(current, type)
        val maxLevel = GameEconomy.maxLevel(type)
        if (currentLevel >= maxLevel) {
            _feedbackMessage.value = "وصلت إلى الحد الأقصى لهذه الترقية!"
            return
        }
        val cost = GameEconomy.upgradeCost(type, currentLevel)
        if (current.coins < cost) {
            _feedbackMessage.value = "تحتاج إلى ${cost - current.coins} عملة نجم إضافية."
            return
        }

        val updated = when (type) {
            UpgradeType.SHOVEL -> current.copy(
                coins = current.coins - cost,
                shovelLevel = currentLevel + 1
            )
            UpgradeType.BACKPACK -> current.copy(
                coins = current.coins - cost,
                backpackLevel = currentLevel + 1
            )
            UpgradeType.ROCKET -> current.copy(
                coins = current.coins - cost,
                rocketLevel = currentLevel + 1
            )
            UpgradeType.ONLINE_DRONE -> current.copy(
                coins = current.coins - cost,
                autoDroneLevel = currentLevel + 1
            )
            UpgradeType.ONLINE_MULTIPLIER -> current.copy(
                coins = current.coins - cost,
                multiplierLevel = currentLevel + 1
            )
            UpgradeType.ONLINE_MAGNET -> current.copy(
                coins = current.coins - cost,
                magnetLevel = currentLevel + 1
            )
        }
        _localProgress.value = updated
        _feedbackMessage.value = "تمت الترقية وحُفظت أونلاين بنجاح!"
        syncImmediately(updated)
    }

    fun travelToPlanet(planetIndex: Int) {
        val current = _localProgress.value ?: return
        if (planetIndex !in 0..current.highestPlanetIndex) {
            val target = PlanetCatalog.getPlanet(planetIndex)
            _feedbackMessage.value = "افتح ${target.nameAr} بالوصول إلى ارتفاع ${GameEconomy.formatKm(target.unlockAltitudeKm)}!"
            return
        }
        if (planetIndex == current.currentPlanetIndex) return
        val updated = current.copy(currentPlanetIndex = planetIndex)
        _localProgress.value = updated
        syncImmediately(updated)
    }

    fun updateCommanderName(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || trimmed.length > 30) {
            _feedbackMessage.value = "اسم القائد يجب أن يكون بين 1 و 30 حرفاً."
            return
        }
        val current = _localProgress.value ?: return
        _localProgress.value = current.copy(commanderName = trimmed)
        viewModelScope.launch {
            _cloudSyncStatus.value = false
            val res = repository.updateCommanderName(currentUserId, trimmed)
            _cloudSyncStatus.value = res.isSuccess
            if (res.isSuccess) {
                _feedbackMessage.value = "تم تحديث اسم القائد أونلاين!"
            } else {
                _feedbackMessage.value = "تعذر تحديث الاسم، حاول مجدداً."
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun flushCloudSync() {
        val current = _localProgress.value ?: return
        syncImmediately(current)
    }

    private fun scheduleDebouncedSync() {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            delay(2000L)
            val snapshot = _localProgress.value ?: return@launch
            performSync(snapshot)
        }
    }

    private fun syncImmediately(progress: PlayerProgress) {
        syncJob?.cancel()
        viewModelScope.launch {
            performSync(progress)
        }
    }

    private suspend fun performSync(progress: PlayerProgress) {
        _cloudSyncStatus.value = false
        val result = repository.syncProgress(currentUserId, progress)
        _cloudSyncStatus.value = result.isSuccess
        result.onFailure {
            _feedbackMessage.value = "تعذرت المزامنة السحابية، سيتم إعادة المحاولة."
        }
    }

    private fun emitBurst(label: String, color: Color, isCritical: Boolean) {
        val nextId = ++burstCounter
        val offset = Random.nextFloat() * 0.5f + 0.25f
        val burst = FloatingBurst(
            id = nextId,
            label = label,
            color = color,
            offsetXFraction = offset,
            isCritical = isCritical
        )
        _bursts.value = (_bursts.value + burst).takeLast(5)
        viewModelScope.launch {
            delay(950L)
            _bursts.value = _bursts.value.filterNot { it.id == nextId }
        }
    }

    private companion object {
        const val TAG = "GameViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
