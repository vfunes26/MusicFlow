package com.musicflow.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.musicflow.app.R
import com.musicflow.app.data.Song
import com.musicflow.app.ui.*
import com.musicflow.app.ui.theme.FlowBrush
import com.musicflow.app.ui.theme.FlowBrushWarm
import com.musicflow.app.ui.theme.TileBrushes

@Composable
fun fullLogoRes(): Int =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) R.drawable.logo_full_dark else R.drawable.logo_full

@Composable
fun BrandTitle(modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            append("Music ")
            withStyle(SpanStyle(brush = FlowBrush)) { append("Flow") }
        },
        modifier,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.ExtraBold,
        fontStyle = FontStyle.Italic,
    )
}

private val tiles = listOf(
    "fav" to R.string.fav_list,
    "top" to R.string.top_list,
    "recent" to R.string.recent_list,
    "new" to R.string.new_list,
    "unheard" to R.string.unheard_list,
    "singles" to R.string.singles,
)

@Composable
fun HomeScreen() {
    val ui = LocalUi.current
    val vm = ui.vm
    val songs = vm.songs
    val hidden = vm.state.homeHidden
    fun shown(bit: Int) = (hidden and bit) == 0
    val mix = remember(songs) { vm.dailyMix() }
    val recent = remember(songs, vm.state.recent) { vm.smartList("recent").take(20) }
    val top = remember(songs, vm.state.plays) { vm.smartList("top").take(20) }
    val fresh = remember(songs) { vm.smartList("new").take(20) }
    val favs = remember(songs, vm.state.favorites) { vm.smartList("fav").take(20) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.logo_symbol), null, Modifier.size(40.dp))
                Spacer(Modifier.width(10.dp))
                BrandTitle()
            }
        }
        if (songs.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(fullLogoRes()), null, Modifier.fillMaxWidth(0.7f), contentScale = ContentScale.FillWidth)
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.home_empty_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.home_empty_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientButton(stringResource(R.string.shuffle), MF.Shuffle, Modifier.weight(1f)) { vm.shuffleAll(songs) }
                    if (shown(HomeSection.MIX)) {
                        GradientButton(stringResource(R.string.home_mix), MF.Play, Modifier.weight(1f), FlowBrushWarm) { vm.play(mix, 0, false) }
                    }
                }
            }
            if (shown(HomeSection.CONTINUE) && recent.isNotEmpty()) { item { SongCarousel(stringResource(R.string.home_continue), recent) } }
            if (shown(HomeSection.TILES)) {
                item {
                    Column(Modifier.padding(top = 8.dp)) {
                        tiles.chunked(2).forEachIndexed { r, row ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                row.forEachIndexed { c, (key, res) ->
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .height(68.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(TileBrushes[(r * 2 + c) % TileBrushes.size])
                                            .clickable { ui.openDetail(DETAIL_SMART, key) }
                                            .padding(14.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Text(stringResource(res), color = Color.White, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (shown(HomeSection.TOP) && top.isNotEmpty()) { item { SongCarousel(stringResource(R.string.home_top), top) } }
            if (shown(HomeSection.NEW) && fresh.isNotEmpty()) { item { SongCarousel(stringResource(R.string.home_new), fresh) } }
            if (shown(HomeSection.FAVS) && favs.isNotEmpty()) { item { SongCarousel(stringResource(R.string.home_favs), favs) } }
            if (shown(HomeSection.YEAR)) {
                item {
                    val year = remember { java.time.LocalDate.now().year }
                    Box(
                        Modifier
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(FlowBrushWarm)
                            .clickable { ui.openDetail(DETAIL_YEAR, "") }
                            .padding(20.dp)
                    ) {
                        Column {
                            Text(stringResource(R.string.year_card_title, year), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text(stringResource(R.string.year_card_sub), color = Color.White.copy(alpha = 0.85f))
                        }
                        Icon(MF.Play, null, Modifier.align(Alignment.CenterEnd).size(36.dp), tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun SongCarousel(title: String, list: List<Song>) {
    val vm = LocalUi.current.vm
    Column(Modifier.padding(top = 8.dp)) {
        SectionTitle(title)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(list, key = { it.id }) { s ->
                Column(Modifier.width(140.dp).clickable { vm.playSong(s, list) }) {
                    Art(s, Modifier.size(140.dp), corner = 18.dp, size = 320)
                    Spacer(Modifier.height(6.dp))
                    Text(s.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                    Text(
                        s.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
