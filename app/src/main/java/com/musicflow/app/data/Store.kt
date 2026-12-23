package com.musicflow.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

/** Todo lo que Music Flow recuerda. Se guarda en un solo archivo JSON, sin base de datos pesada. */
data class AppState(
    val favorites: List<Long> = emptyList(),          // más reciente primero
    val playlists: List<Playlist> = emptyList(),
    val plays: Map<Long, Int> = emptyMap(),
    val recent: List<Long> = emptyList(),             // últimas reproducidas, máx. 60
    val yearPlays: Map<Int, Map<Long, Int>> = emptyMap(),
    val yearMs: Map<Int, Long> = emptyMap(),          // tiempo escuchado por año
    val hidden: List<Long> = emptyList(),             // repetidas ocultas (no se borra ningún archivo)
    val excludedFolders: List<String> = emptyList(),
    val theme: Int = 0,                               // 0 sistema, 1 claro, 2 oscuro, 3 AMOLED
    val accent: Int = 0,
    val minSeconds: Int = 10,
    val shortAsked: Boolean = false,                  // ya se preguntó por los audios muy cortos
    val sort: Int = 0,                                // 0 título, 1 artista, 2 recientes, 3 duración
    val speed: Float = 1f,
    val fadeSec: Int = 0,                             // fundido entre canciones
    val homeHidden: Int = 0,                          // máscara de secciones ocultas en Inicio
    val minimalPlayer: Boolean = false,
    val lastQueue: List<Long> = emptyList(),
    val lastIndex: Int = 0,
    val lastPos: Long = 0L,
)

class Store(private val file: File) {
    private val io = Executors.newSingleThreadExecutor()

    fun load(): AppState = try {
        if (!file.exists()) AppState() else parse(JSONObject(file.readText()))
    } catch (_: Exception) {
        AppState()
    }

    fun save(s: AppState) {
        io.execute {
            try {
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.writeText(toJson(s).toString())
                if (!tmp.renameTo(file)) {
                    file.writeText(tmp.readText())
                    tmp.delete()
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun longs(a: JSONArray?): List<Long> =
        if (a == null) emptyList() else List(a.length()) { a.getLong(it) }

    private fun strings(a: JSONArray?): List<String> =
        if (a == null) emptyList() else List(a.length()) { a.getString(it) }

    private fun arr(l: List<Long>) = JSONArray().also { j -> l.forEach { j.put(it) } }

    private fun idCounts(o: JSONObject?): Map<Long, Int> {
        val m = HashMap<Long, Int>()
        o?.keys()?.forEach { k -> k.toLongOrNull()?.let { id -> m[id] = o.getInt(k) } }
        return m
    }

    private fun parse(o: JSONObject): AppState {
        val pls = o.optJSONArray("playlists")
        val playlists = if (pls == null) emptyList() else List(pls.length()) {
            val p = pls.getJSONObject(it)
            Playlist(p.getString("id"), p.getString("name"), longs(p.optJSONArray("songs")))
        }
        val yp = HashMap<Int, Map<Long, Int>>()
        o.optJSONObject("yearPlays")?.let { j ->
            j.keys().forEach { k -> k.toIntOrNull()?.let { y -> yp[y] = idCounts(j.optJSONObject(k)) } }
        }
        val ym = HashMap<Int, Long>()
        o.optJSONObject("yearMs")?.let { j ->
            j.keys().forEach { k -> k.toIntOrNull()?.let { y -> ym[y] = j.optLong(k, 0L) } }
        }
        return AppState(
            favorites = longs(o.optJSONArray("favorites")),
            playlists = playlists,
            plays = idCounts(o.optJSONObject("plays")),
            recent = longs(o.optJSONArray("recent")),
            yearPlays = yp,
            yearMs = ym,
            hidden = longs(o.optJSONArray("hidden")),
            excludedFolders = strings(o.optJSONArray("excludedFolders")),
            theme = o.optInt("theme", 0),
            accent = o.optInt("accent", 0),
            minSeconds = o.optInt("minSeconds", 10),
            shortAsked = o.optBoolean("shortAsked", false),
            sort = o.optInt("sort", 0),
            speed = o.optDouble("speed", 1.0).toFloat(),
            fadeSec = o.optInt("fadeSec", 0),
            homeHidden = o.optInt("homeHidden", 0),
            minimalPlayer = o.optBoolean("minimalPlayer", false),
            lastQueue = longs(o.optJSONArray("lastQueue")),
            lastIndex = o.optInt("lastIndex", 0),
            lastPos = o.optLong("lastPos", 0L),
        )
    }

    private fun counts(m: Map<Long, Int>) = JSONObject().also { j -> m.forEach { (k, v) -> j.put(k.toString(), v) } }

    private fun toJson(s: AppState): JSONObject = JSONObject().apply {
        put("favorites", arr(s.favorites))
        put("playlists", JSONArray().also { a ->
            s.playlists.forEach { p ->
                a.put(JSONObject().put("id", p.id).put("name", p.name).put("songs", arr(p.songIds)))
            }
        })
        put("plays", counts(s.plays))
        put("recent", arr(s.recent))
        put("yearPlays", JSONObject().also { j -> s.yearPlays.forEach { (y, m) -> j.put(y.toString(), counts(m)) } })
        put("yearMs", JSONObject().also { j -> s.yearMs.forEach { (y, v) -> j.put(y.toString(), v) } })
        put("hidden", arr(s.hidden))
        put("excludedFolders", JSONArray().also { a -> s.excludedFolders.forEach { a.put(it) } })
        put("theme", s.theme)
        put("accent", s.accent)
        put("minSeconds", s.minSeconds)
        put("shortAsked", s.shortAsked)
        put("sort", s.sort)
        put("speed", s.speed.toDouble())
        put("fadeSec", s.fadeSec)
        put("homeHidden", s.homeHidden)
        put("minimalPlayer", s.minimalPlayer)
        put("lastQueue", arr(s.lastQueue))
        put("lastIndex", s.lastIndex)
        put("lastPos", s.lastPos)
    }
}
