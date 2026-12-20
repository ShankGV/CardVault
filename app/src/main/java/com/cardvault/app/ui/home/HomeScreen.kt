package com.cardvault.app.ui.home

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardvault.app.R
import com.cardvault.app.data.models.CardItem
import com.cardvault.app.ui.common.CardVaultHaptic
import com.cardvault.app.ui.common.performCardVaultHaptic
import com.cardvault.app.ui.common.rememberTypewriterEasterEgg
import com.cardvault.app.ui.theme.LocalCardVaultColors
import kotlin.math.roundToInt

enum class SortOption(val displayName: String) {
    FAVORITES_FIRST("Favorites first"),
    RECENTLY_ADDED("Recently added"),
    OLDEST_ADDED("Oldest added"),
    NAME_AZ("Name A–Z"),
    NAME_ZA("Name Z–A"),
    CARD_NETWORK("Card network"),
    LAST_4("Last 4 digits")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    cards: List<CardItem>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedNetwork: String,
    onSelectNetwork: (String) -> Unit,
    sortOption: SortOption,
    onSelectSortOption: (SortOption) -> Unit,
    isSearchVisible: Boolean,
    onToggleSearchVisible: () -> Unit,
    onResetFilters: () -> Unit,
    hapticsEnabled: Boolean = true,
    onAdd: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpen: (CardItem) -> Unit,
    onShareCard: (CardItem) -> Unit,
    onToggleFavorite: (CardItem) -> Unit,
    onEditCard: (CardItem) -> Unit,
    onDeleteSingleCard: (CardItem) -> Unit,
    onShareMultipleCards: (List<CardItem>) -> Unit,
    onDeleteMultipleCards: (List<CardItem>) -> Unit
) {
    val colors = LocalCardVaultColors.current
    val haptic = LocalHapticFeedback.current

    var revealedCardIds by remember { mutableStateOf(setOf<String>()) }
    var selectedCards by remember { mutableStateOf(setOf<CardItem>()) }
    var isStacked by remember { mutableStateOf(true) }
    val isSelectionMode = selectedCards.isNotEmpty()

    BackHandler(enabled = isSelectionMode) {
        selectedCards = emptySet()
    }

    val standardNetworks = remember {
        listOf("Visa", "RuPay", "Mastercard", "Amex", "Discover", "JCB", "Diners Club")
    }

    val availableNetworks = remember(cards) {
        val presentNetworks = cards
            .map { normalizeNetworkName(it.network) }
            .filter { it.isNotBlank() }
            .distinct()
        val combined = (standardNetworks + presentNetworks).distinct()
        listOf("All") + combined
    }

    val filteredCards = remember(cards, searchQuery, selectedNetwork, sortOption) {
        val searched = cards.filter { matchesCardSearch(it, searchQuery, selectedNetwork) }
        when (sortOption) {
            SortOption.FAVORITES_FIRST -> searched.sortedWith(compareByDescending<CardItem> { it.isFavorite }.thenByDescending { it.createdAt })
            SortOption.RECENTLY_ADDED -> searched.sortedByDescending { it.createdAt }
            SortOption.OLDEST_ADDED -> searched.sortedBy { it.createdAt }
            SortOption.NAME_AZ -> searched.sortedBy { it.nickname.lowercase() }
            SortOption.NAME_ZA -> searched.sortedByDescending { it.nickname.lowercase() }
            SortOption.CARD_NETWORK -> searched.sortedBy { normalizeNetworkName(it.network).ifBlank { "ZZZ" } }
            SortOption.LAST_4 -> searched.sortedBy { last4Digits(it.number) }
        }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            if (!isSelectionMode) {
                FloatingActionButton(
                    onClick = onAdd,
                    containerColor = colors.primaryText,
                    contentColor = colors.surface
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add card")
                }
            }
        }
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(p)
                .padding(horizontal = 20.dp)
        ) {
            if (isSelectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { selectedCards = emptySet() },
                            modifier = Modifier.offset(x = (-12).dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Cancel selection",
                                tint = colors.primaryText
                            )
                        }
                        Text(
                            "${selectedCards.size} selected",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primaryText,
                            modifier = Modifier.offset(x = (-4).dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                selectedCards = if (selectedCards.size == filteredCards.size) emptySet() else filteredCards.toSet()
                                performCardVaultHaptic(haptic, CardVaultHaptic.Selection, hapticsEnabled)
                            }
                        ) {
                            Text(
                                if (selectedCards.size == filteredCards.size) "Deselect all" else "Select all",
                                fontSize = 13.sp,
                                color = colors.primaryText
                            )
                        }

                        IconButton(onClick = {
                            val listToShare = selectedCards.toList()
                            selectedCards = emptySet()
                            onShareMultipleCards(listToShare)
                        }) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "Share selected cards",
                                tint = colors.primaryText
                            )
                        }

                        IconButton(onClick = {
                            val listToDelete = selectedCards.toList()
                            selectedCards = emptySet()
                            onDeleteMultipleCards(listToDelete)
                        }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete selected cards",
                                tint = colors.primaryText
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        val easterEggState = rememberTypewriterEasterEgg(hapticsEnabled = hapticsEnabled)
                        val offsetY by animateDpAsState(
                            targetValue = if (easterEggState.isActive) (-3).dp else 0.dp,
                            label = "LogoOffsetAnimation"
                        )

                        Text(
                            "CardVault",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primaryText,
                            modifier = Modifier
                                .offset(y = offsetY)
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = easterEggState.trigger
                                )
                        )

                        if (easterEggState.isActive) {
                            Text(
                                text = easterEggState.displayedText,
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic,
                                color = colors.primaryText.copy(alpha = easterEggState.opacityAlpha),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleSearchVisible) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Search cards",
                                tint = if (isSearchVisible || searchQuery.isNotBlank() || selectedNetwork != "All") {
                                    colors.primaryText
                                } else {
                                    colors.secondaryText
                                }
                            )
                        }

                        var showSortMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sort cards",
                                    tint = if (sortOption != SortOption.FAVORITES_FIRST) colors.primaryText else colors.secondaryText
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                option.displayName,
                                                fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            onSelectSortOption(option)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = colors.primaryText
                            )
                        }
                    }
                }

                if (isSearchVisible || searchQuery.isNotBlank() || selectedNetwork != "All") {
                    Spacer(Modifier.height(12.dp))
                    CardSearchBar(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onClear = { onSearchQueryChange("") }
                    )
                    Spacer(Modifier.height(10.dp))
                    NetworkFilterRow(
                        availableNetworks = availableNetworks,
                        selectedNetwork = selectedNetwork,
                        onSelectNetwork = onSelectNetwork
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val subtitleText = if (searchQuery.isNotBlank() || selectedNetwork != "All" || sortOption != SortOption.FAVORITES_FIRST) {
                        if (filteredCards.size == 1) "1 of ${cards.size} card" else "${filteredCards.size} of ${cards.size} cards"
                    } else {
                        if (cards.size == 1) "YOUR CARDS · 1" else "YOUR CARDS · ${cards.size}"
                    }

                    Text(
                        text = subtitleText,
                        fontSize = 11.sp,
                        color = colors.secondaryText,
                        letterSpacing = 1.sp
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (searchQuery.isNotBlank() || selectedNetwork != "All" || sortOption != SortOption.FAVORITES_FIRST) {
                            Text(
                                text = "Reset filters",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.primaryText,
                                modifier = Modifier
                                    .clickable { onResetFilters() }
                                    .padding(end = 12.dp)
                            )
                        }

                        if (cards.size > 1 && searchQuery.isBlank() && selectedNetwork == "All") {
                            Surface(
                                onClick = {
                                    performCardVaultHaptic(haptic, CardVaultHaptic.Selection, hapticsEnabled)
                                    isStacked = !isStacked
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isStacked) Icons.Default.Layers else Icons.Default.ViewAgenda,
                                        contentDescription = null,
                                        tint = colors.primaryText,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isStacked) "Stacked" else "Expanded",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.primaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (cards.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "No cards yet",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primaryText
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Add your first card manually,\nfrom an image, or by pasting details.",
                        fontSize = 13.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onAdd,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryText,
                            contentColor = colors.surface
                        )
                    ) {
                        Text("Add Card")
                    }
                }
            } else if (filteredCards.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "No matching cards",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.primaryText
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Try changing your search or filters.",
                        fontSize = 13.sp,
                        color = colors.secondaryText
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onResetFilters) {
                        Text("Clear filters", color = colors.primaryText)
                    }
                }
            } else if (!isSelectionMode && searchQuery.isBlank() && selectedNetwork == "All" && filteredCards.size > 1) {
                InteractiveCardDeck(
                    cards = filteredCards,
                    isExpanded = !isStacked,
                    hapticsEnabled = hapticsEnabled,
                    onToggleExpand = { isStacked = !isStacked },
                    onOpenCard = { card -> onOpen(card) },
                    onLongClickCard = { card ->
                        performCardVaultHaptic(haptic, CardVaultHaptic.LongPress, hapticsEnabled)
                        selectedCards = setOf(card)
                    },
                    onToggleFavorite = { card ->
                        performCardVaultHaptic(haptic, CardVaultHaptic.Success, hapticsEnabled)
                        onToggleFavorite(card)
                    }
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filteredCards, key = { it.id }) { c ->
                        val isRevealed = revealedCardIds.contains(c.id)
                        val isSelected = selectedCards.contains(c)

                        SwipeableCardItem(
                            card = c,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            isRevealed = isRevealed,
                            hapticsEnabled = hapticsEnabled,
                            onOpen = { onOpen(c) },
                            onToggleSelect = {
                                performCardVaultHaptic(haptic, CardVaultHaptic.Selection, hapticsEnabled)
                                selectedCards = if (isSelected) selectedCards - c else selectedCards + c
                            },
                            onLongClick = {
                                if (!isSelectionMode) {
                                    performCardVaultHaptic(haptic, CardVaultHaptic.LongPress, hapticsEnabled)
                                    selectedCards = setOf(c)
                                }
                            },
                            onToggleFavorite = {
                                performCardVaultHaptic(haptic, CardVaultHaptic.Success, hapticsEnabled)
                                onToggleFavorite(c)
                            },
                            onToggleReveal = {
                                performCardVaultHaptic(haptic, CardVaultHaptic.Reveal, hapticsEnabled)
                                revealedCardIds = if (isRevealed) revealedCardIds - c.id else revealedCardIds + c.id
                            },
                            onShare = { onShareCard(c) },
                            onEdit = { onEditCard(c) },
                            onDelete = { onDeleteSingleCard(c) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InteractiveCardDeck(
    cards: List<CardItem>,
    isExpanded: Boolean,
    hapticsEnabled: Boolean,
    onToggleExpand: () -> Unit,
    onOpenCard: (CardItem) -> Unit,
    onLongClickCard: (CardItem) -> Unit,
    onToggleFavorite: (CardItem) -> Unit
) {
    val colors = LocalCardVaultColors.current
    val haptic = LocalHapticFeedback.current
    val cardHeight = 180.dp

    val targetSpacing = if (isExpanded) 196.dp else 48.dp
    val stackSpacing by animateDpAsState(
        targetValue = targetSpacing,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "DeckSpacingAnimation"
    )

    val totalHeight = stackSpacing * (cards.size - 1) + cardHeight

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight)
            .clickable {
                performCardVaultHaptic(haptic, CardVaultHaptic.Selection, hapticsEnabled)
                onToggleExpand()
            }
    ) {
        cards.forEachIndexed { index, card ->
            val topOffset = stackSpacing * index
            val targetScale = if (isExpanded) 1.0f else (1.0f - index * 0.02f).coerceAtLeast(0.88f)
            val targetAlpha = if (isExpanded) 1.0f else (1.0f - index * 0.025f).coerceAtLeast(0.85f)
            val targetShadow = if (isExpanded) 8f else maxOf(2f, 12f - index * 2.5f)

            val scaleFactor by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
                label = "CardScaleAnimation"
            )
            val alphaFactor by animateFloatAsState(
                targetValue = targetAlpha,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                label = "CardAlphaAnimation"
            )
            val shadowElevation by animateFloatAsState(
                targetValue = targetShadow,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                label = "CardShadowAnimation"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight)
                    .offset(y = topOffset)
                    .graphicsLayer {
                        scaleX = scaleFactor
                        scaleY = scaleFactor
                        alpha = alphaFactor
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                    .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                    .combinedClickable(
                        onClick = {
                            if (!isExpanded && index != 0) {
                                performCardVaultHaptic(haptic, CardVaultHaptic.Selection, hapticsEnabled)
                                onToggleExpand()
                            } else {
                                onOpenCard(card)
                            }
                        },
                        onLongClick = {
                            onLongClickCard(card)
                        }
                    ),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                shadowElevation = shadowElevation.dp
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                card.nickname,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primaryText
                            )
                            Spacer(Modifier.width(6.dp))
                            IconButton(
                                onClick = { onToggleFavorite(card) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = if (card.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = if (card.isFavorite) "Unmark favorite" else "Mark favorite",
                                    tint = if (card.isFavorite) colors.primaryText else colors.secondaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            card.network.ifBlank { maskNetwork(card.number) },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.secondaryText
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "•••• •••• •••• ${last4(card.number)}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.primaryText
                        )
                        if (card.holder.isNotBlank()) {
                            Text(
                                text = card.holder,
                                fontSize = 12.sp,
                                color = colors.secondaryText
                            )
                        }
                    }

                    if (isExpanded) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (card.expiry.isNotBlank()) {
                                Text(
                                    text = "EXP · ${card.expiry}",
                                    fontSize = 11.sp,
                                    color = colors.secondaryText
                                )
                            }
                            if (hasValidStatementDate(card.statementDay)) {
                                Text(
                                    text = "STMT · ${card.statementDay.trim()}",
                                    fontSize = 11.sp,
                                    color = colors.secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeableCardItem(
    card: CardItem,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    isRevealed: Boolean,
    hapticsEnabled: Boolean,
    onOpen: () -> Unit,
    onToggleSelect: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleReveal: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalCardVaultColors.current
    val haptic = LocalHapticFeedback.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val maxSwipePx = remember(density) { with(density) { (-180).dp.toPx() } }

    val animatedOffset by animateFloatAsState(
        targetValue = if (isSelectionMode) 0f else offsetX,
        label = "SwipeOffsetAnimation"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        if (animatedOffset < -10f && !isSelectionMode) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                    .padding(end = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        offsetX = 0f
                        onEdit()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit card",
                        tint = colors.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        offsetX = 0f
                        onShare()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share card",
                        tint = colors.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        offsetX = 0f
                        onDelete()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete card",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .fillMaxWidth()
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) colors.primaryText else colors.border,
                    shape = RoundedCornerShape(16.dp)
                )
                .pointerInput(isSelectionMode) {
                    if (!isSelectionMode) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                offsetX = if (offsetX < maxSwipePx / 2) maxSwipePx else 0f
                            },
                            onDragCancel = { offsetX = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                val newOffset = offsetX + dragAmount
                                offsetX = newOffset.coerceIn(maxSwipePx, 0f)
                            }
                        )
                    }
                }
                .combinedClickable(
                    onClick = {
                        if (animatedOffset < -10f) {
                            offsetX = 0f
                        } else if (isSelectionMode) {
                            onToggleSelect()
                        } else {
                            onOpen()
                        }
                    },
                    onLongClick = {
                        if (animatedOffset < -10f) {
                            offsetX = 0f
                        } else {
                            onLongClick()
                        }
                    }
                ),
            shape = RoundedCornerShape(16.dp),
            color = if (isSelected) colors.mutedSurface else colors.surface
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Selected",
                                tint = colors.primaryText,
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(end = 4.dp)
                            )
                        }
                        Text(
                            card.nickname,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primaryText
                        )
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = if (card.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = if (card.isFavorite) "Unmark favorite" else "Mark favorite",
                                tint = if (card.isFavorite) colors.primaryText else colors.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(2.dp))
                        IconButton(
                            onClick = onToggleReveal,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = if (isRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isRevealed) "Hide details" else "Reveal details",
                                tint = colors.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(2.dp))
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share card details",
                                tint = colors.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        card.network.ifBlank { maskNetwork(card.number) },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.secondaryText
                    )
                }

                Spacer(Modifier.height(8.dp))

                InlineCopyRow(
                    label = "Card number",
                    displayValue = if (isRevealed) card.number else "•••• ${last4(card.number)}",
                    rawCopyValue = card.number,
                    toastMessage = "Card number copied",
                    hapticsEnabled = hapticsEnabled
                )

                if (card.holder.isNotBlank()) {
                    InlineCopyRow(
                        label = "Cardholder",
                        displayValue = card.holder,
                        rawCopyValue = card.holder,
                        toastMessage = "Cardholder copied",
                        hapticsEnabled = hapticsEnabled
                    )
                }

                if (card.expiry.isNotBlank()) {
                    InlineCopyRow(
                        label = "Expiry",
                        displayValue = card.expiry,
                        rawCopyValue = card.expiry,
                        toastMessage = "Expiry copied",
                        hapticsEnabled = hapticsEnabled
                    )
                }

                if (card.cvv.isNotBlank()) {
                    InlineCopyRow(
                        label = "CVV",
                        displayValue = if (isRevealed) card.cvv else "•••",
                        rawCopyValue = card.cvv,
                        toastMessage = "CVV copied",
                        hapticsEnabled = hapticsEnabled
                    )
                }

                if (hasValidStatementDate(card.statementDay)) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Statement date · ${card.statementDay.trim()}",
                        fontSize = 12.sp,
                        color = colors.secondaryText
                    )
                }
            }
        }
    }
}

@Composable
fun CardSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCardVaultColors.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                "Search cards...",
                color = colors.secondaryText,
                fontSize = 14.sp
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = colors.secondaryText,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear search",
                        tint = colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedBorderColor = colors.primaryText,
            unfocusedBorderColor = colors.border,
            focusedTextColor = colors.primaryText,
            unfocusedTextColor = colors.primaryText
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun NetworkFilterRow(
    availableNetworks: List<String>,
    selectedNetwork: String,
    onSelectNetwork: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCardVaultColors.current
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        availableNetworks.forEach { network ->
            val isSelected = normalizeNetworkName(network).equals(normalizeNetworkName(selectedNetwork), ignoreCase = true) ||
                    (network == "All" && selectedNetwork == "All")

            Surface(
                onClick = { onSelectNetwork(network) },
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) colors.primaryText else colors.surface,
                border = if (isSelected) null else BorderStroke(1.dp, colors.border),
                modifier = Modifier.height(32.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = network,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) colors.surface else colors.primaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineCopyRow(
    label: String,
    displayValue: String,
    rawCopyValue: String,
    toastMessage: String,
    hapticsEnabled: Boolean
) {
    val colors = LocalCardVaultColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = colors.secondaryText,
            letterSpacing = 0.5.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayValue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.primaryText,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    copyToClipboard(context, label, rawCopyValue)
                    performCardVaultHaptic(haptic, CardVaultHaptic.Copy, hapticsEnabled)
                    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = colors.secondaryText,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

fun matchesCardSearch(card: CardItem, query: String, selectedNetwork: String): Boolean {
    val matchesNetwork = if (selectedNetwork == "All" || selectedNetwork.isBlank()) {
        true
    } else {
        val normalizedCardNet = normalizeNetworkName(card.network)
        val normalizedSelectedNet = normalizeNetworkName(selectedNetwork)
        normalizedCardNet.equals(normalizedSelectedNet, ignoreCase = true)
    }

    if (!matchesNetwork) return false

    val trimmedQuery = query.trim()
    if (trimmedQuery.isEmpty()) return true

    val q = trimmedQuery.lowercase()
    val nicknameMatch = card.nickname.lowercase().contains(q)
    val holderMatch = card.holder.lowercase().contains(q)
    val last4Match = last4Digits(card.number).contains(q)
    val networkMatch = card.network.lowercase().contains(q) || normalizeNetworkName(card.network).lowercase().contains(q)

    return nicknameMatch || holderMatch || last4Match || networkMatch
}

fun last4Digits(number: String): String = number.filter { it.isDigit() }.takeLast(4)

fun normalizeNetworkName(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return when (trimmed.lowercase()) {
        "visa" -> "Visa"
        "rupay" -> "RuPay"
        "mastercard", "master card", "mc" -> "Mastercard"
        "amex", "american express" -> "Amex"
        "discover" -> "Discover"
        "jCB" -> "JCB"
        "diners club", "diners", "dinersclub" -> "Diners Club"
        else -> trimmed.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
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
