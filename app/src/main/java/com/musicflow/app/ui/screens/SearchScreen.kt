package com.musicflow.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.musicflow.app.R
import com.musicflow.app.data.norm
import com.musicflow.app.ui.*

@Composable
fun SearchScreen() {
    val vm = LocalUi.current.vm
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, vm.songs) {
        val tokens = norm(query).split(' ').filter { it.isNotBlank() }
        if (tokens.isEmpty()) emptyList() else vm.songs.filter { s -> tokens.all { it in s.searchKey } }
    }
    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.tab_search),
            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(MF.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(MF.Close, stringResource(R.string.close)) }
                }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        when {
            query.isBlank() -> EmptyState(stringResource(R.string.search_prompt_title), stringResource(R.string.search_prompt_body))
            results.isEmpty() -> EmptyState(stringResource(R.string.search_empty_title), stringResource(R.string.search_empty_body))
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                item { PlayShuffleRow(results) }
                items(results, key = { it.id }) { SongRow(it, results) }
            }
        }
    }
}
