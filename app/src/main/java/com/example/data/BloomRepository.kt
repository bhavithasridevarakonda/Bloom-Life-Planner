package com.example.data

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

class BloomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Bloom.")

    private fun tasksCollection(uid: String) =
        db.collection("users").document(uid).collection("tasks")

    private fun focusSessionsCollection(uid: String) =
        db.collection("users").document(uid).collection("focus_sessions")

    fun observeTasks(userId: String): Flow<List<BloomTask>> = flow {
        val path = "users/$userId/tasks"
        emitAll(
            tasksCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BloomTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(compareBy({ it.dueDate }, { it.completed }, { it.title.lowercase() }))
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeFocusSessions(userId: String): Flow<List<FocusSession>> = flow {
        val path = "users/$userId/focus_sessions"
        emitAll(
            focusSessionsCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FocusSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun addTask(
        userId: String,
        title: String,
        description: String?,
        category: TaskCategory,
        dueDate: String,
        priority: TaskPriority?,
    ): Result<Unit> {
        var docPath = "users/$userId/tasks"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; please try again." }
            val trimmedTitle = title.trim()
            require(trimmedTitle.isNotEmpty() && trimmedTitle.length <= 120) {
                "Task title must be between 1 and 120 characters."
            }
            val cleanDesc = description?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanDesc == null || cleanDesc.length <= 500) {
                "Description must be 500 characters or fewer."
            }
            require(DATE_KEY_REGEX.matches(dueDate)) {
                "Please choose a valid due date."
            }

            val docRef = tasksCollection(uid).document()
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "title" to trimmedTitle,
                "description" to cleanDesc,
                "category" to category.label,
                "dueDate" to dueDate,
                "priority" to priority?.label,
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        userId: String,
        taskId: String,
        title: String,
        description: String?,
        category: TaskCategory,
        dueDate: String,
        priority: TaskPriority?,
        completed: Boolean,
    ): Result<Unit> {
        var docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; please try again." }
            require(taskId.isNotBlank()) { "Invalid task ID." }
            val trimmedTitle = title.trim()
            require(trimmedTitle.isNotEmpty() && trimmedTitle.length <= 120) {
                "Task title must be between 1 and 120 characters."
            }
            val cleanDesc = description?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanDesc == null || cleanDesc.length <= 500) {
                "Description must be 500 characters or fewer."
            }
            require(DATE_KEY_REGEX.matches(dueDate)) {
                "Please choose a valid due date."
            }

            val docRef = tasksCollection(uid).document(taskId)
            docPath = docRef.path
            val payload = linkedMapOf<String, Any>(
                "title" to trimmedTitle,
                "category" to category.label,
                "dueDate" to dueDate,
                "completed" to completed,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            payload["description"] = cleanDesc ?: FieldValue.delete()
            payload["priority"] = priority?.label ?: FieldValue.delete()

            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompletion(
        userId: String,
        taskId: String,
        completed: Boolean,
    ): Result<Unit> {
        var docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; please try again." }
            require(taskId.isNotBlank()) { "Invalid task ID." }
            val docRef = tasksCollection(uid).document(taskId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        var docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; please try again." }
            require(taskId.isNotBlank()) { "Invalid task ID." }
            val docRef = tasksCollection(uid).document(taskId)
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

    suspend fun recordFocusSession(
        userId: String,
        durationMinutes: Int,
        dateKey: String,
    ): Result<Unit> {
        var docPath = "users/$userId/focus_sessions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; please try again." }
            require(durationMinutes in 1..180) { "Session length must be 1..180 minutes." }
            require(DATE_KEY_REGEX.matches(dateKey)) { "Invalid session date." }
            val docRef = focusSessionsCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "durationMinutes" to durationMinutes.toLong(),
                "dateKey" to dateKey,
                "completed" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    private companion object {
        val DATE_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    }
}
