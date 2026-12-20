package com.cardvault.app

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.cardvault.app.backup.BackupManager
import com.cardvault.app.data.models.CardItem
import com.cardvault.app.data.models.formatCardForSharing
import com.cardvault.app.data.models.formatCardsForSharing
import com.cardvault.app.data.preferences.AppTheme
import com.cardvault.app.data.preferences.ThemePreferences
import com.cardvault.app.data.storage.SecureStore
import com.cardvault.app.import.ParsedCardDetails
import com.cardvault.app.ui.common.CardVaultHaptic
import com.cardvault.app.ui.common.performCardVaultHaptic
import com.cardvault.app.ui.home.HomeScreen
import com.cardvault.app.ui.home.SortOption
import com.cardvault.app.ui.importcard.ImportMethodScreen
import com.cardvault.app.ui.importcard.ImportReviewScreen
import com.cardvault.app.ui.importcard.PasteImportScreen
import com.cardvault.app.ui.settings.AboutPrivacyScreen
import com.cardvault.app.ui.settings.SettingsScreen
import com.cardvault.app.ui.theme.CardVaultTheme
import com.cardvault.app.ui.theme.LocalCardVaultColors
import com.cardvault.app.validation.CardValidator
import com.cardvault.app.validation.DuplicateCardDetector
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { CardVaultApp() }
    }
}

@Composable
fun CardVaultApp() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val store = remember { SecureStore(context) }
    val themePrefs = remember { ThemePreferences(context) }
    val currentTheme by themePrefs.themeFlow.collectAsState(initial = AppTheme.SYSTEM)
    val appLockEnabledState by themePrefs.appLockEnabledFlow.collectAsState(initial = null)
    val blockScreenshots by themePrefs.blockScreenshotsFlow.collectAsState(initial = false)
    val hapticsEnabled by themePrefs.hapticsEnabledFlow.collectAsState(initial = true)
    val scope = rememberCoroutineScope()

    var unlocked by remember { mutableStateOf(false) }
    var cards by remember { mutableStateOf(store.load()) }
    var screen by remember { mutableStateOf("home") }
    var selected by remember { mutableStateOf<CardItem?>(null) }
    var parsedDetailsForReview by remember { mutableStateOf<ParsedCardDetails?>(null) }
    var showManualAdd by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<CardItem?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedNetwork by remember { mutableStateOf("All") }
    var sortOption by remember { mutableStateOf(SortOption.FAVORITES_FIRST) }
    var isSearchVisible by remember { mutableStateOf(false) }

    var sharingCard by remember { mutableStateOf<CardItem?>(null) }
    var sharingCards by remember { mutableStateOf<List<CardItem>>(emptyList()) }
    var deletingCard by remember { mutableStateOf<CardItem?>(null) }
    var deletingCards by remember { mutableStateOf<List<CardItem>>(emptyList()) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var showDeleteAllFinalConfirm by remember { mutableStateOf(false) }

    var pendingCardToSave by remember { mutableStateOf<CardItem?>(null) }
    var duplicateExistingNickname by remember { mutableStateOf<String?>(null) }

    var pendingExportUri by remember { mutableStateOf<Uri?>(null) }
    var showExportPasswordDialog by remember { mutableStateOf(false) }

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var showRestorePasswordDialog by remember { mutableStateOf(false) }
    var restoreParseResult by remember { mutableStateOf<BackupManager.BackupParseResult?>(null) }
    var showReplaceConfirmDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            pendingExportUri = uri
            showExportPasswordDialog = true
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
            showRestorePasswordDialog = true
        }
    }

    val performSaveCard: (CardItem) -> Unit = { cardToSave ->
        val exists = cards.any { it.id == cardToSave.id }
        cards = if (exists) {
            cards.map { if (it.id == cardToSave.id) cardToSave else it }
        } else {
            cards + cardToSave
        }
        store.save(cards)
        performCardVaultHaptic(haptic, CardVaultHaptic.Success, hapticsEnabled)
        if (selected?.id == cardToSave.id) {
            selected = cardToSave
        }
        showManualAdd = false
        editingCard = null
        parsedDetailsForReview = null
        pendingCardToSave = null
        duplicateExistingNickname = null
        if (screen == "import_review") screen = "home"
    }

    val attemptSaveCard: (CardItem) -> Unit = { cardToSave ->
        val duplicate = DuplicateCardDetector.findDuplicate(cards, cardToSave.number, cardToSave.id)
        if (duplicate != null) {
            pendingCardToSave = cardToSave
            duplicateExistingNickname = duplicate.nickname
        } else {
            performSaveCard(cardToSave)
        }
    }

    val toggleFavorite: (CardItem) -> Unit = { card ->
        val updated = card.copy(isFavorite = !card.isFavorite)
        cards = cards.map { if (it.id == card.id) updated else it }
        store.save(cards)
        performCardVaultHaptic(haptic, CardVaultHaptic.Success, hapticsEnabled)
        if (selected?.id == card.id) {
            selected = updated
        }
    }

    val hasOpenDialog = showManualAdd || editingCard != null || sharingCard != null ||
            sharingCards.isNotEmpty() || deletingCard != null || deletingCards.isNotEmpty() ||
            showDeleteAllConfirm || showDeleteAllFinalConfirm ||
            pendingCardToSave != null || showExportPasswordDialog || showRestorePasswordDialog ||
            restoreParseResult != null || showReplaceConfirmDialog

    val isFilterOrSearchActive = isSearchVisible || searchQuery.isNotEmpty() ||
            selectedNetwork != "All" || sortOption != SortOption.FAVORITES_FIRST

    val canNavigateBack = hasOpenDialog || screen != "home" || isFilterOrSearchActive

    BackHandler(enabled = unlocked && canNavigateBack) {
        when {
            sharingCards.isNotEmpty() -> sharingCards = emptyList()
            deletingCards.isNotEmpty() -> deletingCards = emptyList()
            sharingCard != null -> sharingCard = null
            deletingCard != null -> deletingCard = null
            showDeleteAllFinalConfirm -> showDeleteAllFinalConfirm = false
            showDeleteAllConfirm -> showDeleteAllConfirm = false
            pendingCardToSave != null -> {
                pendingCardToSave = null
                duplicateExistingNickname = null
            }
            showExportPasswordDialog -> {
                showExportPasswordDialog = false
                pendingExportUri = null
            }
            showRestorePasswordDialog -> {
                showRestorePasswordDialog = false
                pendingRestoreUri = null
            }
            showReplaceConfirmDialog -> showReplaceConfirmDialog = false
            restoreParseResult != null -> restoreParseResult = null
            showManualAdd -> showManualAdd = false
            editingCard != null -> editingCard = null
            screen == "about_privacy" -> screen = "settings"
            screen == "detail" -> screen = "home"
            screen == "settings" -> screen = "home"
            screen == "import_method" -> screen = "home"
            screen == "paste_import" -> screen = "import_method"
            screen == "import_review" -> screen = "import_method"
            screen == "home" && isFilterOrSearchActive -> {
                searchQuery = ""
                selectedNetwork = "All"
                sortOption = SortOption.FAVORITES_FIRST
                isSearchVisible = false
            }
        }
    }

    LaunchedEffect(appLockEnabledState) {
        when (appLockEnabledState) {
            null -> {}
            false -> {
                unlocked = true
            }
            true -> {
                if (!unlocked) {
                    authenticate(context) { unlocked = true }
                }
            }
        }
    }

    LaunchedEffect(blockScreenshots) {
        val activity = context.findFragmentActivity()
        if (activity != null) {
            if (blockScreenshots) {
                activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    CardVaultTheme(appTheme = currentTheme) {
        if (appLockEnabledState == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LocalCardVaultColors.current.background)
            )
        } else if (!unlocked && appLockEnabledState == true) {
            LockScreen {
                authenticate(context) { unlocked = true }
            }
        } else {
            when (screen) {
                "home" -> HomeScreen(
                    cards = cards,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    selectedNetwork = selectedNetwork,
                    onSelectNetwork = { selectedNetwork = it },
                    sortOption = sortOption,
                    onSelectSortOption = { sortOption = it },
                    isSearchVisible = isSearchVisible,
                    onToggleSearchVisible = { isSearchVisible = !isSearchVisible },
                    onResetFilters = {
                        searchQuery = ""
                        selectedNetwork = "All"
                        sortOption = SortOption.FAVORITES_FIRST
                    },
                    hapticsEnabled = hapticsEnabled,
                    onAdd = { screen = "import_method" },
                    onOpenSettings = { screen = "settings" },
                    onOpen = { card -> selected = card; screen = "detail" },
                    onShareCard = { sharingCard = it },
                    onToggleFavorite = toggleFavorite,
                    onEditCard = { editingCard = it },
                    onDeleteSingleCard = { deletingCard = it },
                    onShareMultipleCards = { sharingCards = it },
                    onDeleteMultipleCards = { deletingCards = it }
                )
                "settings" -> SettingsScreen(
                    currentTheme = currentTheme,
                    onSelectTheme = { theme ->
                        scope.launch { themePrefs.setTheme(theme) }
                    },
                    appLockEnabled = appLockEnabledState == true,
                    onToggleAppLock = { enabled ->
                        performCardVaultHaptic(haptic, CardVaultHaptic.Selection, hapticsEnabled)
                        if (!enabled) {
                            unlocked = true
                        }
                        scope.launch { themePrefs.setAppLockEnabled(enabled) }
                    },
                    blockScreenshots = blockScreenshots,
                    onToggleBlockScreenshots = { block ->
                        performCardVaultHaptic(haptic, CardVaultHaptic.Selection, hapticsEnabled)
                        scope.launch { themePrefs.setBlockScreenshots(block) }
                    },
                    hapticsEnabled = hapticsEnabled,
                    onToggleHaptics = { enabled ->
                        performCardVaultHaptic(haptic, CardVaultHaptic.Selection, hapticsEnabled)
                        scope.launch { themePrefs.setHapticsEnabled(enabled) }
                    },
                    onExportBackup = {
                        exportLauncher.launch("cardvault-backup.json")
                    },
                    onRestoreBackup = {
                        restoreLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onDeleteAllData = {
                        showDeleteAllConfirm = true
                    },
                    onOpenAboutPrivacy = {
                        screen = "about_privacy"
                    },
                    onBack = { screen = "home" }
                )
                "about_privacy" -> AboutPrivacyScreen(
                    blockScreenshots = blockScreenshots,
                    hapticsEnabled = hapticsEnabled,
                    onBack = { screen = "settings" }
                )
                "import_method" -> ImportMethodScreen(
                    onBack = { screen = "home" },
                    onManualAdd = { screen = "home"; showManualAdd = true },
                    onPasteImport = { screen = "paste_import" },
                    onOcrResult = { parsed ->
                        performCardVaultHaptic(haptic, CardVaultHaptic.Success, hapticsEnabled)
                        parsedDetailsForReview = parsed
                        screen = "import_review"
                    }
                )
                "paste_import" -> PasteImportScreen(
                    onBack = { screen = "import_method" },
                    onParseComplete = { parsed ->
                        parsedDetailsForReview = parsed
                        screen = "import_review"
                    }
                )
                "import_review" -> parsedDetailsForReview?.let { initial ->
                    ImportReviewScreen(
                        initialDetails = initial,
                        onBack = { screen = "import_method" },
                        onSave = { newCard ->
                            attemptSaveCard(newCard)
                        }
                    )
                }
                "detail" -> selected?.let { card ->
                    Detail(
                        card = card,
                        onBack = { screen = "home" },
                        onEdit = { editingCard = card },
                        onDelete = {
                            deletingCard = card
                        },
                        onShareCard = { sharingCard = it }
                    )
                }
            }
        }

        if (showManualAdd) {
            EditDialog(
                existing = null,
                onDismiss = { showManualAdd = false }
            ) { card ->
                attemptSaveCard(card)
            }
        }

        if (editingCard != null) {
            EditDialog(
                existing = editingCard,
                onDismiss = { editingCard = null }
            ) { updatedCard ->
                attemptSaveCard(updatedCard)
            }
        }

        if (sharingCard != null) {
            val cardToShare = sharingCard!!
            AlertDialog(
                onDismissRequest = { sharingCard = null },
                title = { Text("Share card details?") },
                text = { Text("This will include the full card number and other saved card details.") },
                confirmButton = {
                    Button(
                        onClick = {
                            val formattedText = formatCardForSharing(cardToShare)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, formattedText)
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Share card details")
                            context.startActivity(shareIntent)
                            sharingCard = null
                        }
                    ) {
                        Text("Share")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { sharingCard = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (sharingCards.isNotEmpty()) {
            val cardsToShare = sharingCards
            AlertDialog(
                onDismissRequest = { sharingCards = emptyList() },
                title = { Text(if (cardsToShare.size == 1) "Share card details?" else "Share ${cardsToShare.size} cards?") },
                text = { Text("This will include full saved card details for the selected cards.") },
                confirmButton = {
                    Button(
                        onClick = {
                            val formattedText = if (cardsToShare.size == 1) {
                                formatCardForSharing(cardsToShare.first())
                            } else {
                                com.cardvault.app.data.models.formatCardsForSharing(cardsToShare)
                            }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, formattedText)
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Share card details")
                            context.startActivity(shareIntent)
                            sharingCards = emptyList()
                        }
                    ) {
                        Text("Share")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { sharingCards = emptyList() }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (deletingCard != null) {
            val cardToDelete = deletingCard!!
            AlertDialog(
                onDismissRequest = { deletingCard = null },
                title = { Text("Delete ${cardToDelete.nickname}?") },
                text = { Text("This card will be permanently removed from CardVault.") },
                confirmButton = {
                    Button(
                        onClick = {
                            cards = cards.filterNot { c -> c.id == cardToDelete.id }
                            store.save(cards)
                            deletingCard = null
                            if (selected?.id == cardToDelete.id) selected = null
                            screen = "home"
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingCard = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (deletingCards.isNotEmpty()) {
            val cardsToDelete = deletingCards
            AlertDialog(
                onDismissRequest = { deletingCards = emptyList() },
                title = { Text("Delete ${cardsToDelete.size} cards?") },
                text = { Text("These cards will be permanently removed from CardVault.") },
                confirmButton = {
                    Button(
                        onClick = {
                            val idsToDelete = cardsToDelete.map { it.id }.toSet()
                            cards = cards.filterNot { it.id in idsToDelete }
                            store.save(cards)
                            deletingCards = emptyList()
                            if (selected?.id in idsToDelete) selected = null
                            Toast.makeText(context, "${cardsToDelete.size} cards deleted", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingCards = emptyList() }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showDeleteAllConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteAllConfirm = false },
                title = { Text("Delete all CardVault data?") },
                text = { Text("This will permanently delete all saved cards. This cannot be undone.") },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteAllConfirm = false
                            authenticate(context) {
                                showDeleteAllFinalConfirm = true
                            }
                        }
                    ) {
                        Text("Continue")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteAllConfirm = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showDeleteAllFinalConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteAllFinalConfirm = false },
                title = { Text("Final confirmation") },
                text = { Text("Are you completely sure you want to permanently delete all ${cards.size} saved cards?") },
                confirmButton = {
                    Button(
                        onClick = {
                            cards = emptyList()
                            store.save(cards)
                            selected = null
                            showDeleteAllFinalConfirm = false
                            screen = "home"
                            Toast.makeText(context, "All data deleted", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text("Delete Everything")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteAllFinalConfirm = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (pendingCardToSave != null && duplicateExistingNickname != null) {
            val cardToSave = pendingCardToSave!!
            val nickname = duplicateExistingNickname!!
            AlertDialog(
                onDismissRequest = {
                    pendingCardToSave = null
                    duplicateExistingNickname = null
                },
                title = { Text("Card already exists") },
                text = { Text("A card with this number is already saved as:\n$nickname") },
                confirmButton = {
                    Button(
                        onClick = {
                            performSaveCard(cardToSave)
                        }
                    ) {
                        Text("Save anyway")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            pendingCardToSave = null
                            duplicateExistingNickname = null
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showExportPasswordDialog && pendingExportUri != null) {
            val uri = pendingExportUri!!
            var pwd by remember { mutableStateOf("") }
            var pwdConfirm by remember { mutableStateOf("") }
            var errorMsg by remember { mutableStateOf<String?>(null) }

            AlertDialog(
                onDismissRequest = {
                    showExportPasswordDialog = false
                    pendingExportUri = null
                },
                title = { Text("Create Backup Password") },
                text = {
                    Column {
                        Text("Choose a password to encrypt this backup file.", fontSize = 13.sp)
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = pwd,
                            onValueChange = { pwd = it; errorMsg = null },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = pwdConfirm,
                            onValueChange = { pwdConfirm = it; errorMsg = null },
                            label = { Text("Confirm password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (errorMsg != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(errorMsg!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (pwd.length < 4) {
                                errorMsg = "Password must be at least 4 characters"
                                return@Button
                            }
                            if (pwd != pwdConfirm) {
                                errorMsg = "Passwords do not match"
                                return@Button
                            }
                            val success = BackupManager.exportBackup(context, uri, cards, pwd.toCharArray())
                            if (success) {
                                Toast.makeText(context, "Backup exported successfully", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Failed to export backup", Toast.LENGTH_SHORT).show()
                            }
                            showExportPasswordDialog = false
                            pendingExportUri = null
                        }
                    ) {
                        Text("Export")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showExportPasswordDialog = false
                            pendingExportUri = null
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showRestorePasswordDialog && pendingRestoreUri != null) {
            val uri = pendingRestoreUri!!
            var pwd by remember { mutableStateOf("") }
            var errorMsg by remember { mutableStateOf<String?>(null) }

            AlertDialog(
                onDismissRequest = {
                    showRestorePasswordDialog = false
                    pendingRestoreUri = null
                },
                title = { Text("Enter Backup Password") },
                text = {
                    Column {
                        Text("Enter the password for this CardVault backup file.", fontSize = 13.sp)
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = pwd,
                            onValueChange = { pwd = it; errorMsg = null },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (errorMsg != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(errorMsg!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val result = BackupManager.readAndDecryptBackup(context, uri, pwd.toCharArray(), cards)
                            if (result == null) {
                                errorMsg = "Unable to open this backup. Check the password or backup file."
                            } else {
                                restoreParseResult = result
                                showRestorePasswordDialog = false
                                pendingRestoreUri = null
                            }
                        }
                    ) {
                        Text("Open Backup")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showRestorePasswordDialog = false
                            pendingRestoreUri = null
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (restoreParseResult != null) {
            val result = restoreParseResult!!
            AlertDialog(
                onDismissRequest = { restoreParseResult = null },
                title = { Text("Backup found") },
                text = {
                    Text("${result.importedCards.size} cards · ${result.duplicateCount} duplicates")
                },
                confirmButton = {
                    Column(horizontalAlignment = Alignment.End) {
                        Button(
                            onClick = {
                                cards = BackupManager.mergeCards(cards, result.importedCards)
                                store.save(cards)
                                Toast.makeText(context, "Cards merged successfully", Toast.LENGTH_SHORT).show()
                                restoreParseResult = null
                            }
                        ) {
                            Text("Merge with existing cards")
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                showReplaceConfirmDialog = true
                            }
                        ) {
                            Text("Replace existing cards")
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { restoreParseResult = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showReplaceConfirmDialog && restoreParseResult != null) {
            val result = restoreParseResult!!
            AlertDialog(
                onDismissRequest = { showReplaceConfirmDialog = false },
                title = { Text("Replace all existing cards?") },
                text = { Text("This will replace your current ${cards.size} saved cards with the ${result.importedCards.size} cards from the backup.") },
                confirmButton = {
                    Button(
                        onClick = {
                            cards = result.importedCards
                            store.save(cards)
                            Toast.makeText(context, "Cards replaced successfully", Toast.LENGTH_SHORT).show()
                            showReplaceConfirmDialog = false
                            restoreParseResult = null
                        }
                    ) {
                        Text("Replace")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReplaceConfirmDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    val colors = LocalCardVaultColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("CardVault", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = colors.primaryText)
        Spacer(Modifier.height(12.dp))
        Text("Your cards. Your control.", color = colors.secondaryText)
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onUnlock,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryText,
                contentColor = colors.surface
            )
        ) {
            Text("Unlock")
        }
    }
}

fun authenticate(context: Context, onSuccess: () -> Unit) {
    try {
        val activity: FragmentActivity = context.findFragmentActivity() ?: run {
            onSuccess()
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {}
            }
        )

        val bm = BiometricManager.from(activity)
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        }

        val infoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock CardVault")
            .setSubtitle("Authenticate to access your cards")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            infoBuilder.setAllowedAuthenticators(authenticators)
        } else {
            @Suppress("DEPRECATION")
            infoBuilder.setDeviceCredentialAllowed(true)
        }

        val info = infoBuilder.build()

        val canAuth = runCatching { bm.canAuthenticate(authenticators) }.getOrDefault(-1)
        if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
            prompt.authenticate(info)
        } else {
            onSuccess()
        }
    } catch (e: Exception) {
        onSuccess()
    }
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

@Composable
private fun Detail(
    card: CardItem,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShareCard: (CardItem) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalCardVaultColors.current
    var reveal by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "‹  ${card.nickname}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryText,
                    modifier = Modifier.clickable { onBack() }
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = { reveal = !reveal },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (reveal) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (reveal) "Hide details" else "Reveal details",
                        tint = colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(2.dp))
                IconButton(
                    onClick = { onShareCard(card) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share card details",
                        tint = colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                "Edit",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.primaryText,
                modifier = Modifier.clickable { onEdit() }
            )
        }

        Spacer(Modifier.height(28.dp))

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = colors.primaryText),
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(card.nickname, color = colors.surface, fontWeight = FontWeight.Medium)
                    if (card.network.isNotBlank()) {
                        Text(card.network, color = colors.secondaryText, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "•••• •••• •••• ${last4(card.number)}",
                    color = colors.surface,
                    fontSize = 20.sp
                )
                Spacer(Modifier.height(8.dp))
                Text("CARDVAULT", color = colors.secondaryText, fontSize = 10.sp)
            }
        }

        Spacer(Modifier.height(28.dp))

        Field(
            "CARD NUMBER",
            if (reveal) card.number else "•••• •••• •••• ${last4(card.number)}",
            copyable = true
        ) {
            copyToClipboard(context, "Card Number", card.number)
            Toast.makeText(context, "Card number copied", Toast.LENGTH_SHORT).show()
        }

        Field("CARDHOLDER", card.holder, copyable = true) {
            copyToClipboard(context, "Cardholder", card.holder)
            Toast.makeText(context, "Cardholder copied", Toast.LENGTH_SHORT).show()
        }

        Field("EXPIRY", card.expiry, copyable = true) {
            copyToClipboard(context, "Expiry", card.expiry)
            Toast.makeText(context, "Expiry copied", Toast.LENGTH_SHORT).show()
        }

        Field("CVV", if (reveal) card.cvv else "•••", copyable = true) {
            if (card.cvv.isNotBlank()) {
                copyToClipboard(context, "CVV", card.cvv)
                Toast.makeText(context, "CVV copied", Toast.LENGTH_SHORT).show()
            }
        }

        if (hasValidStatementDate(card.statementDay)) {
            HorizontalDivider(color = colors.border)
            Spacer(Modifier.height(12.dp))
            Text("STATEMENT DATE", fontSize = 10.sp, color = colors.secondaryText, letterSpacing = 1.sp)
            Text(card.statementDay.trim(), fontSize = 16.sp, color = colors.primaryText)
            Spacer(Modifier.height(24.dp))
        } else {
            Spacer(Modifier.height(16.dp))
        }

        OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.DeleteOutline, null, tint = colors.primaryText)
            Spacer(Modifier.width(8.dp))
            Text("Delete card", color = colors.primaryText)
        }
    }
}

@Composable
private fun Field(label: String, value: String, copyable: Boolean, onCopy: () -> Unit) {
    val colors = LocalCardVaultColors.current
    Column(Modifier.padding(vertical = 9.dp)) {
        Text(label, fontSize = 10.sp, color = colors.secondaryText, letterSpacing = 1.sp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(value.ifBlank { "—" }, fontSize = 16.sp, color = colors.primaryText, modifier = Modifier.weight(1f))
            if (copyable && value.isNotBlank()) {
                IconButton(onClick = onCopy) {
                    Icon(Icons.Default.ContentCopy, "Copy", tint = colors.secondaryText)
                }
            }
        }
    }
}

@Composable
private fun EditDialog(existing: CardItem?, onDismiss: () -> Unit, onSave: (CardItem) -> Unit) {
    var n by remember { mutableStateOf(existing?.nickname ?: "") }
    var num by remember { mutableStateOf(existing?.number ?: "") }
    var h by remember { mutableStateOf(existing?.holder ?: "") }
    var e by remember { mutableStateOf(existing?.expiry ?: "") }
    var cvv by remember { mutableStateOf(existing?.cvv ?: "") }
    var sd by remember { mutableStateOf(existing?.statementDay ?: "") }
    var net by remember { mutableStateOf(existing?.network ?: "") }

    val numberValidation = remember(num) { CardValidator.validateCardNumber(num) }
    val expiryValidation = remember(e) { CardValidator.validateExpiry(e) }
    val cvvValidation = remember(cvv) { CardValidator.validateCvv(cvv) }

    LaunchedEffect(num) {
        if (net.isBlank()) {
            val detected = CardValidator.detectNetwork(num)
            if (detected.isNotBlank()) net = detected
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add card" else "Edit card") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                listOf(
                    "Card name" to n,
                    "Card number" to num,
                    "Cardholder" to h,
                    "Expiry" to e,
                    "CVV (optional)" to cvv,
                    "Statement date" to sd,
                    "Network (optional)" to net
                ).forEachIndexed { idx, p ->
                    OutlinedTextField(
                        value = p.second,
                        onValueChange = { v ->
                            when (idx) {
                                0 -> n = v
                                1 -> {
                                    num = v.filter { c -> c.isDigit() || c == ' ' || c == '-' }
                                    val detected = CardValidator.detectNetwork(num)
                                    if (detected.isNotBlank()) net = detected
                                }
                                2 -> h = v
                                3 -> e = v
                                4 -> cvv = v
                                5 -> sd = v
                                6 -> net = v
                            }
                        },
                        label = { Text(p.first) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    )

                    if (idx == 1 && numberValidation.warningMessage != null) {
                        Text(
                            numberValidation.warningMessage,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                        )
                    }

                    if (idx == 3 && expiryValidation.warningMessage != null) {
                        Text(
                            expiryValidation.warningMessage,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                        )
                    }

                    if (idx == 4 && cvvValidation.warningMessage != null) {
                        Text(
                            cvvValidation.warningMessage,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalNet = net.ifBlank { CardValidator.detectNetwork(num) }
                    onSave(
                        CardItem(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            nickname = n,
                            number = num,
                            holder = h,
                            expiry = e,
                            cvv = cvv,
                            statementDay = sd,
                            network = finalNet,
                            isFavorite = existing?.isFavorite ?: false,
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                enabled = n.isNotBlank() && num.isNotBlank() && numberValidation.isValid
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun last4(s: String) = s.filter { it.isDigit() }.takeLast(4).padStart(4, '•')
private fun maskNetwork(s: String) = if (s.filter { it.isDigit() }.isNotEmpty()) "CARD" else "CARD"

private fun hasValidStatementDate(statementDay: String?): Boolean {
    if (statementDay.isNullOrBlank()) return false
    val trimmed = statementDay.trim()
    val lower = trimmed.lowercase()
    return lower != "n/a" && lower != "na" && lower != "not set" && lower != "none" && lower != "null"
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clipData = ClipData.newPlainText(label, value)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clipData.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    cb.setPrimaryClip(clipData)

    Handler(Looper.getMainLooper()).postDelayed({
        if (cb.hasPrimaryClip()) {
            val currentClip = cb.primaryClip?.getItemAt(0)?.text?.toString()
            if (currentClip == value) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    cb.clearPrimaryClip()
                } else {
                    cb.setPrimaryClip(ClipData.newPlainText("", ""))
                }
            }
        }
    }, 30000)
}
