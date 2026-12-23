package com.musicflow.app.ui

import android.app.Application
import android.content.ComponentName
import android.os.SystemClock
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.musicflow.app.MusicFlowApp
import com.musicflow.app.data.Album
import com.musicflow.app.data.AppState
import com.musicflow.app.data.Artist
import com.musicflow.app.data.Backup
import com.musicflow.app.data.FolderInfo
import com.musicflow.app.data.Genre
import com.musicflow.app.data.norm
import com.musicflow.app.data.MediaRepo
import com.musicflow.app.data.Playlist
import com.musicflow.app.data.Song
import com.musicflow.app.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.random.Random

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = (app as MusicFlowApp).store

    // ---------- Estado guardado ----------
    var state by mutableStateOf(store.load())
        private set

    val favSet: Set<Long> by derivedStateOf { state.favorites.toHashSet() }

    private fun update(f: (AppState) -> AppState) {
        state = f(state)
        store.save(state)
    }

    // ---------- Biblioteca ----------
    var songs by mutableStateOf<List<Song>>(emptyList())
        private set
    var albums by mutableStateOf<List<Album>>(emptyList())
        private set
    var artists by mutableStateOf<List<Artist>>(emptyList())
        private set
    var genres by mutableStateOf<List<Genre>>(emptyList())
        private set
    var folders by mutableStateOf<List<FolderInfo>>(emptyList())
        private set
    var singles by mutableStateOf<List<Song>>(emptyList())
        private set
    /** Cuántos audios de menos de 10 s hay fuera de la biblioteca y aún no se preguntó (0 = no preguntar). */
    var shortPrompt by mutableIntStateOf(0)
        private set
    var loaded by mutableStateOf(false)
        private set
    private var allSongs: List<Song> = emptyList()
    private var byId: Map<Long, Song> = emptyMap()
    private var lastLoad = 0L

    private class Derived(
        val songs: List<Song>,
        val albums: List<Album>,
        val artists: List<Artist>,
        val genres: List<Genre>,
        val folders: List<FolderInfo>,
        val singles: List<Song>,
        val shortCount: Int,
    )

    private fun derive(all: List<Song>, st: AppState): Derived {
        val hidden = st.hidden.toHashSet()
        val excluded = st.excludedFolders.toHashSet()
        val minMs = st.minSeconds * 1000L
        val visible = all.filter { it.id !in hidden && it.durationMs >= minMs }
        val list = visible.filter { it.folder !in excluded }
        val al = list.groupBy { it.albumId }.map { (id, l) ->
            Album(id, l.first().album, l.first().artist, l.sortedBy { it.track })
        }.sortedBy { norm(it.name) }
        val ar = list.groupBy { it.artist }.map { (name, l) ->
            Artist(name, l, l.map { it.albumId }.distinct().size)
        }.sortedBy { norm(it.name) }
        val ge = list.filter { it.genre.isNotBlank() }.groupBy { it.genre }.map { (name, l) ->
            Genre(name, l)
        }.sortedBy { norm(it.name) }
        val fo = visible.groupBy { it.folder }.map { (path, l) ->
            FolderInfo(path, l.size, path !in excluded)
        }.sortedBy { norm(it.name) }
        val single = al.filter { it.songs.size == 1 }.flatMap { it.songs }
        val shortCount = if (!st.shortAsked && st.minSeconds == 10) all.count { it.durationMs < 10_000L } else 0
        return Derived(list, al, ar, ge, fo, single, shortCount)
    }

    private fun assign(d: Derived) {
        songs = d.songs
        byId = d.songs.associateBy { it.id }
        albums = d.albums
        artists = d.artists
        genres = d.genres
        folders = d.folders
        singles = d.singles
        shortPrompt = d.shortCount
    }

    private fun refilter() {
        val all = allSongs
        val st = state
        viewModelScope.launch {
            val d = withContext(Dispatchers.Default) { derive(all, st) }
            assign(d)
        }
    }

    fun loadLibrary(force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && loaded && now - lastLoad < 30_000) return
        lastLoad = now
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { MediaRepo.load(ctx) }
            val st = state
            val d = withContext(Dispatchers.Default) { derive(list, st) }
            allSongs = list
            assign(d)
            loaded = true
            tryRestore()
        }
    }

    fun songById(id: Long): Song? = byId[id]

    fun songsOf(ids: List<Long>): List<Song> = ids.mapNotNull { byId[it] }

    fun sortedSongs(): List<Song> = when (state.sort) {
        1 -> songs.sortedWith(compareBy({ com.musicflow.app.data.norm(it.artist) }, { com.musicflow.app.data.norm(it.title) }))
        2 -> songs.sortedByDescending { it.dateAdded }
        3 -> songs.sortedByDescending { it.durationMs }
        else -> songs
    }

    // Listas inteligentes
    fun smartList(key: String): List<Song> = when (key) {
        "fav" -> songsOf(state.favorites)
        "top" -> state.plays.entries.sortedByDescending { it.value }.mapNotNull { byId[it.key] }.take(100)
        "recent" -> songsOf(state.recent)
        "new" -> songs.sortedByDescending { it.dateAdded }.take(100)
        "unheard" -> songs.filter { state.plays[it.id] == null }
        "mix" -> dailyMix()
        "singles" -> singles
        else -> emptyList()
    }

    fun dailyMix(): List<Song> {
        val seed = java.time.LocalDate.now().toEpochDay()
        return songs.shuffled(Random(seed)).take(50)
    }

    // ---------- Reproductor ----------
    private var controller: MediaController? = null
    var current by mutableStateOf<Song?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var shuffle by mutableStateOf(false)
        private set
    var repeat by mutableIntStateOf(Player.REPEAT_MODE_OFF)
        private set
    var queue by mutableStateOf<List<Song>>(emptyList())
        private set
    var queueIndex by mutableIntStateOf(0)
        private set
    var sleepRemainingMs by mutableLongStateOf(0L)
        private set

    private var sleepEnd = 0L
    private var pendingMs = 0L
    private var countedId = -1L
    private var restored = false

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            sync(events.contains(Player.EVENT_TIMELINE_CHANGED))
            if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION) || events.contains(Player.EVENT_IS_PLAYING_CHANGED)) {
                persist()
            }
        }
    }

    init {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                c.setPlaybackSpeed(state.speed)
                sync(true)
                tryRestore()
            } catch (_: Exception) {
            }
        }, ContextCompat.getMainExecutor(ctx))
        syncPrefs()
        startTicker()
    }

    private fun sync(timeline: Boolean) {
        val c = controller ?: return
        isPlaying = c.isPlaying
        shuffle = c.shuffleModeEnabled
        repeat = c.repeatMode
        queueIndex = c.currentMediaItemIndex
        if (timeline) {
            queue = (0 until c.mediaItemCount).mapNotNull { i ->
                c.getMediaItemAt(i).mediaId.toLongOrNull()?.let { byId[it] }
            }
        }
        val song = c.currentMediaItem?.mediaId?.toLongOrNull()?.let { byId[it] }
        if (song?.id != current?.id) {
            current = song
            countedId = -1L
        }
        val d = c.duration
        durationMs = if (d != C.TIME_UNSET && d > 0) d else (song?.durationMs ?: 0L)
        positionMs = c.currentPosition.coerceAtLeast(0L)
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (true) {
                delay(500)
                val c = controller ?: continue
                if (c.isPlaying) {
                    positionMs = c.currentPosition.coerceAtLeast(0L)
                    countPlay(c.currentPosition)
                    pendingMs += 500L
                    if (pendingMs >= 30_000L) flushListen()
                }
                if (sleepEnd > 0L) {
                    val left = sleepEnd - SystemClock.elapsedRealtime()
                    if (left <= 0L) {
                        sleepEnd = 0L
                        sleepRemainingMs = 0L
                        c.pause()
                    } else {
                        sleepRemainingMs = left
                    }
                }
            }
        }
    }

    private fun countPlay(posMs: Long) {
        val s = current ?: return
        if (countedId == s.id) return
        if (posMs < minOf(20_000L, s.durationMs / 2)) return
        countedId = s.id
        val y = java.time.LocalDate.now().year
        update {
            val yp = it.yearPlays[y].orEmpty()
            it.copy(
                plays = it.plays + (s.id to ((it.plays[s.id] ?: 0) + 1)),
                recent = (listOf(s.id) + it.recent.filter { x -> x != s.id }).take(60),
                yearPlays = it.yearPlays + (y to (yp + (s.id to ((yp[s.id] ?: 0) + 1)))),
            )
        }
    }

    private fun flushListen() {
        if (pendingMs <= 0L) return
        val add = pendingMs
        pendingMs = 0L
        val y = java.time.LocalDate.now().year
        update { it.copy(yearMs = it.yearMs + (y to ((it.yearMs[y] ?: 0L) + add))) }
    }

    private fun toItem(s: Song): MediaItem = MediaItem.Builder()
        .setMediaId(s.id.toString())
        .setUri(s.uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(s.title)
                .setArtist(s.artist)
                .setAlbumTitle(s.album)
                .setArtworkUri(s.artUri)
                .build()
        )
        .build()

    private fun tryRestore() {
        val c = controller ?: return
        if (restored || !loaded) return
        restored = true
        if (c.mediaItemCount > 0) {
            sync(true)
            return
        }
        val items = songsOf(state.lastQueue)
        if (items.isEmpty()) return
        val idx = state.lastIndex.coerceIn(0, items.size - 1)
        c.setMediaItems(items.map(::toItem), idx, state.lastPos)
        c.prepare()
        sync(true)
    }

    fun persist() {
        flushListen()
        val c = controller ?: return
        if (c.mediaItemCount == 0) return
        update {
            it.copy(
                lastQueue = queue.map { s -> s.id },
                lastIndex = c.currentMediaItemIndex,
                lastPos = c.currentPosition.coerceAtLeast(0L),
            )
        }
    }

    fun play(list: List<Song>, start: Int = 0, shuffleOn: Boolean = false) {
        val c = controller ?: return
        if (list.isEmpty()) return
        c.shuffleModeEnabled = shuffleOn
        c.setMediaItems(list.map(::toItem), start.coerceIn(0, list.lastIndex), 0L)
        c.prepare()
        c.play()
    }

    fun playSong(song: Song, context: List<Song>) {
        val idx = context.indexOfFirst { it.id == song.id }
        if (idx >= 0) play(context, idx, false) else play(listOf(song))
    }

    fun shuffleAll(list: List<Song>) {
        if (list.isEmpty()) return
        play(list, Random.nextInt(list.size), true)
    }

    fun playNext(s: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) play(listOf(s)) else c.addMediaItem(c.currentMediaItemIndex + 1, toItem(s))
    }

    fun enqueue(s: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) play(listOf(s)) else c.addMediaItem(toItem(s))
    }

    fun removeFromQueue(index: Int) {
        controller?.removeMediaItem(index)
    }

    fun jumpTo(index: Int) {
        controller?.let {
            it.seekTo(index, 0L)
            it.play()
        }
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else {
            if (c.mediaItemCount == 0 && songs.isNotEmpty()) play(songs, 0, false) else c.play()
        }
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        positionMs = ms
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setSpeed(v: Float) {
        controller?.setPlaybackSpeed(v)
        update { it.copy(speed = v) }
    }

    fun setSleep(minutes: Int) {
        if (minutes <= 0) {
            sleepEnd = 0L
            sleepRemainingMs = 0L
        } else {
            sleepEnd = SystemClock.elapsedRealtime() + minutes * 60_000L
            sleepRemainingMs = minutes * 60_000L
        }
    }

    // ---------- Repetidas, carpetas y audios cortos ----------
    /** Grupos de canciones repetidas (mismo título y artista, duración parecida). La primera de cada grupo es la mejor. */
    fun duplicateGroups(): List<List<Song>> =
        songs.groupBy { norm(it.title) + "|" + norm(it.artist) + "|" + (it.durationMs / 4000L) }
            .values
            .filter { it.size > 1 }
            .map { g -> g.sortedWith(compareByDescending<Song> { it.qualityScore }.thenByDescending { it.size }) }

    /** Oculta las repetidas y pasa favoritas, listas y escuchas a la que se queda. No borra archivos. */
    fun mergeDuplicates(keep: Song, drops: List<Song>) {
        val dropIds = drops.map { it.id }.toSet()
        update { st ->
            val extra = dropIds.sumOf { st.plays[it] ?: 0 }
            val plays = if (extra > 0) st.plays - dropIds + (keep.id to ((st.plays[keep.id] ?: 0) + extra)) else st.plays - dropIds
            st.copy(
                favorites = st.favorites.map { if (it in dropIds) keep.id else it }.distinct(),
                playlists = st.playlists.map { p ->
                    p.copy(songIds = p.songIds.map { if (it in dropIds) keep.id else it }.distinct())
                },
                recent = st.recent.map { if (it in dropIds) keep.id else it }.distinct(),
                plays = plays,
                hidden = (st.hidden + dropIds).distinct(),
            )
        }
        refilter()
    }

    fun mergeAllDuplicates() {
        duplicateGroups().forEach { g -> mergeDuplicates(g.first(), g.drop(1)) }
    }

    fun restoreHidden() {
        update { it.copy(hidden = emptyList()) }
        refilter()
    }

    fun toggleFolder(path: String) {
        update { st ->
            val ex = if (path in st.excludedFolders) st.excludedFolders - path else st.excludedFolders + path
            st.copy(excludedFolders = ex)
        }
        refilter()
    }

    fun answerShort(include: Boolean) {
        update { it.copy(shortAsked = true, minSeconds = if (include) 0 else it.minSeconds) }
        refilter()
    }

    /** Importa una lista .m3u enlazando por nombre de archivo. Devuelve cuántas canciones se encontraron. */
    fun importM3u(name: String, text: String): Int {
        val byName = HashMap<String, Long>()
        allSongs.forEach { s -> byName.putIfAbsent(s.path.substringAfterLast('/').lowercase(), s.id) }
        val ids = text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { byName[it.substringAfterLast('/').substringAfterLast('\\').lowercase()] }
            .distinct()
            .toList()
        if (ids.isEmpty()) return 0
        createPlaylist(name, ids)
        return ids.size
    }

    // ---------- Favoritas y listas ----------
    fun toggleFavorite(id: Long) = update {
        if (id in it.favorites) it.copy(favorites = it.favorites - id) else it.copy(favorites = listOf(id) + it.favorites)
    }

    fun createPlaylist(name: String, ids: List<Long> = emptyList()): String {
        val id = UUID.randomUUID().toString()
        update { it.copy(playlists = it.playlists + Playlist(id, name.trim().ifBlank { "Playlist" }, ids)) }
        return id
    }

    fun addToPlaylist(pid: String, ids: List<Long>) = update { st ->
        st.copy(playlists = st.playlists.map { p ->
            if (p.id == pid) p.copy(songIds = (p.songIds + ids.filter { it !in p.songIds })) else p
        })
    }

    fun removeFromPlaylist(pid: String, songId: Long) = update { st ->
        st.copy(playlists = st.playlists.map { p ->
            if (p.id == pid) p.copy(songIds = p.songIds - songId) else p
        })
    }

    fun renamePlaylist(pid: String, name: String) = update { st ->
        st.copy(playlists = st.playlists.map { p -> if (p.id == pid) p.copy(name = name.trim().ifBlank { p.name }) else p })
    }

    fun deletePlaylist(pid: String) = update { st -> st.copy(playlists = st.playlists.filter { it.id != pid }) }

    // ---------- Ajustes ----------
    fun setTheme(v: Int) = update { it.copy(theme = v) }
    fun setAccent(v: Int) = update { it.copy(accent = v) }
    fun setSort(v: Int) = update { it.copy(sort = v) }
    fun setMinSeconds(v: Int) {
        update { it.copy(minSeconds = v) }
        refilter()
    }

    fun setFade(sec: Int) {
        update { it.copy(fadeSec = sec) }
        syncPrefs()
    }

    fun setMinimal(v: Boolean) = update { it.copy(minimalPlayer = v) }

    fun setHomeSection(bit: Int, visible: Boolean) = update {
        it.copy(homeHidden = if (visible) it.homeHidden and bit.inv() else it.homeHidden or bit)
    }

    /** El servicio de música lee el fundido desde aquí (mismo proceso). */
    private fun syncPrefs() {
        getApplication<Application>().getSharedPreferences("mf", android.content.Context.MODE_PRIVATE)
            .edit().putLong("fade_ms", state.fadeSec * 1000L).apply()
    }

    fun exportBackup(): String = Backup.export(state, songs)

    /** Devuelve cuántas canciones se pudieron enlazar. */
    fun importBackup(json: String): Int {
        val (st, matched) = Backup.import(json, state, songs)
        update { st }
        return matched
    }

    override fun onCleared() {
        persist()
        controller?.removeListener(listener)
        controller?.release()
        controller = null
        super.onCleared()
    }
}
