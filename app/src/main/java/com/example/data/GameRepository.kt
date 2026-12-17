package com.example.data

import com.example.model.LeaderboardEntry
import com.example.model.PlayerProgress
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    @Volatile
    private var userDocConfirmed: Boolean = false

    @Volatile
    private var leaderboardEnsured: Boolean = false

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")
    }

    private fun sanitizeCommanderName(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> "رائد الفضاء"
            trimmed.length > 30 -> trimmed.take(30)
            else -> trimmed
        }
    }

    fun observePlayerProgress(userId: String): Flow<PlayerProgress?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "تغير الحساب المسجل، تم إيقاف المزامنة." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlayerProgress::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("publicVisible", true)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<LeaderboardEntry> { it.highestPlanetIndex }
                            .thenByDescending { it.totalLaunches }
                            .thenByDescending { it.totalFuelCollected }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensurePlayerProfile(userId: String, defaultName: String): Result<Unit> {
        var currentPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val safeName = sanitizeCommanderName(defaultName)

            val userRef = db.collection("users").document(uid)
            val snapshot = userRef.get().await()
            if (!snapshot.exists()) {
                val initialUserPayload = mapOf(
                    "userId" to uid,
                    "commanderName" to safeName,
                    "coins" to 0L,
                    "currentPlanetIndex" to 0,
                    "highestPlanetIndex" to 0,
                    "backpackFuel" to 0L,
                    "rocketFuel" to 0L,
                    "shovelLevel" to 1,
                    "backpackLevel" to 1,
                    "rocketLevel" to 1,
                    "autoDroneLevel" to 0,
                    "multiplierLevel" to 0,
                    "magnetLevel" to 0,
                    "totalFuelCollected" to 0L,
                    "totalLaunches" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(initialUserPayload).await()
            }
            userDocConfirmed = true

            currentPath = "leaderboard/$uid"
            val leaderboardRef = db.collection("leaderboard").document(uid)
            val lbSnap = leaderboardRef.get().await()
            if (!lbSnap.exists()) {
                val initialLbPayload = mapOf(
                    "userId" to uid,
                    "commanderName" to safeName,
                    "highestPlanetIndex" to 0,
                    "rocketLevel" to 1,
                    "totalLaunches" to 0L,
                    "totalFuelCollected" to 0L,
                    "publicVisible" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                leaderboardRef.set(initialLbPayload).await()
            }
            leaderboardEnsured = true

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun syncProgress(userId: String, progress: PlayerProgress): Result<Unit> {
        var currentPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val safeName = sanitizeCommanderName(progress.commanderName)
            val safeCurrentPlanet = progress.currentPlanetIndex.coerceIn(0, 5)
            val safeHighestPlanet = progress.highestPlanetIndex.coerceIn(safeCurrentPlanet, 5)
            val safeShovel = progress.shovelLevel.coerceIn(1, 20)
            val safeBackpack = progress.backpackLevel.coerceIn(1, 20)
            val safeRocket = progress.rocketLevel.coerceIn(1, 15)
            val safeDrone = progress.autoDroneLevel.coerceIn(0, 10)
            val safeMultiplier = progress.multiplierLevel.coerceIn(0, 10)
            val safeMagnet = progress.magnetLevel.coerceIn(0, 10)
            val safeCoins = progress.coins.coerceAtLeast(0L)
            val safeBackpackFuel = progress.backpackFuel.coerceAtLeast(0L)
            val safeRocketFuel = progress.rocketFuel.coerceAtLeast(0L)
            val safeTotalFuel = progress.totalFuelCollected.coerceAtLeast(0L)
            val safeTotalLaunches = progress.totalLaunches.coerceAtLeast(0L)

            val userRef = db.collection("users").document(uid)
            val userFields = mapOf(
                "commanderName" to safeName,
                "coins" to safeCoins,
                "currentPlanetIndex" to safeCurrentPlanet,
                "highestPlanetIndex" to safeHighestPlanet,
                "backpackFuel" to safeBackpackFuel,
                "rocketFuel" to safeRocketFuel,
                "shovelLevel" to safeShovel,
                "backpackLevel" to safeBackpack,
                "rocketLevel" to safeRocket,
                "autoDroneLevel" to safeDrone,
                "multiplierLevel" to safeMultiplier,
                "magnetLevel" to safeMagnet,
                "totalFuelCollected" to safeTotalFuel,
                "totalLaunches" to safeTotalLaunches,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!userDocConfirmed && !userRef.get().await().exists()) {
                userRef.set(
                    userFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userRef.update(userFields).await()
            }
            userDocConfirmed = true

            currentPath = "leaderboard/$uid"
            val leaderboardRef = db.collection("leaderboard").document(uid)
            val lbFields = mapOf(
                "commanderName" to safeName,
                "highestPlanetIndex" to safeHighestPlanet,
                "rocketLevel" to safeRocket,
                "totalLaunches" to safeTotalLaunches,
                "totalFuelCollected" to safeTotalFuel,
                "publicVisible" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!leaderboardEnsured && !leaderboardRef.get().await().exists()) {
                leaderboardRef.set(
                    lbFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                leaderboardRef.update(lbFields).await()
            }
            leaderboardEnsured = true

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun updateCommanderName(userId: String, newName: String): Result<Unit> {
        var currentPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val safeName = sanitizeCommanderName(newName)
            db.collection("users").document(uid).update(
                mapOf(
                    "commanderName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            currentPath = "leaderboard/$uid"
            val leaderboardRef = db.collection("leaderboard").document(uid)
            if (leaderboardRef.get().await().exists()) {
                leaderboardRef.update(
                    mapOf(
                        "commanderName" to safeName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }
}
