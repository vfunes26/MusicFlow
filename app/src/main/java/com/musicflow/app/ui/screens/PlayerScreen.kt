package com.musicflow.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.musicflow.app.R
import com.musicflow.app.data.formatTime
import com.musicflow.app.ui.*
import com.musicflow.app.ui.theme.FlowBrush
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

@Composable
fun FlowSeekBar(positionMs: Long, durationMs: Long, playing: Boolean, onSeek: (Long) -> Unit, modifier: Modifier = Modifier) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val progress = drag ?: if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val amp by animateFloatAsState(if (playing) 1f else 0f, tween(500), label = "amp")
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "phase",
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.outline

    Canvas(
        modifier
            .fillMaxWidth()
            .height(40.dp)
            .pointerInput(durationMs) {
                detectTapGestures { off ->
                    onSeek((off.x / size.width * durationMs).toLong().coerceIn(0L, durationMs))
                }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        drag?.let { p -> onSeek((p * durationMs).toLong()) }
                        drag = null
                    },
                    onDragCancel = { drag = null },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        drag = (change.position.x / size.width).coerceIn(0f, 1f)
                    },
                )
            }
    ) {
        val w = size.width
        val cy = size.height / 2f
        val px = w * progress
        val ampPx = 6.dp.toPx() * amp
        val wl = 28.dp.toPx()
        val k = (2 * PI).toFloat() / wl
        val path = Path()
        path.moveTo(0f, cy + sin(-phase) * ampPx)
        var x = 0f
        while (x <= px) {
            path.lineTo(x, cy + sin(x * k - phase) * ampPx)
            x += 3f
        }
        drawPath(
            path,
            Brush.horizontalGradient(listOf(primary, secondary), startX = 0f, endX = max(px, 1f)),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
        )
        drawLine(track, Offset(px, cy), Offset(w, cy), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Color.White, 8.dp.toPx(), Offset(px, cy + sin(px * k - phase) * ampPx))
    }
}

@Composable
fun MiniPlayer(onOpen: () -> Unit) {
    val vm = LocalUi.current.vm
    val song = vm.current ?: return
    val progress = if (vm.durationMs > 0) (vm.positionMs.toFloat() / vm.durationMs).coerceIn(0f, 1f) else 0f
    Column(
        Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onOpen)
    ) {
        Row(Modifier.padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(song, Modifier.size(44.dp), corner = 10.dp, size = 128)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                Text(
                    song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { vm.togglePlay() }) {
                Icon(
                    if (vm.isPlaying) MF.Pause else MF.Play,
                    stringResource(if (vm.isPlaying) R.string.pause else R.string.play),
                    Modifier.size(30.dp),
                )
            }
            IconButton(onClick = { vm.next() }) { Icon(MF.Next, stringResource(R.string.next)) }
        }
        Box(Modifier.fillMaxWidth().height(3.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))) {
            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(FlowBrush))
        }
    }
}

@Composable
fun PlayerScreen(onClose: () -> Unit) {
    val ui = LocalUi.current
    val vm = ui.vm
    val song = vm.current
    var showQueue by remember { mutableStateOf(false) }
    var sleepDialog by remember { mutableStateOf(false) }
    var speedMenu by remember { mutableStateOf(false) }

    BackHandler { if (showQueue) showQueue = false else onClose() }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), Color.Transparent)))
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(MF.Down, stringResource(R.string.close)) }
                Text(
                    stringResource(if (showQueue) R.string.player_queue else R.string.player_now),
                    Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = { showQueue = !showQueue }) {
                    Icon(MF.Queue, stringResource(R.string.player_queue), tint = if (showQueue) MaterialTheme.colorScheme.primary else LocalContentColor.current)
                }
            }

            if (showQueue) {
                val listState = rememberLazyListState()
                LaunchedEffect(vm.queueIndex) { if (vm.queue.isNotEmpty()) listState.scrollToItem(vm.queueIndex.coerceIn(0, vm.queue.lastIndex)) }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState) {
                    itemsIndexed(vm.queue) { i, s ->
                        val cur = i == vm.queueIndex
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.jumpTo(i) }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Art(s, Modifier.size(44.dp), corner = 8.dp, size = 128)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    s.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (cur) FontWeight.Bold else FontWeight.Normal,
                                    color = if (cur) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    s.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!cur) {
                                IconButton(onClick = { vm.removeFromQueue(i) }) {
                                    Icon(MF.Close, stringResource(R.string.remove_from_queue), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
                if (!vm.state.minimalPlayer) {
                    Art(song, Modifier.fillMaxWidth(0.86f).aspectRatio(1f), corner = 32.dp, size = 800)
                    Spacer(Modifier.weight(1f))
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(song?.title ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(song?.artist ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (song != null) {
                    val fav = song.id in vm.favSet
                    IconButton(onClick = { vm.toggleFavorite(song.id) }) {
                        Icon(
                            if (fav) MF.Heart else MF.HeartOutline,
                            stringResource(if (fav) R.string.remove_fav else R.string.add_fav),
                            tint = if (fav) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (song != null && song.qualityScore > 0) {
                val fmt = song.format.ifEmpty { "Audio" }
                val badge = if (song.kbps > 0) "$fmt · ${song.kbps} kbps · " + stringResource(R.string.quality_short, song.qualityScore)
                else "$fmt · " + stringResource(R.string.quality_short, song.qualityScore)
                Text(
                    badge,
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            FlowSeekBar(vm.positionMs, vm.durationMs, vm.isPlaying, { vm.seekTo(it) }, Modifier.padding(top = 8.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(formatTime(vm.positionMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Text(formatTime(vm.durationMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.toggleShuffle() }) {
                    Icon(MF.Shuffle, stringResource(R.string.shuffle), tint = if (vm.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { vm.previous() }, Modifier.size(56.dp)) { Icon(MF.Prev, stringResource(R.string.previous), Modifier.size(36.dp)) }
                Box(
                    Modifier.size(72.dp).clip(CircleShape).background(FlowBrush).clickable { vm.togglePlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (vm.isPlaying) MF.Pause else MF.Play,
                        stringResource(if (vm.isPlaying) R.string.pause else R.string.play),
                        Modifier.size(40.dp), tint = Color.White,
                    )
                }
                IconButton(onClick = { vm.next() }, Modifier.size(56.dp)) { Icon(MF.Next, stringResource(R.string.next), Modifier.size(36.dp)) }
                IconButton(onClick = { vm.cycleRepeat() }) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            MF.Repeat, stringResource(R.string.repeat),
                            tint = if (vm.repeat != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (vm.repeat == Player.REPEAT_MODE_ONE) {
                            Text("1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Box {
                    Chip("%.2fx".format(java.util.Locale.US, vm.state.speed).replace(".00x", "x").replace("0x", "x"), vm.state.speed != 1f) { speedMenu = true }
                    DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                        listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { v ->
                            DropdownMenuItem(text = { Text("${v}x") }, onClick = { speedMenu = false; vm.setSpeed(v) })
                        }
                    }
                }
                val sleepText = if (vm.sleepRemainingMs > 0) formatTime(vm.sleepRemainingMs) else stringResource(R.string.sleep_timer)
                Chip(sleepText, vm.sleepRemainingMs > 0) { sleepDialog = true }
                if (song != null) {
                    Chip(stringResource(R.string.add_to_playlist), false) { ui.pickPlaylist(listOf(song.id)) }
                }
            }
        }
    }

    if (sleepDialog) {
        AlertDialog(
            onDismissRequest = { sleepDialog = false },
            title = { Text(stringResource(R.string.sleep_timer)) },
            text = {
                Column {
                    listOf(0, 15, 30, 45, 60, 90).forEach { m ->
                        Text(
                            if (m == 0) stringResource(R.string.sleep_off) else stringResource(R.string.sleep_minutes, m),
                            Modifier.fillMaxWidth().clickable { sleepDialog = false; vm.setSleep(m) }.padding(vertical = 12.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { sleepDialog = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
