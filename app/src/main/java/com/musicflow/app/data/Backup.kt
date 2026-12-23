package com.musicflow.app.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Copia de seguridad portátil (versión 2). Las canciones se guardan por "título + artista"
 * (no por ID de MediaStore), así se restauran en otro teléfono. Si una canción no existe,
 * solo se salta esa fila. Incluye listas, favoritas, veces escuchadas, últimas reproducidas y ajustes.
 */
object Backup {
    private fun key(s: Song) = norm(s.title) + "|" + norm(s.artist)

    fun export(state: AppState, songs: List<Song>): String {
        val byId = songs.associateBy { it.id }
        fun ref(id: Long): JSONObject? = byId[id]?.let { JSONObject().put("t", it.title).put("a", it.artist) }
        val root = JSONObject()
        root.put("app", "MusicFlow")
        root.put("version", 2)
        root.put("favorites", JSONArray().also { a -> state.favorites.mapNotNull(::ref).forEach { a.put(it) } })
        root.put("playlists", JSONArray().also { a ->
            state.playlists.forEach { p ->
                a.put(JSONObject().put("name", p.name).put("songs", JSONArray().also { sa ->
                    p.songIds.mapNotNull(::ref).forEach { sa.put(it) }
                }))
            }
        })
        root.put("plays", JSONArray().also { a ->
            state.plays.forEach { (id, n) -> ref(id)?.let { a.put(it.put("n", n)) } }
        })
        root.put("recent", JSONArray().also { a -> state.recent.mapNotNull(::ref).forEach { a.put(it) } })
        root.put("settings", JSONObject()
            .put("theme", state.theme).put("accent", state.accent).put("sort", state.sort)
            .put("fadeSec", state.fadeSec).put("minimalPlayer", state.minimalPlayer).put("homeHidden", state.homeHidden))
        return root.toString(2)
    }

    /** Devuelve el estado fusionado y cuántas canciones se pudieron enlazar. */
    fun import(json: String, current: AppState, songs: List<Song>): Pair<AppState, Int> {
        val index = HashMap<String, Long>()
        songs.forEach { index.putIfAbsent(key(it), it.id) }
        var matched = 0
        fun find(o: JSONObject): Long? =
            index[norm(o.optString("t")) + "|" + norm(o.optString("a"))]?.also { matched++ }

        val root = JSONObject(json)
        val favs = LinkedHashSet<Long>(current.favorites)
        root.optJSONArray("favorites")?.let { a ->
            for (i in 0 until a.length()) find(a.getJSONObject(i))?.let { favs.add(it) }
        }
        val pls = current.playlists.toMutableList()
        root.optJSONArray("playlists")?.let { a ->
            for (i in 0 until a.length()) {
                val p = a.getJSONObject(i)
                val ids = ArrayList<Long>()
                p.optJSONArray("songs")?.let { sa ->
                    for (j in 0 until sa.length()) find(sa.getJSONObject(j))?.let { ids.add(it) }
                }
                val name = p.optString("name")
                val existing = pls.indexOfFirst { it.name == name }
                if (existing >= 0) {
                    val merged = LinkedHashSet(pls[existing].songIds).apply { addAll(ids) }.toList()
                    pls[existing] = pls[existing].copy(songIds = merged)
                } else {
                    pls.add(Playlist(java.util.UUID.randomUUID().toString(), name, ids))
                }
            }
        }
        val plays = HashMap(current.plays)
        root.optJSONArray("plays")?.let { a ->
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val id = find(o) ?: continue
                plays[id] = maxOf(plays[id] ?: 0, o.optInt("n", 0))
            }
        }
        val recent = ArrayList<Long>()
        root.optJSONArray("recent")?.let { a ->
            for (i in 0 until a.length()) find(a.getJSONObject(i))?.let { recent.add(it) }
        }
        val mergedRecent = (current.recent + recent).distinct().take(60)

        var st = current.copy(favorites = favs.toList(), playlists = pls, plays = plays, recent = mergedRecent)
        root.optJSONObject("settings")?.let { o ->
            st = st.copy(
                theme = o.optInt("theme", st.theme),
                accent = o.optInt("accent", st.accent),
                sort = o.optInt("sort", st.sort),
                fadeSec = o.optInt("fadeSec", st.fadeSec),
                minimalPlayer = o.optBoolean("minimalPlayer", st.minimalPlayer),
                homeHidden = o.optInt("homeHidden", st.homeHidden),
            )
        }
        return st to matched
    }
}
