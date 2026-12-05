package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.FoodItem
import com.example.model.PetAccessory
import com.example.model.PetChatMessage
import com.example.model.PetOutfit
import com.example.model.PetProfile
import com.example.model.PetSkin
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val DEFAULT_PET_ID = "main"

class PetRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("کاربر باید با حساب گوگل وارد شده باشد.")
    }

    private fun petDocRef(userId: String) =
        db.collection("users").document(userId).collection("pets").document(DEFAULT_PET_ID)

    private fun messagesCollection(userId: String) =
        db.collection("users").document(userId).collection("messages")

    fun observePet(userId: String): Flow<PetProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val ref = petDocRef(userId)
        emitAll(
            ref.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        PetProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, ref.path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(userId: String): Flow<List<PetChatMessage>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val col = messagesCollection(userId)
        emitAll(
            col.orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PetChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, col.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensurePetExists(userId: String): Result<Unit> {
        val path = "users/$userId/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val ref = petDocRef(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to "پوچی",
                    "hunger" to 80L,
                    "happiness" to 85L,
                    "energy" to 85L,
                    "hygiene" to 90L,
                    "coins" to 120L,
                    "xp" to 0L,
                    "level" to 1L,
                    "sleeping" to false,
                    "skinId" to "caramel",
                    "accessoryId" to "none",
                    "outfitId" to "none",
                    "unlockedSkins" to listOf("caramel"),
                    "unlockedAccessories" to listOf("none"),
                    "unlockedOutfits" to listOf("none"),
                    "foodInventory" to PetProfile.defaultFoodInventory(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun feedPet(pet: PetProfile, food: FoodItem): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            val currentQty = pet.foodInventory[food.id] ?: 0L
            require(currentQty > 0L) { "این غذا تمام شده است" }

            val newHunger = (pet.hunger + food.hungerRestore).coerceIn(0L, 100L)
            val newHappiness = (pet.happiness + food.happinessBoost).coerceIn(0L, 100L)
            val newEnergy = (pet.energy + food.energyBoost).coerceIn(0L, 100L)
            val (newXp, newLevel, bonusCoins) = computeXpAndLevel(pet.xp, pet.level, gainedXp = food.xpGain)

            val updates = mapOf(
                "hunger" to newHunger,
                "happiness" to newHappiness,
                "energy" to newEnergy,
                "sleeping" to false,
                "xp" to newXp,
                "level" to newLevel,
                "coins" to (pet.coins + 4L + bonusCoins),
                "foodInventory.${food.id}" to (currentQty - 1L).coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            petDocRef(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun petPouchi(
        pet: PetProfile,
        coinReward: Long = 4L,
        happinessGain: Long = 8L,
        xpGain: Long = 14L,
    ): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            val safeCoins = coinReward.coerceIn(1L, 100L)
            val safeHappiness = happinessGain.coerceIn(1L, 30L)
            val safeXp = xpGain.coerceIn(1L, 100L)
            val newHappiness = (pet.happiness + safeHappiness).coerceIn(0L, 100L)
            val (newXp, newLevel, bonusCoins) = computeXpAndLevel(pet.xp, pet.level, gainedXp = safeXp)

            val updates = mapOf(
                "happiness" to newHappiness,
                "sleeping" to false,
                "xp" to newXp,
                "level" to newLevel,
                "coins" to (pet.coins + safeCoins + bonusCoins),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            petDocRef(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rewardHeartTap(pet: PetProfile, coinsReward: Long = 2L): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            val safeCoins = coinsReward.coerceIn(1L, 25L)
            petDocRef(uid).update(
                mapOf(
                    "coins" to (pet.coins + safeCoins),
                    "happiness" to (pet.happiness + 1L).coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun bathPouchi(
        pet: PetProfile,
        hygieneGain: Long = 40L,
        coinsReward: Long = 10L,
        xpGain: Long = 20L,
    ): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            val newHygiene = (pet.hygiene + hygieneGain).coerceIn(0L, 100L)
            val newHappiness = (pet.happiness + 10L).coerceIn(0L, 100L)
            val (newXp, newLevel, bonusCoins) = computeXpAndLevel(pet.xp, pet.level, gainedXp = xpGain)
            petDocRef(uid).update(
                mapOf(
                    "hygiene" to newHygiene,
                    "happiness" to newHappiness,
                    "sleeping" to false,
                    "xp" to newXp,
                    "level" to newLevel,
                    "coins" to (pet.coins + coinsReward + bonusCoins),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSleep(pet: PetProfile, sleeping: Boolean): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            petDocRef(uid).update(
                mapOf(
                    "sleeping" to sleeping,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyTimeTick(pet: PetProfile): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }

            val updates = if (pet.sleeping) {
                val restoredEnergy = (pet.energy + 6L).coerceIn(0L, 100L)
                val slightlyHungry = (pet.hunger - 1L).coerceIn(0L, 100L)
                val stillSleeping = restoredEnergy < 100L
                mapOf(
                    "energy" to restoredEnergy,
                    "hunger" to slightlyHungry,
                    "sleeping" to stillSleeping,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            } else {
                val nextHunger = (pet.hunger - 2L).coerceIn(0L, 100L)
                val nextEnergy = (pet.energy - 2L).coerceIn(0L, 100L)
                val nextHappiness = (pet.happiness - 1L).coerceIn(0L, 100L)
                val nextHygiene = (pet.hygiene - 1L).coerceIn(0L, 100L)
                mapOf(
                    "hunger" to nextHunger,
                    "energy" to nextEnergy,
                    "happiness" to nextHappiness,
                    "hygiene" to nextHygiene,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            }
            petDocRef(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rewardTalkTurn(pet: PetProfile): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            val newHappiness = (pet.happiness + 5L).coerceIn(0L, 100L)
            val (newXp, newLevel, bonusCoins) = computeXpAndLevel(pet.xp, pet.level, gainedXp = 10L)
            petDocRef(uid).update(
                mapOf(
                    "happiness" to newHappiness,
                    "sleeping" to false,
                    "xp" to newXp,
                    "level" to newLevel,
                    "coins" to (pet.coins + 3L + bonusCoins),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun buyFood(pet: PetProfile, food: FoodItem): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            require(pet.coins >= food.priceCoins) { "سکه کافی نیست" }
            val currentQty = pet.foodInventory[food.id] ?: 0L
            require(currentQty < 999L) { "ظرفیت این غذا تکمیل است" }

            petDocRef(uid).update(
                mapOf(
                    "coins" to (pet.coins - food.priceCoins),
                    "foodInventory.${food.id}" to (currentQty + 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun equipOrBuySkin(pet: PetProfile, skin: PetSkin): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            val owned = pet.unlockedSkins.contains(skin.id)
            val newCoins = if (owned) pet.coins else {
                require(pet.coins >= skin.priceCoins) { "سکه کافی نیست" }
                pet.coins - skin.priceCoins
            }
            val updatedList = if (owned) pet.unlockedSkins else (pet.unlockedSkins + skin.id).take(10)
            petDocRef(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "skinId" to skin.id,
                    "unlockedSkins" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun equipOrBuyAccessory(pet: PetProfile, accessory: PetAccessory): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            val owned = pet.unlockedAccessories.contains(accessory.id)
            val newCoins = if (owned) pet.coins else {
                require(pet.coins >= accessory.priceCoins) { "سکه کافی نیست" }
                pet.coins - accessory.priceCoins
            }
            val updatedList = if (owned) pet.unlockedAccessories else (pet.unlockedAccessories + accessory.id).take(10)
            petDocRef(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "accessoryId" to accessory.id,
                    "unlockedAccessories" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun equipOrBuyOutfit(pet: PetProfile, outfit: PetOutfit): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            val owned = pet.unlockedOutfits.contains(outfit.id)
            val newCoins = if (owned) pet.coins else {
                require(pet.coins >= outfit.priceCoins) { "سکه کافی نیست" }
                pet.coins - outfit.priceCoins
            }
            val updatedList = if (owned) pet.unlockedOutfits else (pet.unlockedOutfits + outfit.id).take(10)
            petDocRef(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "outfitId" to outfit.id,
                    "unlockedOutfits" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rewardMiniGame(
        pet: PetProfile,
        coinsEarned: Long,
        xpEarned: Long,
        happinessBoost: Long = 10L,
        energyCost: Long = 5L,
    ): Result<Unit> {
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            val safeCoins = coinsEarned.coerceIn(0L, 1000L)
            val safeXp = xpEarned.coerceIn(0L, 1000L)
            val newHappiness = (pet.happiness + happinessBoost).coerceIn(0L, 100L)
            val newEnergy = (pet.energy - energyCost).coerceIn(0L, 100L)
            val (newXp, newLevel, bonusCoins) = computeXpAndLevel(pet.xp, pet.level, gainedXp = safeXp)

            petDocRef(uid).update(
                mapOf(
                    "coins" to (pet.coins + safeCoins + bonusCoins),
                    "xp" to newXp,
                    "level" to newLevel,
                    "happiness" to newHappiness,
                    "energy" to newEnergy,
                    "sleeping" to false,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun renamePet(pet: PetProfile, newName: String): Result<Unit> {
        val trimmed = newName.trim()
        val path = "users/${pet.userId}/pets/$DEFAULT_PET_ID"
        return try {
            val uid = requireUserId()
            check(uid == pet.userId) { "Signed-in user mismatch" }
            require(trimmed.length in 1..30) { "نام حیوان خانگی باید بین ۱ تا ۳۰ کاراکتر باشد" }
            petDocRef(uid).update(
                mapOf(
                    "name" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveChatMessage(
        userId: String,
        sender: String,
        text: String,
        mood: String? = null,
        imageUrl: String? = null,
        audioUrl: String? = null,
        audioTitle: String? = null,
        audioArtist: String? = null,
        audioArtworkUrl: String? = null,
        sourceTitles: List<String> = emptyList(),
        sourceUrls: List<String> = emptyList(),
    ): Result<Unit> {
        val cleanText = text.trim().take(2500)
        val col = messagesCollection(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(cleanText.isNotEmpty()) { "متن پیام خالی است" }
            require(sender == "user" || sender == "pet") { "فرستنده نامعتبر است" }

            val docRef = col.document()
            val payloadMap = mutableMapOf<String, Any>(
                "userId" to uid,
                "sender" to sender,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            mood?.takeIf { it.isNotBlank() }?.let { payloadMap["mood"] = it.take(32) }
            imageUrl?.takeIf { it.startsWith("https://") && it.length in 10..1000 }?.let { payloadMap["imageUrl"] = it }
            audioUrl?.takeIf { it.startsWith("https://") && it.length in 10..1000 }?.let { payloadMap["audioUrl"] = it }
            audioTitle?.takeIf { it.isNotBlank() }?.let { payloadMap["audioTitle"] = it.take(200) }
            audioArtist?.takeIf { it.isNotBlank() }?.let { payloadMap["audioArtist"] = it.take(200) }
            audioArtworkUrl?.takeIf { it.startsWith("https://") && it.length in 10..1000 }?.let { payloadMap["audioArtworkUrl"] = it }
            if (sourceTitles.isNotEmpty() && sourceUrls.isNotEmpty()) {
                val pairs = sourceTitles.zip(sourceUrls)
                    .filter { (_, url) -> url.startsWith("https://") && url.length in 10..1000 }
                    .take(5)
                if (pairs.isNotEmpty()) {
                    payloadMap["sourceTitles"] = pairs.map { it.first.take(120) }
                    payloadMap["sourceUrls"] = pairs.map { it.second }
                }
            }
            docRef.set(payloadMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    private fun computeXpAndLevel(
        currentXp: Long,
        currentLevel: Long,
        gainedXp: Long,
    ): Triple<Long, Long, Long> {
        var totalXp = currentXp + gainedXp
        var level = currentLevel
        var levelUps = 0L
        while (totalXp >= level * 100L && level < 999L) {
            totalXp -= level * 100L
            level++
            levelUps++
        }
        return Triple(totalXp, level, levelUps * 25L)
    }
}
