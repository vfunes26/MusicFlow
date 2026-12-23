package com.musicflow.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musicflow.app.R
import com.musicflow.app.data.Song
import com.musicflow.app.ui.*

/** Canciones repetidas: propone conservar la de mejor calidad. Solo se ocultan; no se borra ningún archivo. */
@Composable
fun DuplicatesScreen(onBack: () -> Unit) {
    val vm = LocalUi.current.vm
    BackHandler(onBack = onBack)
    val groups = remember(vm.songs) { vm.duplicateGroups() }
    val hiddenCount = vm.state.hidden.size

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(MF.Back, stringResource(R.string.back)) }
            Text(
                stringResource(R.string.dupes_title), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
            )
        }
        Text(
            stringResource(R.string.dupes_hint),
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (groups.isNotEmpty()) {
                GradientButton(stringResource(R.string.dupes_hide_all, groups.size), MF.Delete, Modifier.weight(1f)) { vm.mergeAllDuplicates() }
            }
            if (hiddenCount > 0) {
                OutlineButton(stringResource(R.string.dupes_restore, hiddenCount), MF.Refresh, Modifier.weight(1f)) { vm.restoreHidden() }
            }
        }
        if (groups.isEmpty()) {
            EmptyState(stringResource(R.string.dupes_none_title), stringResource(R.string.dupes_none_body))
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                items(groups, key = { g -> g.joinToString(",") { it.id.toString() } }) { g ->
                    Column(
                        Modifier
                            .padding(vertical = 6.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp)
                    ) {
                        g.forEachIndexed { i, s -> DupeRow(s, best = i == 0) }
                        Spacer(Modifier.height(8.dp))
                        OutlineButton(stringResource(R.string.dupes_hide_others), MF.Delete, Modifier.fillMaxWidth()) {
                            vm.mergeDuplicates(g.first(), g.drop(1))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DupeRow(s: Song, best: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Art(s, Modifier.size(44.dp), corner = 8.dp, size = 128)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(s.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            val fmt = s.format.ifEmpty { "Audio" }
            val kb = if (s.kbps > 0) " · ${s.kbps} kbps" else ""
            Text(
                "$fmt$kb · ${stringResource(R.string.quality_short, s.qualityScore)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                s.folder.substringAfterLast('/'), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (best) {
            Text(
                stringResource(R.string.dupes_keep),
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
