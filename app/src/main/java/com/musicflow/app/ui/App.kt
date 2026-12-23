package com.musicflow.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.musicflow.app.R
import com.musicflow.app.ui.screens.*

@Composable
fun AppRoot(vm: MainViewModel) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var detailKind by rememberSaveable { mutableStateOf(-1) }
    var detailKey by rememberSaveable { mutableStateOf("") }
    var playerOpen by rememberSaveable { mutableStateOf(false) }
    var pickIds by remember { mutableStateOf<List<Long>?>(null) }
    var newPlaylistFor by remember { mutableStateOf<List<Long>?>(null) }

    val ui = remember(vm) {
        Ui(
            vm = vm,
            openPlayer = { playerOpen = true },
            pickPlaylist = { pickIds = it },
            openDetail = { k, key -> detailKind = k; detailKey = key },
        )
    }

    BackHandler(enabled = detailKind >= 0 && !playerOpen) { detailKind = -1 }

    CompositionLocalProvider(LocalUi provides ui) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).statusBarsPadding()) {
                    when (tab) {
                        0 -> HomeScreen()
                        1 -> LibraryScreen()
                        2 -> SearchScreen()
                        else -> SettingsScreen()
                    }
                    if (detailKind >= 0) {
                        when (detailKind) {
                            DETAIL_YEAR -> YearScreen { detailKind = -1 }
                            DETAIL_DUPES -> DuplicatesScreen { detailKind = -1 }
                            else -> DetailScreen(detailKind, detailKey) { detailKind = -1 }
                        }
                    }
                }
                if (vm.current != null) MiniPlayer { playerOpen = true }
                NavigationBar {
                    val items = listOf(
                        Triple(MF.Home, R.string.tab_home, 0),
                        Triple(MF.Library, R.string.tab_library, 1),
                        Triple(MF.Search, R.string.tab_search, 2),
                        Triple(MF.Settings, R.string.tab_settings, 3),
                    )
                    items.forEach { (icon, label, index) ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { detailKind = -1; tab = index },
                            icon = { Icon(icon, null) },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = playerOpen,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                PlayerScreen { playerOpen = false }
            }
        }

        // Audios muy cortos: se pregunta una sola vez.
        if (vm.shortPrompt > 0) {
            AlertDialog(
                onDismissRequest = { vm.answerShort(false) },
                title = { Text(stringResource(R.string.short_title)) },
                text = { Text(stringResource(R.string.short_body, vm.shortPrompt)) },
                confirmButton = { TextButton(onClick = { vm.answerShort(true) }) { Text(stringResource(R.string.short_yes)) } },
                dismissButton = { TextButton(onClick = { vm.answerShort(false) }) { Text(stringResource(R.string.short_no)) } },
            )
        }

        // Selector de lista para "Añadir a lista".
        val ids = pickIds
        if (ids != null) {
            AlertDialog(
                onDismissRequest = { pickIds = null },
                title = { Text(stringResource(R.string.add_to_playlist)) },
                text = {
                    LazyColumn {
                        item {
                            Text(
                                stringResource(R.string.new_playlist),
                                Modifier.fillMaxWidth()
                                    .clickable { newPlaylistFor = ids; pickIds = null }
                                    .padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        items(vm.state.playlists, key = { it.id }) { p ->
                            Text(
                                p.name,
                                Modifier.fillMaxWidth()
                                    .clickable { vm.addToPlaylist(p.id, ids); pickIds = null }
                                    .padding(vertical = 12.dp),
                            )
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { pickIds = null }) { Text(stringResource(R.string.cancel)) } },
            )
        }
        val nf = newPlaylistFor
        if (nf != null) {
            NameDialog(
                stringResource(R.string.new_playlist), "",
                { vm.createPlaylist(it, nf); newPlaylistFor = null },
                { newPlaylistFor = null },
            )
        }
    }
}
