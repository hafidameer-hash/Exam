package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.games.GameCategory
import com.example.games.GameHostView
import com.example.games.GameScoreHelper
import com.example.games.MiniGameCatalog
import com.example.games.MiniGameFactory
import com.example.games.MiniGameInfo
import com.example.data.AccessibilityMode
import com.example.data.AccessibilityStatusResolver
import com.example.service.ServiceStateBus
import com.example.ui.viewmodel.MainViewModel

@Composable
fun GamesHubScreen(
    isServiceActive: Boolean,
    fallbackMode: AccessibilityMode,
    viewModel: MainViewModel,
    onShowToast: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val highScores by viewModel.gameHighScores.collectAsStateWithLifecycle()
    var selectedCategory by remember { mutableStateOf(GameCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var activeInAppGame by remember { mutableStateOf<MiniGameInfo?>(null) }

    val filteredGames = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim()
        MiniGameCatalog.allGames.filter { game ->
            val catOk = selectedCategory == GameCategory.ALL || game.category == selectedCategory
            val qOk = q.isEmpty() ||
                game.title.contains(q, ignoreCase = true) ||
                game.subtitle.contains(q, ignoreCase = true)
            catOk && qOk
        }
    }

    val groupedRows = remember(filteredGames) { filteredGames.chunked(2) }

    activeInAppGame?.let { game ->
        InAppGameDialog(
            game = game,
            bestScore = highScores[game.id],
            isServiceActive = isServiceActive,
            onScoreSave = { score ->
                viewModel.saveGameHighScore(game.id, score, game.higherIsBetter)
            },
            onPopOutFloating = {
                if (ServiceStateBus.openFloatingGame(game.id)) {
                    activeInAppGame = null
                    onShowToast("${game.title} dibuka di jendela mengambang.")
                } else {
                    onShowToast(AccessibilityStatusResolver.fallbackNoticeFor(game.title, fallbackMode))
                }
            },
            onDismiss = { activeInAppGame = null },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Mini Game",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${MiniGameCatalog.allGames.size} game offline • main langsung atau melayang",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = {
                            if (ServiceStateBus.openFloatingGame(null)) {
                                onShowToast("Jendela Game Mini mengambang dibuka.")
                            } else {
                                val firstGame = filteredGames.firstOrNull() ?: MiniGameCatalog.allGames.first()
                                activeInAppGame = firstGame
                                onShowToast(AccessibilityStatusResolver.fallbackNoticeFor("Game Mini", fallbackMode))
                            }
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_floating_game_picker_btn"),
                    ) {
                        Icon(Icons.Rounded.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isServiceActive) "Melayang" else "Main Cepat", maxLines = 1)
                    }
                }
            }

            // Search & Categories
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari Snake, 2048, Flappy, Minesweeper…") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("games_search_input"),
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GameCategory.entries.forEach { cat ->
                            val count = if (cat == GameCategory.ALL) {
                                MiniGameCatalog.allGames.size
                            } else {
                                MiniGameCatalog.allGames.count { it.category == cat }
                            }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text("${cat.label} ($count)") },
                                modifier = Modifier.testTag("game_filter_${cat.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            if (groupedRows.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Text("Game tidak ditemukan", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Coba kata kunci lain atau pilih kategori Semua.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(groupedRows) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { game ->
                            GameGridCard(
                                game = game,
                                bestScore = highScores[game.id],
                                modifier = Modifier.weight(1f),
                                onPlayInApp = { activeInAppGame = game },
                                onPlayFloating = {
                                    if (ServiceStateBus.openFloatingGame(game.id)) {
                                        onShowToast("${game.title} dibuka melayang.")
                                    } else {
                                        activeInAppGame = game
                                        onShowToast(AccessibilityStatusResolver.fallbackNoticeFor(game.title, fallbackMode))
                                    }
                                },
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameGridCard(
    game: MiniGameInfo,
    bestScore: Int?,
    onPlayInApp: () -> Unit,
    onPlayFloating: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(game.accentArgb)
    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier.testTag("game_card_${game.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = game.badge,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (bestScore != null && bestScore > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = GameScoreHelper.formatScore(game, bestScore),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                            )
                        }
                    } else {
                        Text(
                            text = game.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(
                text = game.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = onPlayInApp,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("play_game_${game.id}"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Main", maxLines = 1)
                }
                IconButton(
                    onClick = onPlayFloating,
                    modifier = Modifier.testTag("float_game_${game.id}"),
                ) {
                    Icon(
                        Icons.Rounded.OpenInFull,
                        contentDescription = "Main ${game.title} melayang",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun InAppGameDialog(
    game: MiniGameInfo,
    bestScore: Int?,
    isServiceActive: Boolean,
    onScoreSave: (Int) -> Unit,
    onPopOutFloating: () -> Unit,
    onDismiss: () -> Unit,
) {
    var score by remember(game.id) { mutableIntStateOf(0) }
    var status by remember(game.id) { mutableStateOf("") }
    var gameViewRef by remember(game.id) { mutableStateOf<GameHostView?>(null) }

    DisposableEffect(game.id) {
        onDispose {
            gameViewRef?.cleanup()
            gameViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .height(520.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(game.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        val bestLabel = if (bestScore != null && bestScore > 0) {
                            " • Terbaik: ${GameScoreHelper.formatScore(game, bestScore)}"
                        } else {
                            ""
                        }
                        val statusLabel = if (status.isNotBlank()) " • $status" else ""
                        Text(
                            text = "Skor: ${GameScoreHelper.formatScore(game, score)}$bestLabel$statusLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(game.accentArgb),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isServiceActive) {
                        IconButton(onClick = onPopOutFloating) {
                            Icon(Icons.Rounded.OpenInFull, contentDescription = "Buka melayang")
                        }
                    }
                    IconButton(onClick = { gameViewRef?.restartGame() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Ulangi game")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }

                // Live Game Canvas View
                AndroidView(
                    factory = { ctx ->
                        MiniGameFactory.createGameView(ctx, game).apply {
                            onScoreChanged = { s, st ->
                                score = s
                                status = st
                            }
                            onGameOver = { finalScore, _ ->
                                onScoreSave(finalScore)
                            }
                            gameViewRef = this
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }
}
