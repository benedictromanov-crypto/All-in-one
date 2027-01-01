package com.example.data

import android.content.Context
import com.example.R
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
import java.security.SecureRandom

class CentralRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Sessão Google necessária para acessar dados.")
    }

    private fun currentUserName(): String {
        val user = auth.currentUser
        return user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore("@")
            ?: "Usuário Central"
    }

    private fun <T> observeUserCollection(
        collectionName: String,
        clazz: Class<T>,
        orderByField: String = "updatedAt"
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users").document(uid).collection(collectionName)
                .orderBy(orderByField, Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTasks(): Flow<List<TaskRecord>> = observeUserCollection("tasks", TaskRecord::class.java)
    fun observeProjects(): Flow<List<ProjectRecord>> = observeUserCollection("projects", ProjectRecord::class.java)
    fun observeEvents(): Flow<List<EventRecord>> = observeUserCollection("events", EventRecord::class.java, "startMillis")
    fun observeHabits(): Flow<List<HabitRecord>> = observeUserCollection("habits", HabitRecord::class.java)
    fun observeTransactions(): Flow<List<FinanceRecord>> = observeUserCollection("transactions", FinanceRecord::class.java, "dateMillis")
    fun observeNotes(): Flow<List<NoteRecord>> = observeUserCollection("notes", NoteRecord::class.java)
    fun observeDocuments(): Flow<List<DocumentRecord>> = observeUserCollection("documents", DocumentRecord::class.java)
    fun observeContacts(): Flow<List<ContactRecord>> = observeUserCollection("contacts", ContactRecord::class.java, "name")
    fun observeHomeItems(): Flow<List<HomeItemRecord>> = observeUserCollection("homeItems", HomeItemRecord::class.java)
    fun observeLifeItems(): Flow<List<LifeItemRecord>> = observeUserCollection("lifeItems", LifeItemRecord::class.java)

    fun observeUserSpaces(): Flow<List<SharedSpace>> = flow {
        val uid = requireUserId()
        val path = "spaces"
        emitAll(
            db.collection("spaces")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SharedSpace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSharedItems(spaceId: String): Flow<List<SharedItem>> = flow {
        val uid = requireUserId()
        require(spaceId.isNotBlank()) { "Espaço inválido" }
        val path = "spaces/$spaceId/sharedItems"
        emitAll(
            db.collection("spaces").document(spaceId).collection("sharedItems")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SharedItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSpaceMessages(spaceId: String): Flow<List<SpaceMessage>> = flow {
        val uid = requireUserId()
        require(spaceId.isNotBlank()) { "Espaço inválido" }
        val path = "spaces/$spaceId/messages"
        emitAll(
            db.collection("spaces").document(spaceId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SpaceMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "displayName" to currentUserName().take(100),
                    "email" to (user?.email ?: "").take(160),
                    "photoUrl" to (user?.photoUrl?.toString() ?: "").take(500),
                    "activeSpaceId" to "",
                    "favoriteTools" to listOf("calc", "notes", "vault", "ai"),
                    "dashboardWidgets" to listOf("summary", "calendar", "tasks", "finance", "favorites", "alerts"),
                    "accentColor" to "COBALT",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to currentUserName().take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun createUserDoc(collectionName: String, payload: Map<String, Any?>): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collectionName"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection(collectionName).document()
            docPath = ref.path
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun updateUserDoc(collectionName: String, docId: String, fields: Map<String, Any?>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collectionName/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val ref = db.collection("users").document(uid).collection(collectionName).document(docId)
            docPath = ref.path
            val updateMap = fields.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            ref.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun deleteUserDoc(collectionName: String, docId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collectionName/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val ref = db.collection("users").document(uid).collection(collectionName).document(docId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTask(task: TaskRecord): Result<String> {
        if (task.title.isBlank()) return Result.failure(IllegalArgumentException("Título obrigatório"))
        return createUserDoc("tasks", task.toCreateMap())
    }

    suspend fun updateTask(taskId: String, fields: Map<String, Any?>): Result<Unit> =
        updateUserDoc("tasks", taskId, fields)

    suspend fun deleteTask(taskId: String): Result<Unit> = deleteUserDoc("tasks", taskId)

    suspend fun addProject(project: ProjectRecord): Result<String> {
        if (project.title.isBlank()) return Result.failure(IllegalArgumentException("Título obrigatório"))
        return createUserDoc("projects", project.toCreateMap())
    }

    suspend fun updateProject(projectId: String, fields: Map<String, Any?>): Result<Unit> =
        updateUserDoc("projects", projectId, fields)

    suspend fun deleteProject(projectId: String): Result<Unit> = deleteUserDoc("projects", projectId)

    suspend fun addEvent(event: EventRecord): Result<String> {
        if (event.title.isBlank()) return Result.failure(IllegalArgumentException("Título obrigatório"))
        return createUserDoc("events", event.toCreateMap())
    }

    suspend fun updateEvent(eventId: String, fields: Map<String, Any?>): Result<Unit> =
        updateUserDoc("events", eventId, fields)

    suspend fun deleteEvent(eventId: String): Result<Unit> = deleteUserDoc("events", eventId)

    suspend fun addHabit(habit: HabitRecord): Result<String> {
        if (habit.title.isBlank()) return Result.failure(IllegalArgumentException("Hábito obrigatório"))
        return createUserDoc("habits", habit.toCreateMap())
    }

    suspend fun updateHabit(habitId: String, fields: Map<String, Any?>): Result<Unit> =
        updateUserDoc("habits", habitId, fields)

    suspend fun deleteHabit(habitId: String): Result<Unit> = deleteUserDoc("habits", habitId)

    suspend fun addTransaction(tx: FinanceRecord): Result<String> {
        if (tx.title.isBlank()) return Result.failure(IllegalArgumentException("Descrição obrigatória"))
        return createUserDoc("transactions", tx.toCreateMap())
    }

    suspend fun updateTransaction(txId: String, fields: Map<String, Any?>): Result<Unit> =
        updateUserDoc("transactions", txId, fields)

    suspend fun deleteTransaction(txId: String): Result<Unit> = deleteUserDoc("transactions", txId)

    suspend fun addNote(note: NoteRecord): Result<String> {
        if (note.title.isBlank()) return Result.failure(IllegalArgumentException("Título obrigatório"))
        return createUserDoc("notes", note.toCreateMap())
    }

    suspend fun updateNote(noteId: String, fields: Map<String, Any?>): Result<Unit> =
        updateUserDoc("notes", noteId, fields)

    suspend fun deleteNote(noteId: String): Result<Unit> = deleteUserDoc("notes", noteId)

    suspend fun addDocument(doc: DocumentRecord): Result<String> {
        if (doc.title.isBlank()) return Result.failure(IllegalArgumentException("Nome obrigatório"))
        return createUserDoc("documents", doc.toCreateMap())
    }

    suspend fun updateDocument(docId: String, fields: Map<String, Any?>): Result<Unit> =
        updateUserDoc("documents", docId, fields)

    suspend fun deleteDocument(docId: String): Result<Unit> = deleteUserDoc("documents", docId)

    suspend fun addContact(contact: ContactRecord): Result<String> {
        if (contact.name.isBlank()) return Result.failure(IllegalArgumentException("Nome obrigatório"))
        return createUserDoc("contacts", contact.toCreateMap())
    }

    suspend fun updateContact(contactId: String, fields: Map<String, Any?>): Result<Unit> =
        updateUserDoc("contacts", contactId, fields)

    suspend fun deleteContact(contactId: String): Result<Unit> = deleteUserDoc("contacts", contactId)

    suspend fun addHomeItem(item: HomeItemRecord): Result<String> {
        if (item.title.isBlank()) return Result.failure(IllegalArgumentException("Item obrigatório"))
        return createUserDoc("homeItems", item.toCreateMap())
    }

    suspend fun updateHomeItem(itemId: String, fields: Map<String, Any?>): Result<Unit> =
        updateUserDoc("homeItems", itemId, fields)

    suspend fun deleteHomeItem(itemId: String): Result<Unit> = deleteUserDoc("homeItems", itemId)

    suspend fun addLifeItem(item: LifeItemRecord): Result<String> {
        if (item.title.isBlank()) return Result.failure(IllegalArgumentException("Título obrigatório"))
        return createUserDoc("lifeItems", item.toCreateMap())
    }

    suspend fun updateLifeItem(itemId: String, fields: Map<String, Any?>): Result<Unit> =
        updateUserDoc("lifeItems", itemId, fields)

    suspend fun deleteLifeItem(itemId: String): Result<Unit> = deleteUserDoc("lifeItems", itemId)

    // --- Shared 2-User Space Ecosystem ---

    suspend fun createSpace(name: String): Result<SharedSpace> {
        val cleanName = name.trim().take(80)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Nome do espaço obrigatório"))
        val code = generateInviteCode()
        val docPath = "spaces/$code"
        return try {
            val uid = requireUserId()
            val myName = currentUserName().take(60)
            val payload = mapOf(
                "name" to cleanName,
                "inviteCode" to code,
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "memberNames" to mapOf(uid to myName),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("spaces").document(code).set(payload).await()
            Result.success(
                SharedSpace(
                    id = code,
                    name = cleanName,
                    inviteCode = code,
                    ownerId = uid,
                    memberUids = listOf(uid),
                    memberNames = mapOf(uid to myName)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinSpaceByCode(rawCode: String): Result<SharedSpace> {
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        if (code.length < 4) return Result.failure(IllegalArgumentException("Código de convite inválido"))
        val docPath = "spaces/$code"
        return try {
            val uid = requireUserId()
            val myName = currentUserName().take(60)
            val ref = db.collection("spaces").document(code)
            val snap = ref.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Espaço não encontrado para o código $code"))
            }
            val space = snap.toObject(SharedSpace::class.java)
                ?: return Result.failure(IllegalStateException("Espaço inválido"))
            if (!space.memberUids.contains(uid)) {
                val updatedMembers = (space.memberUids + uid).distinct().take(10)
                val updatedNames = space.memberNames.toMutableMap().apply { put(uid, myName) }
                ref.update(
                    mapOf(
                        "memberUids" to updatedMembers,
                        "memberNames" to updatedNames,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(space.copy(memberUids = updatedMembers, memberNames = updatedNames))
            } else {
                Result.success(space)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addSharedItem(space: SharedSpace, item: SharedItem): Result<String> {
        if (item.title.isBlank()) return Result.failure(IllegalArgumentException("Título obrigatório"))
        var docPath = "spaces/${space.id}/sharedItems"
        return try {
            val uid = requireUserId()
            val ref = db.collection("spaces").document(space.id).collection("sharedItems").document()
            docPath = ref.path
            val members = (space.memberUids + uid).distinct()
            val payload = mapOf(
                "kind" to item.kind.ifBlank { "TASK" },
                "title" to item.title.trim().take(180),
                "description" to item.description.take(4000),
                "category" to item.category.take(64),
                "amount" to item.amount.coerceIn(0.0, 999999999.0),
                "paidByUid" to item.paidByUid.ifBlank { uid },
                "paidByName" to item.paidByName.ifBlank { currentUserName() }.take(100),
                "splitMode" to item.splitMode.ifBlank { "EQUAL" },
                "splitRatio" to item.splitRatio.coerceIn(0.0, 100.0),
                "settled" to item.settled,
                "completed" to item.completed,
                "dueAtMillis" to item.dueAtMillis.coerceAtLeast(0L),
                "authorUid" to uid,
                "authorName" to currentUserName().take(100),
                "memberUids" to members,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSharedItem(spaceId: String, itemId: String, fields: Map<String, Any?>): Result<Unit> {
        val docPath = "spaces/$spaceId/sharedItems/$itemId"
        return try {
            requireUserId()
            val ref = db.collection("spaces").document(spaceId).collection("sharedItems").document(itemId)
            val updateMap = fields.toMutableMap().apply { this["updatedAt"] = FieldValue.serverTimestamp() }
            ref.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedItem(spaceId: String, itemId: String): Result<Unit> {
        val docPath = "spaces/$spaceId/sharedItems/$itemId"
        return try {
            requireUserId()
            db.collection("spaces").document(spaceId).collection("sharedItems").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendSpaceMessage(space: SharedSpace, text: String): Result<Unit> {
        val cleanText = text.trim().take(2000)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Mensagem vazia"))
        var docPath = "spaces/${space.id}/messages"
        return try {
            val uid = requireUserId()
            val ref = db.collection("spaces").document(space.id).collection("messages").document()
            docPath = ref.path
            val members = (space.memberUids + uid).distinct()
            val payload = mapOf(
                "text" to cleanText,
                "senderUid" to uid,
                "senderName" to currentUserName().take(100),
                "reaction" to "",
                "memberUids" to members,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reactToMessage(spaceId: String, messageId: String, reaction: String): Result<Unit> {
        val docPath = "spaces/$spaceId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("spaces").document(spaceId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "reaction" to reaction.take(16),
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

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rnd = SecureRandom()
        return buildString(8) {
            append("CN")
            repeat(6) { append(chars[rnd.nextInt(chars.length)]) }
        }
    }
}
