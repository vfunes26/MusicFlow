package com.musicflow.app.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicflow.app.R
import com.musicflow.app.data.Song
import com.musicflow.app.ui.*
import com.musicflow.app.ui.theme.FlowBlue
import com.musicflow.app.ui.theme.FlowBrush
import com.musicflow.app.ui.theme.FlowBrushWarm
import com.musicflow.app.ui.theme.FlowCyan
import com.musicflow.app.ui.theme.FlowPink
import com.musicflow.app.ui.theme.FlowViolet

/** "Tu año con Music Flow": tarjetas que se deslizan y se comparten como texto. */
@Composable
fun YearScreen(onBack: () -> Unit) {
    val vm = LocalUi.current.vm
    val ctx = LocalContext.current
    BackHandler(onBack = onBack)

    val year = remember { java.time.LocalDate.now().year }
    val plays = vm.state.yearPlays[year].orEmpty()
    val topSongs: List<Pair<Song, Int>> = remember(plays, vm.songs) {
        plays.entries.sortedByDescending { it.value }
            .mapNotNull { e -> vm.songById(e.key)?.let { it to e.value } }
            .take(5)
    }
    val topArtists: List<Pair<String, Int>> = remember(plays, vm.songs) {
        val m = HashMap<String, Int>()
        plays.forEach { (id, n) -> vm.songById(id)?.let { m[it.artist] = (m[it.artist] ?: 0) + n } }
        m.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value }
    }
    val totalPlays = plays.values.sum()
    val minutes = (vm.state.yearMs[year] ?: 0L) / 60_000L

    val shareTitle = stringResource(R.string.year_share_title, year)
    val shareSummary = stringResource(R.string.year_share_summary, minutes, totalPlays)
    val shareSongs = stringResource(R.string.year_top_songs)
    val shareArtists = stringResource(R.string.year_top_artists)
    fun share() {
        val text = buildString {
            appendLine(shareTitle)
            appendLine(shareSummary)
            if (topSongs.isNotEmpty()) {
                appendLine()
                appendLine(shareSongs)
                topSongs.forEachIndexed { i, (s, _) -> appendLine("${i + 1}. ${s.title} — ${s.artist}") }
            }
            if (topArtists.isNotEmpty()) {
                appendLine()
                appendLine(shareArtists)
                topArtists.forEachIndexed { i, (a, _) -> appendLine("${i + 1}. $a") }
            }
            append("#MusicFlow")
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        ctx.startActivity(Intent.createChooser(send, null))
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(MF.Back, stringResource(R.string.back)) }
            Text(
                stringResource(R.string.year_card_title, year),
                Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
            )
        }
        if (totalPlays == 0) {
            EmptyState(stringResource(R.string.year_empty_title), stringResource(R.string.year_empty_body))
            return@Column
        }
        val pager = rememberPagerState { 4 }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
            val brush = when (page) {
                0 -> FlowBrush
                1 -> Brush.linearGradient(listOf(FlowViolet, FlowPink))
                2 -> Brush.linearGradient(listOf(FlowBlue, FlowViolet))
                else -> Brush.linearGradient(listOf(FlowCyan, FlowBlue))
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(brush)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                when (page) {
                    0 -> {
                        Image(painterResource(R.drawable.logo_symbol), null, Modifier.size(96.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("$year", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.year_minutes, minutes), color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(stringResource(R.string.year_plays, totalPlays), color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
                    }
                    1 -> YearList(stringResource(R.string.year_top_songs), topSongs.map { (s, n) -> s.title to "${s.artist} · ×$n" })
                    2 -> YearList(stringResource(R.string.year_top_artists), topArtists.map { (a, n) -> a to "×$n" })
                    else -> {
                        Text(stringResource(R.string.year_favs, vm.state.favorites.size), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.year_lists, vm.state.playlists.size), color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(24.dp))
                        OutlineButton(stringResource(R.string.share), MF.Next) { share() }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center) {
            repeat(4) { i ->
                Box(
                    Modifier
                        .padding(4.dp)
                        .size(if (pager.currentPage == i) 10.dp else 7.dp)
                        .clip(CircleShape)
                        .background(if (pager.currentPage == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                )
            }
        }
    }
}

@Composable
private fun YearList(title: String, rows: List<Pair<String, String>>) {
    Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
    Spacer(Modifier.height(16.dp))
    rows.forEachIndexed { i, (a, b) ->
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${i + 1}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, modifier = Modifier.width(32.dp))
            Column(Modifier.weight(1f)) {
                Text(a, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(b, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
