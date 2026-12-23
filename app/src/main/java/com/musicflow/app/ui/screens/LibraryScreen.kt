package com.musicflow.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musicflow.app.R
import com.musicflow.app.data.Song
import com.musicflow.app.ui.*
import com.musicflow.app.ui.theme.FlowBrush

@Composable
fun NameDialog(title: String, initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text(stringResource(R.string.playlist_name)) },
            )
        },
        confirmButton = { TextButton(onClick = { if (text.isNotBlank()) onConfirm(text) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun LibraryScreen() {
    var tab by rememberSaveable { mutableStateOf(0) }
    val tabs = listOf(R.string.lib_songs, R.string.lib_albums, R.string.lib_artists, R.string.lib_genres, R.string.lib_folders, R.string.lib_playlists)
    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.tab_library),
            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tabs.forEachIndexed { i, r -> Chip(stringResource(r), tab == i) { tab = i } }
        }
        when (tab) {
            0 -> SongsTab()
            1 -> AlbumsTab()
            2 -> ArtistsTab()
            3 -> GenresTab()
            4 -> FoldersTab()
            else -> PlaylistsTab()
        }
    }
}

@Composable
private fun SongsTab() {
    val vm = LocalUi.current.vm
    val list = remember(vm.songs, vm.state.sort) { vm.sortedSongs() }
    var sortMenu by remember { mutableStateOf(false) }
    val sortLabels = listOf(R.string.sort_title, R.string.sort_artist, R.string.sort_recent, R.string.sort_duration)
    if (list.isEmpty()) {
        EmptyState(stringResource(R.string.home_empty_title), stringResource(R.string.home_empty_body))
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { PlayShuffleRow(list) }
        item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.songs_count, list.size),
                    Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Box {
                    TextButton(onClick = { sortMenu = true }) {
                        Icon(MF.Sort, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(sortLabels[vm.state.sort.coerceIn(0, 3)]))
                    }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        sortLabels.forEachIndexed { i, r ->
                            DropdownMenuItem(text = { Text(stringResource(r)) }, onClick = { sortMenu = false; vm.setSort(i) })
                        }
                    }
                }
            }
        }
        items(list, key = { it.id }) { SongRow(it, list) }
    }
}

@Composable
private fun AlbumsTab() {
    val ui = LocalUi.current
    val vm = ui.vm
    var query by rememberSaveable { mutableStateOf("") }
    val q = com.musicflow.app.data.norm(query).trim()
    val searching = q.isNotEmpty()
    // Los álbumes de una sola canción se juntan en una fila "Sencillos" (salvo al buscar).
    val list = remember(vm.albums, q) {
        if (searching) vm.albums.filter { com.musicflow.app.data.norm(it.name + " " + it.artist).contains(q) }
        else vm.albums.filter { it.songs.size > 1 }
    }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text(stringResource(R.string.albums_search)) },
            leadingIcon = { Icon(MF.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        )
        LazyVerticalGrid(
            GridCells.Fixed(2),
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!searching && vm.singles.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ListRow(
                        title = stringResource(R.string.singles),
                        subtitle = stringResource(R.string.songs_count, vm.singles.size),
                        heart = false,
                    ) { ui.openDetail(DETAIL_SMART, "singles") }
                }
            }
            items(list, key = { it.id }) { a ->
                Column(Modifier.clickable { ui.openDetail(DETAIL_ALBUM, a.id.toString()) }) {
                    Art(a.songs.first(), Modifier.fillMaxWidth().aspectRatio(1f), corner = 18.dp, size = 400)
                    Spacer(Modifier.height(6.dp))
                    Text(a.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                    Text(
                        a.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistsTab() {
    val ui = LocalUi.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        items(ui.vm.artists, key = { it.name }) { a ->
            Row(
                Modifier.fillMaxWidth().clickable { ui.openDetail(DETAIL_ARTIST, a.name) }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Art(a.songs.first(), Modifier.size(52.dp), size = 160, circle = true)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(a.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                    Text(
                        stringResource(R.string.artist_sub, a.songs.size, a.albums),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun GenresTab() {
    val ui = LocalUi.current
    val genres = ui.vm.genres
    if (genres.isEmpty()) {
        EmptyState(stringResource(R.string.genres_empty_title), stringResource(R.string.genres_empty_body))
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        items(genres, key = { it.name }) { g ->
            ListRow(g.name, stringResource(R.string.songs_count, g.songs.size), false) { ui.openDetail(DETAIL_GENRE, g.name) }
        }
    }
}

@Composable
private fun FoldersTab() {
    val ui = LocalUi.current
    val vm = ui.vm
    if (vm.folders.isEmpty()) {
        EmptyState(stringResource(R.string.home_empty_title), stringResource(R.string.home_empty_body))
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Text(
                stringResource(R.string.folders_hint),
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        items(vm.folders, key = { it.path }) { f ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = f.included) { ui.openDetail(DETAIL_FOLDER, f.path) }
                    .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(f.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        f.path, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.songs_count, f.count),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = f.included, onCheckedChange = { vm.toggleFolder(f.path) })
            }
        }
    }
}

private val smartLists = listOf(
    "fav" to R.string.fav_list,
    "top" to R.string.top_list,
    "recent" to R.string.recent_list,
    "new" to R.string.new_list,
    "unheard" to R.string.unheard_list,
)

@Composable
private fun PlaylistsTab() {
    val ui = LocalUi.current
    val vm = ui.vm
    var newDialog by remember { mutableStateOf(false) }
    val counts = remember(vm.songs, vm.state) { smartLists.map { vm.smartList(it.first).size } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            OutlineButton(
                stringResource(R.string.new_playlist), MF.Add,
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
            ) { newDialog = true }
        }
        item { SectionTitle(stringResource(R.string.smart_lists)) }
        items(smartLists.size) { i ->
            val (key, res) = smartLists[i]
            ListRow(
                title = stringResource(res),
                subtitle = stringResource(R.string.songs_count, counts[i]),
                heart = key == "fav",
            ) { ui.openDetail(DETAIL_SMART, key) }
        }
        if (vm.state.playlists.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.my_playlists)) }
            items(vm.state.playlists, key = { it.id }) { p ->
                ListRow(
                    title = p.name,
                    subtitle = stringResource(R.string.songs_count, vm.songsOf(p.songIds).size),
                    heart = false,
                ) { ui.openDetail(DETAIL_PLAYLIST, p.id) }
            }
        }
    }
    if (newDialog) {
        NameDialog(stringResource(R.string.new_playlist), "", { vm.createPlaylist(it); newDialog = false }, { newDialog = false })
    }
}

@Composable
private fun ListRow(title: String, subtitle: String, heart: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(50.dp).clip(CircleShape).background(FlowBrush), contentAlignment = Alignment.Center) {
            Icon(if (heart) MF.Heart else MF.Queue, null, Modifier.size(24.dp), tint = Color.White)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------------------------------------------------------------- Detalle

@Composable
fun DetailScreen(kind: Int, key: String, onBack: () -> Unit) {
    val ui = LocalUi.current
    val vm = ui.vm

    var title = ""
    var subtitle = ""
    var list: List<Song> = emptyList()
    var playlistId: String? = null

    when (kind) {
        DETAIL_ALBUM -> vm.albums.firstOrNull { it.id.toString() == key }?.let {
            title = it.name; subtitle = it.artist; list = it.songs
        }
        DETAIL_ARTIST -> vm.artists.firstOrNull { it.name == key }?.let {
            title = it.name; subtitle = stringResource(R.string.artist_sub, it.songs.size, it.albums)
            list = it.songs.sortedBy { s -> com.musicflow.app.data.norm(s.title) }
        }
        DETAIL_GENRE -> vm.genres.firstOrNull { it.name == key }?.let {
            title = it.name; list = it.songs
        }
        DETAIL_FOLDER -> {
            title = key.substringAfterLast('/').ifEmpty { key }
            subtitle = key
            list = remember(key, vm.songs) { vm.songs.filter { it.folder == key } }
        }
        DETAIL_PLAYLIST -> vm.state.playlists.firstOrNull { it.id == key }?.let {
            title = it.name; playlistId = it.id; list = vm.songsOf(it.songIds)
        }
        else -> {
            val res = (smartLists + ("singles" to R.string.singles)).firstOrNull { it.first == key }?.second
            title = if (res != null) stringResource(res) else ""
            list = remember(key, vm.songs, vm.state) { vm.smartList(key) }
        }
    }
    if (kind == DETAIL_PLAYLIST && playlistId == null) {
        // La lista fue borrada.
        LaunchedEffect(Unit) { onBack() }
    }
    if (subtitle.isEmpty()) subtitle = stringResource(R.string.songs_count, list.size)

    var renameDialog by remember { mutableStateOf(false) }
    var deleteDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(MF.Back, stringResource(R.string.back)) }
            Text(title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (playlistId != null) {
                IconButton(onClick = { renameDialog = true }) { Icon(MF.Sort, stringResource(R.string.rename)) }
                IconButton(onClick = { deleteDialog = true }) { Icon(MF.Delete, stringResource(R.string.delete)) }
            }
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(list.firstOrNull(), Modifier.size(96.dp), corner = 20.dp, size = 300)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (kind != DETAIL_ARTIST) {
                    Text(stringResource(R.string.songs_count, list.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (list.isEmpty()) {
            EmptyState(stringResource(R.string.empty_list_title), stringResource(R.string.empty_list_body))
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                item { PlayShuffleRow(list) }
                items(list, key = { it.id }) { s ->
                    SongRow(s, list) { dismiss ->
                        val pid = playlistId
                        if (pid != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.remove_from_playlist)) },
                                onClick = { dismiss(); vm.removeFromPlaylist(pid, s.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    val pid = playlistId
    if (renameDialog && pid != null) {
        NameDialog(stringResource(R.string.rename), title, { vm.renamePlaylist(pid, it); renameDialog = false }, { renameDialog = false })
    }
    if (deleteDialog && pid != null) {
        AlertDialog(
            onDismissRequest = { deleteDialog = false },
            title = { Text(stringResource(R.string.delete_playlist_q)) },
            confirmButton = { TextButton(onClick = { deleteDialog = false; vm.deletePlaylist(pid) }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deleteDialog = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
