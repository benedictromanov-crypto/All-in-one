package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val displayName: String = "Usuário Central",
    val email: String = "",
    val photoUrl: String = "",
    val activeSpaceId: String = "",
    val favoriteTools: List<String> = listOf("calc_math", "notes", "vault", "ai_central"),
    val dashboardWidgets: List<String> = listOf("summary", "events", "tasks", "finance", "favorites", "alerts"),
    val accentColor: String = "COBALT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = "MEDIUM",
    val category: String = "Geral",
    val tags: List<String> = emptyList(),
    val subtasks: List<String> = emptyList(),
    val dueAtMillis: Long = 0L,
    val recurrence: String = "NONE",
    val completed: Boolean = false,
    val projectId: String = "",
    val assigneeName: String = "",
    val sharedSpaceId: String = "",
    val attachmentName: String = "",
    val comments: List<String> = emptyList(),
    val history: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any?> = mapOf(
        "title" to title.trim().take(180),
        "description" to description.take(4000),
        "priority" to priority.ifBlank { "MEDIUM" },
        "category" to category.ifBlank { "Geral" }.take(64),
        "tags" to tags.take(20),
        "subtasks" to subtasks.take(50),
        "dueAtMillis" to dueAtMillis.coerceAtLeast(0L),
        "recurrence" to recurrence.ifBlank { "NONE" },
        "completed" to completed,
        "projectId" to projectId.take(128),
        "assigneeName" to assigneeName.take(100),
        "sharedSpaceId" to sharedSpaceId.take(128),
        "attachmentName" to attachmentName.take(256),
        "comments" to comments.take(100),
        "history" to history.take(100),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }
}

@Keep
@IgnoreExtraProperties
data class ProjectRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val objective: String = "",
    val status: String = "BACKLOG",
    val milestones: List<String> = emptyList(),
    val startMillis: Long = 0L,
    val endMillis: Long = 0L,
    val ownerName: String = "",
    val progressPercent: Double = 0.0,
    val attachmentName: String = "",
    val history: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any?> = mapOf(
        "title" to title.trim().take(180),
        "objective" to objective.take(2000),
        "status" to status.ifBlank { "BACKLOG" },
        "milestones" to milestones.take(60),
        "startMillis" to startMillis.coerceAtLeast(0L),
        "endMillis" to endMillis.coerceAtLeast(0L),
        "ownerName" to ownerName.take(100),
        "progressPercent" to progressPercent.coerceIn(0.0, 100.0),
        "attachmentName" to attachmentName.take(256),
        "history" to history.take(100),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class EventRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val category: String = "Compromisso",
    val colorHex: String = "#6495FF",
    val startMillis: Long = 0L,
    val endMillis: Long = 0L,
    val recurrence: String = "NONE",
    val reminderMinutes: Long = 30L,
    val participants: List<String> = emptyList(),
    val completed: Boolean = false,
    val sharedSpaceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any?> {
        val safeStart = startMillis.coerceAtLeast(0L)
        val safeEnd = endMillis.coerceAtLeast(safeStart)
        return mapOf(
            "title" to title.trim().take(180),
            "description" to description.take(2000),
            "location" to location.take(240),
            "category" to category.take(64),
            "colorHex" to colorHex.take(16),
            "startMillis" to safeStart,
            "endMillis" to safeEnd,
            "recurrence" to recurrence.ifBlank { "NONE" },
            "reminderMinutes" to reminderMinutes.coerceIn(0L, 10080L),
            "participants" to participants.take(30),
            "completed" to completed,
            "sharedSpaceId" to sharedSpaceId.take(128),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class HabitRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val frequency: String = "DAILY",
    val reminderTime: String = "08:00",
    val streak: Long = 0L,
    val bestStreak: Long = 0L,
    val completedDates: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any?> = mapOf(
        "title" to title.trim().take(120),
        "frequency" to frequency.ifBlank { "DAILY" },
        "reminderTime" to reminderTime.take(16),
        "streak" to streak.coerceIn(0L, 100000L),
        "bestStreak" to bestStreak.coerceIn(0L, 100000L),
        "completedDates" to completedDates.take(400),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FinanceRecord(
    @DocumentId val id: String = "",
    val kind: String = "EXPENSE",
    val title: String = "",
    val description: String = "",
    val category: String = "Geral",
    val amount: Double = 0.0,
    val dateMillis: Long = 0L,
    val paymentMethod: String = "PIX",
    val source: String = "",
    val recurrence: String = "NONE",
    val paid: Boolean = true,
    val dueMillis: Long = 0L,
    val targetAmount: Double = 0.0,
    val limitAmount: Double = 0.0,
    val projectId: String = "",
    val receiptNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any?> = mapOf(
        "kind" to kind.ifBlank { "EXPENSE" },
        "title" to title.trim().take(160),
        "description" to description.take(1000),
        "category" to category.ifBlank { "Geral" }.take(64),
        "amount" to amount.coerceIn(0.0, 999999999.0),
        "dateMillis" to dateMillis.coerceAtLeast(0L),
        "paymentMethod" to paymentMethod.take(64),
        "source" to source.take(120),
        "recurrence" to recurrence.ifBlank { "NONE" },
        "paid" to paid,
        "dueMillis" to dueMillis.coerceAtLeast(0L),
        "targetAmount" to targetAmount.coerceIn(0.0, 999999999.0),
        "limitAmount" to limitAmount.coerceIn(0.0, 999999999.0),
        "projectId" to projectId.take(128),
        "receiptNote" to receiptNote.take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class NoteRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val content: String = "",
    val folder: String = "Geral",
    val subfolder: String = "",
    val noteType: String = "QUICK",
    val tags: List<String> = emptyList(),
    val linkedNoteIds: List<String> = emptyList(),
    val attachmentName: String = "",
    val pinned: Boolean = false,
    val favorite: Boolean = false,
    val archived: Boolean = false,
    val protectedNote: Boolean = false,
    val history: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any?> = mapOf(
        "title" to title.trim().take(200),
        "content" to content.take(40000),
        "folder" to folder.take(80),
        "subfolder" to subfolder.take(80),
        "noteType" to noteType.ifBlank { "QUICK" },
        "tags" to tags.take(25),
        "linkedNoteIds" to linkedNoteIds.take(30),
        "attachmentName" to attachmentName.take(256),
        "pinned" to pinned,
        "favorite" to favorite,
        "archived" to archived,
        "protectedNote" to protectedNote,
        "history" to history.take(50),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class DocumentRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "Pessoal",
    val expiryMillis: Long = 0L,
    val important: Boolean = false,
    val attachmentName: String = "",
    val mimeType: String = "",
    val notes: String = "",
    val history: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any?> = mapOf(
        "title" to title.trim().take(180),
        "category" to category.ifBlank { "Pessoal" }.take(64),
        "expiryMillis" to expiryMillis.coerceAtLeast(0L),
        "important" to important,
        "attachmentName" to attachmentName.take(256),
        "mimeType" to mimeType.take(128),
        "notes" to notes.take(2000),
        "history" to history.take(50),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ContactRecord(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val category: String = "Pessoal",
    val birthday: String = "",
    val notes: String = "",
    val history: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any?> = mapOf(
        "name" to name.trim().take(140),
        "phone" to phone.take(40),
        "email" to email.take(160),
        "address" to address.take(300),
        "category" to category.ifBlank { "Pessoal" }.take(64),
        "birthday" to birthday.take(32),
        "notes" to notes.take(2000),
        "history" to history.take(50),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class HomeItemRecord(
    @DocumentId val id: String = "",
    val section: String = "INVENTORY",
    val title: String = "",
    val category: String = "Geral",
    val location: String = "",
    val quantity: Double = 1.0,
    val minQuantity: Double = 1.0,
    val estimatedValue: Double = 0.0,
    val condition: String = "Bom",
    val dueMillis: Long = 0L,
    val ingredients: List<String> = emptyList(),
    val instructions: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any?> = mapOf(
        "section" to section.ifBlank { "INVENTORY" },
        "title" to title.trim().take(180),
        "category" to category.take(64),
        "location" to location.take(120),
        "quantity" to quantity.coerceIn(0.0, 1000000.0),
        "minQuantity" to minQuantity.coerceIn(0.0, 1000000.0),
        "estimatedValue" to estimatedValue.coerceIn(0.0, 999999999.0),
        "condition" to condition.take(64),
        "dueMillis" to dueMillis.coerceAtLeast(0L),
        "ingredients" to ingredients.take(80),
        "instructions" to instructions.take(8000),
        "completed" to completed,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LifeItemRecord(
    @DocumentId val id: String = "",
    val module: String = "MEDIA",
    val title: String = "",
    val subtype: String = "MOVIE",
    val status: String = "PLANNED",
    val rating: Double = 0.0,
    val progress: Double = 0.0,
    val target: Double = 100.0,
    val dateMillis: Long = 0L,
    val secondaryValue: String = "",
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val sharedFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any?> = mapOf(
        "module" to module.ifBlank { "MEDIA" },
        "title" to title.trim().take(200),
        "subtype" to subtype.ifBlank { "MOVIE" },
        "status" to status.take(64),
        "rating" to rating.coerceIn(0.0, 10.0),
        "progress" to progress.coerceIn(0.0, 1000000.0),
        "target" to target.coerceIn(0.0, 1000000.0),
        "dateMillis" to dateMillis.coerceAtLeast(0L),
        "secondaryValue" to secondaryValue.take(2000),
        "notes" to notes.take(4000),
        "tags" to tags.take(20),
        "sharedFlag" to sharedFlag,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SharedSpace(
    @DocumentId val id: String = "",
    val name: String = "",
    val inviteCode: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SharedItem(
    @DocumentId val id: String = "",
    val kind: String = "TASK",
    val title: String = "",
    val description: String = "",
    val category: String = "Geral",
    val amount: Double = 0.0,
    val paidByUid: String = "",
    val paidByName: String = "",
    val splitMode: String = "EQUAL",
    val splitRatio: Double = 50.0,
    val settled: Boolean = false,
    val completed: Boolean = false,
    val dueAtMillis: Long = 0L,
    val authorUid: String = "",
    val authorName: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SpaceMessage(
    @DocumentId val id: String = "",
    val text: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val reaction: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
