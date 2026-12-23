package com.musicflow.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.musicflow.app.R
import com.musicflow.app.ui.*
import com.musicflow.app.ui.theme.Accents
import com.musicflow.app.ui.theme.accentBrush

@Composable
fun SettingsScreen() {
    val ui = LocalUi.current
    val vm = ui.vm
    val ctx = LocalContext.current
    val st = vm.state
    val msgExported = stringResource(R.string.backup_exported)
    val msgError = stringResource(R.string.backup_error)

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportBackup().toByteArray()) } ?: error("no stream")
            }.isSuccess
            Toast.makeText(ctx, if (ok) msgExported else msgError, Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val n = runCatching {
                val text = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: error("no stream")
                vm.importBackup(text)
            }
            Toast.makeText(
                ctx,
                n.fold({ ctx.getString(R.string.backup_imported, it) }, { msgError }),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val m3uLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = uri.lastPathSegment.orEmpty().substringAfterLast('/').substringAfterLast(':').substringBeforeLast('.')
                .ifBlank { "M3U" }
            val n = runCatching {
                val text = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: error("no stream")
                vm.importM3u(name, text)
            }.getOrDefault(0)
            Toast.makeText(
                ctx,
                if (n > 0) ctx.getString(R.string.m3u_imported, n) else ctx.getString(R.string.m3u_none),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Text(
            stringResource(R.string.tab_settings),
            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        SectionTitle(stringResource(R.string.settings_theme))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark, R.string.theme_amoled).forEachIndexed { i, r ->
                Chip(stringResource(r), st.theme == i) { vm.setTheme(i) }
            }
        }

        SectionTitle(stringResource(R.string.settings_accent))
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Accents.forEachIndexed { i, a ->
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accentBrush(a))
                        .then(if (st.accent == i) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape) else Modifier)
                        .clickable { vm.setAccent(i) }
                )
            }
        }

        SectionTitle(stringResource(R.string.settings_interface))
        listOf(
            HomeSection.MIX to R.string.home_mix,
            HomeSection.CONTINUE to R.string.home_continue,
            HomeSection.TILES to R.string.settings_tiles,
            HomeSection.TOP to R.string.home_top,
            HomeSection.NEW to R.string.home_new,
            HomeSection.FAVS to R.string.home_favs,
            HomeSection.YEAR to R.string.settings_year_card,
        ).forEach { (bit, res) ->
            SwitchRow(stringResource(res), (st.homeHidden and bit) == 0) { vm.setHomeSection(bit, it) }
        }
        SwitchRow(stringResource(R.string.settings_minimal), st.minimalPlayer) { vm.setMinimal(it) }

        SectionTitle(stringResource(R.string.settings_library))
        Text(
            stringResource(R.string.settings_min_length),
            Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 10, 30, 60, 120).forEach { n ->
                Chip(if (n == 0) stringResource(R.string.settings_min_none) else "$n s", st.minSeconds == n) { vm.setMinSeconds(n) }
            }
        }
        OutlineButton(
            stringResource(R.string.settings_rescan), MF.Refresh,
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth(),
        ) { vm.loadLibrary(force = true) }
        OutlineButton(
            stringResource(R.string.dupes_title), MF.Queue,
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth(),
        ) { ui.openDetail(DETAIL_DUPES, "") }

        SectionTitle(stringResource(R.string.settings_sound))
        Text(
            stringResource(R.string.settings_fade),
            Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 2, 4, 6, 8).forEach { n ->
                Chip(if (n == 0) stringResource(R.string.fade_off) else "$n s", st.fadeSec == n) { vm.setFade(n) }
            }
        }

        SectionTitle(stringResource(R.string.settings_backup))
        Text(
            stringResource(R.string.backup_hint),
            Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlineButton(stringResource(R.string.backup_export), MF.Down, Modifier.weight(1f)) { exportLauncher.launch("musicflow-backup.json") }
            OutlineButton(stringResource(R.string.backup_import), MF.Add, Modifier.weight(1f)) { importLauncher.launch(arrayOf("*/*")) }
        }
        OutlineButton(
            stringResource(R.string.m3u_import), MF.Add,
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth(),
        ) { m3uLauncher.launch(arrayOf("*/*")) }

        SectionTitle(stringResource(R.string.settings_about))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(fullLogoRes()), null, Modifier.fillMaxWidth(0.55f))
            Text(stringResource(R.string.about_version, version), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.about_privacy),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.about_quality),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
