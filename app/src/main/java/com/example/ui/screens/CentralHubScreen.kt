package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.ContactRecord
import com.example.data.DocumentRecord
import com.example.data.HomeItemRecord
import com.example.data.LifeItemRecord
import com.example.data.NoteRecord
import com.example.data.SharedItem
import com.example.data.SharedSpace
import com.example.data.SpaceMessage
import com.example.data.UiState

enum class CentralTab(val label: String) {
    NOTES("Anotações"),
    SHARED("Espaço 2P"),
    ADMIN("Docs & Contatos"),
    HOME("Casa"),
    MEDIA("Entretenimento"),
    STUDY("Estudos"),
    HEALTH("Saúde"),
    TRAVEL("Viagens")
}

@Composable
fun CentralHubScreen(
    initialTab: CentralTab = CentralTab.NOTES,
    currentUid: String,
    notesState: UiState<List<NoteRecord>>,
    spacesState: UiState<List<SharedSpace>>,
    activeSpace: SharedSpace?,
    sharedItemsState: UiState<List<SharedItem>>,
    messagesState: UiState<List<SpaceMessage>>,
    documentsState: UiState<List<DocumentRecord>>,
    contactsState: UiState<List<ContactRecord>>,
    homeItemsState: UiState<List<HomeItemRecord>>,
    lifeItemsState: UiState<List<LifeItemRecord>>,
    onAddNote: (NoteRecord) -> Unit,
    onUpdateNote: (String, String, String, String, Boolean, Boolean, Boolean) -> Unit,
    onDeleteNote: (String) -> Unit,
    onCreateSpace: (String) -> Unit,
    onJoinSpace: (String) -> Unit,
    onSelectSpace: (String) -> Unit,
    onAddSharedItem: (SharedItem) -> Unit,
    onToggleSharedItem: (SharedItem) -> Unit,
    onDeleteSharedItem: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onReactMessage: (String, String) -> Unit,
    onAddDocument: (DocumentRecord) -> Unit,
    onToggleDocImportant: (DocumentRecord) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onAddContact: (ContactRecord) -> Unit,
    onDeleteContact: (String) -> Unit,
    onAddHomeItem: (HomeItemRecord) -> Unit,
    onToggleHomeItem: (HomeItemRecord) -> Unit,
    onAdjustPantry: (HomeItemRecord, Double) -> Unit,
    onAddToShopping: (HomeItemRecord) -> Unit,
    onDeleteHomeItem: (String) -> Unit,
    onAddLifeItem: (LifeItemRecord) -> Unit,
    onUpdateLifeProgress: (LifeItemRecord, Double, String) -> Unit,
    onDeleteLifeItem: (String) -> Unit,
    onCopy: (String) -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = activeTab.ordinal,
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            edgePadding = 12.dp
        ) {
            CentralTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1) }
                )
            }
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            when (activeTab) {
                CentralTab.NOTES -> NotesModuleView(
                    notesState = notesState,
                    onAddNote = onAddNote,
                    onUpdateNote = onUpdateNote,
                    onDeleteNote = onDeleteNote
                )
                CentralTab.SHARED -> SharedSpaceModuleView(
                    currentUid = currentUid,
                    spacesState = spacesState,
                    activeSpace = activeSpace,
                    sharedItemsState = sharedItemsState,
                    messagesState = messagesState,
                    onCreateSpace = onCreateSpace,
                    onJoinSpace = onJoinSpace,
                    onSelectSpace = onSelectSpace,
                    onAddSharedItem = onAddSharedItem,
                    onToggleSharedItem = onToggleSharedItem,
                    onDeleteSharedItem = onDeleteSharedItem,
                    onSendMessage = onSendMessage,
                    onReactMessage = onReactMessage,
                    onCopy = onCopy
                )
                CentralTab.ADMIN -> AdminDocsAndContactsView(
                    documentsState = documentsState,
                    contactsState = contactsState,
                    onAddDocument = onAddDocument,
                    onToggleDocImportant = onToggleDocImportant,
                    onDeleteDocument = onDeleteDocument,
                    onAddContact = onAddContact,
                    onDeleteContact = onDeleteContact
                )
                CentralTab.HOME -> HomeResidenceView(
                    homeItemsState = homeItemsState,
                    onAddHomeItem = onAddHomeItem,
                    onToggleComplete = onToggleHomeItem,
                    onAdjustPantry = onAdjustPantry,
                    onAddToShopping = onAddToShopping,
                    onDeleteHomeItem = onDeleteHomeItem
                )
                CentralTab.MEDIA -> EntertainmentMediaView(
                    lifeItemsState = lifeItemsState,
                    onAddLifeItem = onAddLifeItem,
                    onUpdateProgress = onUpdateLifeProgress,
                    onDeleteLifeItem = onDeleteLifeItem
                )
                CentralTab.STUDY -> StudiesModuleView(
                    lifeItemsState = lifeItemsState,
                    onAddLifeItem = onAddLifeItem,
                    onDeleteLifeItem = onDeleteLifeItem
                )
                CentralTab.HEALTH -> HealthAndTravelView(
                    mode = "HEALTH",
                    lifeItemsState = lifeItemsState,
                    onAddLifeItem = onAddLifeItem,
                    onDeleteLifeItem = onDeleteLifeItem
                )
                CentralTab.TRAVEL -> HealthAndTravelView(
                    mode = "TRAVEL",
                    lifeItemsState = lifeItemsState,
                    onAddLifeItem = onAddLifeItem,
                    onDeleteLifeItem = onDeleteLifeItem
                )
            }
        }
    }
}
