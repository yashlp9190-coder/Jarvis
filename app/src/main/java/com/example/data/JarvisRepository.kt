package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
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

class JarvisRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync Jarvis data.")

    private fun userCol(uid: String, sub: String) =
        db.collection("users").document(uid).collection(sub)

    private fun <T> observeSubcollection(
        subcollection: String,
        orderField: String,
        descending: Boolean,
        limitCount: Long = 100L,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$subcollection"
        val direction = if (descending) Query.Direction.DESCENDING else Query.Direction.ASCENDING
        emitAll(
            userCol(uid, subcollection)
                .orderBy(orderField, direction)
                .limit(limitCount)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeMessages(): Flow<List<ChatMessage>> =
        observeSubcollection("messages", "createdAt", descending = true, limitCount = 120L, clazz = ChatMessage::class.java)
            .map { it.reversed() }

    fun observeNotes(): Flow<List<NoteItem>> =
        observeSubcollection("notes", "updatedAt", descending = true, limitCount = 100L, clazz = NoteItem::class.java)

    fun observeTasks(): Flow<List<TaskItem>> =
        observeSubcollection("tasks", "createdAt", descending = true, limitCount = 120L, clazz = TaskItem::class.java)

    fun observeReminders(): Flow<List<ReminderItem>> =
        observeSubcollection("reminders", "updatedAt", descending = true, limitCount = 80L, clazz = ReminderItem::class.java)

    fun observeRoutines(): Flow<List<RoutineItem>> =
        observeSubcollection("routines", "createdAt", descending = false, limitCount = 50L, clazz = RoutineItem::class.java)

    fun observeExpenses(): Flow<List<ExpenseItem>> =
        observeSubcollection("expenses", "createdAt", descending = true, limitCount = 150L, clazz = ExpenseItem::class.java)

    fun observeHabits(): Flow<List<HabitItem>> =
        observeSubcollection("habits", "createdAt", descending = false, limitCount = 60L, clazz = HabitItem::class.java)

    // --- Messages ---

    suspend fun addMessage(
        role: String,
        text: String,
        actionBadge: String? = null,
        actionExecuted: Boolean = false
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val safeRole = if (role == "assistant") "assistant" else "user"
            val safeText = text.trim().take(4000).ifBlank { " " }
            val docRef = userCol(uid, "messages").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "role" to safeRole,
                "text" to safeText,
                "actionBadge" to actionBadge?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
                "actionExecuted" to actionExecuted,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearMessages(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val snap = userCol(uid, "messages").limit(200).get().await()
            if (!snap.isEmpty) {
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Notes ---

    suspend fun addNote(
        title: String,
        content: String,
        category: NoteCategory = NoteCategory.PERSONAL,
        pinned: Boolean = false
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(120).ifBlank { "Quick Note" }
            val safeContent = content.trim().take(4000).ifBlank { safeTitle }
            val docRef = userCol(uid, "notes").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to safeTitle,
                "content" to safeContent,
                "category" to category.name,
                "pinned" to pinned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNote(
        noteId: String,
        title: String,
        content: String,
        category: NoteCategory,
        pinned: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank()) { "Note ID required" }
            val docRef = userCol(uid, "notes").document(noteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to title.trim().take(120).ifBlank { "Quick Note" },
                    "content" to content.trim().take(4000).ifBlank { " " },
                    "category" to category.name,
                    "pinned" to pinned,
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

    suspend fun toggleNotePinned(noteId: String, pinned: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            val docRef = userCol(uid, "notes").document(noteId)
            docPath = docRef.path
            docRef.update(mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> = deleteDoc("notes", noteId)

    // --- Tasks ---

    suspend fun addTask(
        title: String,
        priority: TaskPriority = TaskPriority.MEDIUM,
        dueLabel: String? = null
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(200).ifBlank { return Result.failure(IllegalArgumentException("Task title cannot be empty")) }
            val docRef = userCol(uid, "tasks").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "title" to safeTitle,
                "priority" to priority.name,
                "completed" to false,
                "dueLabel" to dueLabel?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val docRef = userCol(uid, "tasks").document(taskId)
            docPath = docRef.path
            docRef.update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> = deleteDoc("tasks", taskId)

    // --- Reminders ---

    suspend fun addReminder(
        title: String,
        hour: Int,
        minute: Int,
        repeatMode: RepeatMode = RepeatMode.ONCE
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(160).ifBlank { "Reminder" }
            val docRef = userCol(uid, "reminders").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to safeTitle,
                "hour" to hour.coerceIn(0, 23),
                "minute" to minute.coerceIn(0, 59),
                "repeatMode" to repeatMode.name,
                "enabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderEnabled(reminderId: String, enabled: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val docRef = userCol(uid, "reminders").document(reminderId)
            docPath = docRef.path
            docRef.update(mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> = deleteDoc("reminders", reminderId)

    // --- Routines ---

    suspend fun addRoutine(
        name: String,
        triggerPhrase: String,
        iconKey: String,
        torchAction: TorchAction,
        targetVolumePercent: Int,
        openAppKey: String?,
        timerMinutes: Int,
        keepScreenAwake: Boolean,
        speakMessage: String?
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines"
        return try {
            val uid = requireUserId()
            val docRef = userCol(uid, "routines").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "name" to name.trim().take(80).ifBlank { "Custom Routine" },
                "triggerPhrase" to triggerPhrase.trim().take(120).ifBlank { name.trim().lowercase().take(80) },
                "iconKey" to iconKey.trim().take(32).ifBlank { "bolt" },
                "torchAction" to torchAction.name,
                "targetVolumePercent" to targetVolumePercent.coerceIn(-1, 100),
                "openAppKey" to openAppKey?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                "timerMinutes" to timerMinutes.coerceIn(0, 180),
                "keepScreenAwake" to keepScreenAwake,
                "speakMessage" to speakMessage?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
                "runCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementRoutineRunCount(routineId: String, @Suppress("UNUSED_PARAMETER") currentCount: Long): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines/$routineId"
        return try {
            val uid = requireUserId()
            val docRef = userCol(uid, "routines").document(routineId)
            docPath = docRef.path
            docRef.update(mapOf("runCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutine(routineId: String): Result<Unit> = deleteDoc("routines", routineId)

    // --- Expenses ---

    suspend fun addExpense(
        title: String,
        amount: Double,
        category: ExpenseCategory = ExpenseCategory.OTHER,
        note: String? = null
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(120).ifBlank { "Expense" }
            val safeAmount = amount.coerceIn(0.0, 10_000_000.0)
            val docRef = userCol(uid, "expenses").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "title" to safeTitle,
                "amount" to safeAmount,
                "category" to category.name,
                "note" to note?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> = deleteDoc("expenses", expenseId)

    // --- Habits ---

    suspend fun addHabit(title: String, targetLabel: String): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/habits"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(120).ifBlank { "Daily Habit" }
            val safeTarget = targetLabel.trim().take(60).ifBlank { "Daily" }
            val docRef = userCol(uid, "habits").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to safeTitle,
                "targetLabel" to safeTarget,
                "streak" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun checkInHabit(habitId: String, nextStreak: Long, dayKey: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/habits/$habitId"
        return try {
            val uid = requireUserId()
            val docRef = userCol(uid, "habits").document(habitId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "streak" to nextStreak.coerceIn(0L, 10_000L),
                    "lastDoneDay" to dayKey.take(16),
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

    suspend fun deleteHabit(habitId: String): Result<Unit> = deleteDoc("habits", habitId)

    private suspend fun deleteDoc(subcollection: String, docId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$subcollection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID required" }
            val docRef = userCol(uid, subcollection).document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
