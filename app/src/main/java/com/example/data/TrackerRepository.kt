package com.example.data

import android.content.Context
import com.example.R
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

interface TrackerDataSource {
    fun observeProfile(userId: String): Flow<UserProfile?>
    fun observeDailyLogs(userId: String): Flow<List<DailyLog>>
    fun observeMeals(userId: String): Flow<List<MealEntry>>
    override suspend fun saveProfile(
        userId: String,
        displayName: String,
        heightCm: Double,
        startWeightKg: Double,
        targetWeightKg: Double,
        targetDays: Int,
        goalStartDate: String,
        dailyStepGoal: Int,
        customCalorieGoal: Int,
        existingProfile: UserProfile?
    ): Result<Unit>
    override suspend fun saveDailyWeight(
        userId: String,
        dateKey: String,
        weightKg: Double,
        existingLog: DailyLog?
    ): Result<Unit>
    override suspend fun saveDailyWorkout(
        userId: String,
        dateKey: String,
        completed: Boolean,
        workoutType: String,
        workoutMinutes: Int,
        existingLog: DailyLog?
    ): Result<Unit>
    override suspend fun saveSteps(
        userId: String,
        dateKey: String,
        sensorSteps: Int,
        manualStepOffset: Int,
        existingLog: DailyLog?
    ): Result<Unit>
    override suspend fun addMeal(
        userId: String,
        dateKey: String,
        mealType: MealType,
        contents: String,
        calories: Int
    ): Result<Unit>
    override suspend fun updateMeal(
        userId: String,
        mealId: String,
        mealType: MealType,
        contents: String,
        calories: Int
    ): Result<Unit>
    suspend fun deleteMeal(userId: String, mealId: String): Result<Unit>
}

class TrackerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : TrackerDataSource {
    // CRITICAL: Always initialize with custom named database ID from R.string.firestore_database_id
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Devam etmek için Google hesabınla giriş yapmalısın.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Oturum değişti, işlem iptal edildi.")
        }
        return uid
    }

    override fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/profile/main"
        emitAll(
            db.collection("users").document(uid).collection("profile").document("main")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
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
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeDailyLogs(userId: String): Flow<List<DailyLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/daily_logs"
        emitAll(
            db.collection("users").document(uid).collection("daily_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.dateKey }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeMeals(userId: String): Flow<List<MealEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/meals"
        emitAll(
            db.collection("users").document(uid).collection("meals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MealEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun saveProfile(
        userId: String,
        displayName: String,
        heightCm: Double,
        startWeightKg: Double,
        targetWeightKg: Double,
        targetDays: Int,
        goalStartDate: String,
        dailyStepGoal: Int,
        customCalorieGoal: Int,
        existingProfile: UserProfile?
    ): Result<Unit> {
        val docPath = "users/$userId/profile/main"
        return try {
            val uid = requireUserId(userId)
            val safeName = displayName.trim().take(80)
            val safeHeight = heightCm.coerceIn(80.0, 250.0)
            val safeStartWeight = startWeightKg.coerceIn(20.0, 350.0)
            val safeTargetWeight = targetWeightKg.coerceIn(20.0, 350.0)
            val safeDays = targetDays.coerceIn(1, 1095)
            val safeStepGoal = dailyStepGoal.coerceIn(500, 100000)
            val safeCustomCal = customCalorieGoal.coerceIn(0, 10000)

            val docRef = db.collection("users").document(uid).collection("profile").document("main")
            if (existingProfile == null) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "heightCm" to safeHeight,
                    "startWeightKg" to safeStartWeight,
                    "targetWeightKg" to safeTargetWeight,
                    "targetDays" to safeDays,
                    "goalStartDate" to goalStartDate,
                    "dailyStepGoal" to safeStepGoal,
                    "customCalorieGoal" to safeCustomCal,
                    "onboardingCompleted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "displayName" to safeName,
                    "heightCm" to safeHeight,
                    "startWeightKg" to safeStartWeight,
                    "targetWeightKg" to safeTargetWeight,
                    "targetDays" to safeDays,
                    "goalStartDate" to goalStartDate,
                    "dailyStepGoal" to safeStepGoal,
                    "customCalorieGoal" to safeCustomCal,
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingProfile == null) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveDailyWeight(
        userId: String,
        dateKey: String,
        weightKg: Double,
        existingLog: DailyLog?
    ): Result<Unit> {
        val docPath = "users/$userId/daily_logs/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val safeWeight = weightKg.coerceIn(20.0, 350.0)
            val docRef = db.collection("users").document(uid).collection("daily_logs").document(dateKey)
            if (existingLog == null) {
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "weightKg" to safeWeight,
                    "workoutCompleted" to false,
                    "workoutType" to "",
                    "workoutMinutes" to 0,
                    "sensorSteps" to 0,
                    "manualStepOffset" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "weightKg" to safeWeight,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingLog == null) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveDailyWorkout(
        userId: String,
        dateKey: String,
        completed: Boolean,
        workoutType: String,
        workoutMinutes: Int,
        existingLog: DailyLog?
    ): Result<Unit> {
        val docPath = "users/$userId/daily_logs/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val safeType = workoutType.trim().take(40)
            val safeMinutes = workoutMinutes.coerceIn(0, 600)
            val docRef = db.collection("users").document(uid).collection("daily_logs").document(dateKey)
            if (existingLog == null) {
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "workoutCompleted" to completed,
                    "workoutType" to safeType,
                    "workoutMinutes" to safeMinutes,
                    "sensorSteps" to 0,
                    "manualStepOffset" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "workoutCompleted" to completed,
                        "workoutType" to safeType,
                        "workoutMinutes" to safeMinutes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingLog == null) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveSteps(
        userId: String,
        dateKey: String,
        sensorSteps: Int,
        manualStepOffset: Int,
        existingLog: DailyLog?
    ): Result<Unit> {
        val docPath = "users/$userId/daily_logs/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val safeSensor = sensorSteps.coerceIn(0, 250000)
            val safeManual = manualStepOffset.coerceIn(-250000, 250000)
            val docRef = db.collection("users").document(uid).collection("daily_logs").document(dateKey)
            if (existingLog == null) {
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "workoutCompleted" to false,
                    "workoutType" to "",
                    "workoutMinutes" to 0,
                    "sensorSteps" to safeSensor,
                    "manualStepOffset" to safeManual,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "sensorSteps" to safeSensor,
                        "manualStepOffset" to safeManual,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingLog == null) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addMeal(
        userId: String,
        dateKey: String,
        mealType: MealType,
        contents: String,
        calories: Int
    ): Result<Unit> {
        var docPath = "users/$userId/meals"
        return try {
            val uid = requireUserId(userId)
            val safeContents = contents.trim().take(300)
            require(safeContents.isNotEmpty()) { "Öğün içeriği boş bırakılamaz." }
            val safeCalories = calories.coerceIn(0, 10000)
            val docRef = db.collection("users").document(uid).collection("meals").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "mealType" to mealType.name,
                "contents" to safeContents,
                "calories" to safeCalories,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateMeal(
        userId: String,
        mealId: String,
        mealType: MealType,
        contents: String,
        calories: Int
    ): Result<Unit> {
        val docPath = "users/$userId/meals/$mealId"
        return try {
            val uid = requireUserId(userId)
            require(mealId.isNotBlank()) { "Öğün kimliği geçersiz." }
            val safeContents = contents.trim().take(300)
            require(safeContents.isNotEmpty()) { "Öğün içeriği boş bırakılamaz." }
            val safeCalories = calories.coerceIn(0, 10000)
            db.collection("users").document(uid).collection("meals").document(mealId)
                .update(
                    mapOf(
                        "mealType" to mealType.name,
                        "contents" to safeContents,
                        "calories" to safeCalories,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteMeal(userId: String, mealId: String): Result<Unit> {
        val docPath = "users/$userId/meals/$mealId"
        return try {
            val uid = requireUserId(userId)
            require(mealId.isNotBlank()) { "Öğün kimliği geçersiz." }
            db.collection("users").document(uid).collection("meals").document(mealId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
