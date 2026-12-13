package com.pamn.foco.focus

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Lo que el modo foco guarda en el móvil (SharedPreferences, como el tema):
 *  - la sesión en curso, para recuperarla si Android cierra la app
 *  - la última configuración usada, para no tener que elegirla cada vez
 *  - los minutos acumulados por tarea
 *
 * No va a Firestore a propósito: así no cambia el modelo de datos de las tareas.
 * La nota de "dónde lo dejé" sí se sincroniza, porque se añade a la descripción.
 */
class FocusStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("foco_focus", Context.MODE_PRIVATE)

    private val _active = MutableStateFlow(readSession())
    val active: StateFlow<FocusSession?> = _active.asStateFlow()

    private val _stats = MutableStateFlow(readAllStats())
    val stats: StateFlow<Map<String, FocusStats>> = _stats.asStateFlow()

    /** La pantalla de foco está a la vista: así el aviso de fin de bloque no se duplica. */
    @Volatile var screenVisible: Boolean = false

    var lastConfig: FocusConfig
        get() = prefs.getString(KEY_CONFIG, null)?.let { runCatching { configFromJson(JSONObject(it)) }.getOrNull() }
            ?: FocusConfig()
        set(value) = prefs.edit().putString(KEY_CONFIG, configToJson(value).toString()).apply()

    fun save(session: FocusSession) {
        prefs.edit().putString(KEY_SESSION, sessionToJson(session).toString()).apply()
        _active.value = session
    }

    fun clear() {
        prefs.edit().remove(KEY_SESSION).apply()
        _active.value = null
    }

    fun statsFor(taskId: String): FocusStats = _stats.value[taskId] ?: FocusStats()

    /** Suma lo hecho en una sesión al total de la tarea. */
    fun addToStats(taskId: String, focusMs: Long, blocks: Int) {
        val old = statsFor(taskId)
        val new = FocusStats(old.totalMs + focusMs, old.blocks + blocks)
        prefs.edit().putString(STATS_PREFIX + taskId, "${new.totalMs},${new.blocks}").apply()
        _stats.value = _stats.value + (taskId to new)
    }

    // ---------- JSON ----------

    private fun readSession(): FocusSession? =
        prefs.getString(KEY_SESSION, null)?.let { runCatching { sessionFromJson(JSONObject(it)) }.getOrNull() }

    private fun readAllStats(): Map<String, FocusStats> =
        prefs.all.mapNotNull { (key, value) ->
            if (!key.startsWith(STATS_PREFIX) || value !is String) return@mapNotNull null
            val parts = value.split(",")
            val stats = FocusStats(parts.getOrNull(0)?.toLongOrNull() ?: 0, parts.getOrNull(1)?.toIntOrNull() ?: 0)
            key.removePrefix(STATS_PREFIX) to stats
        }.toMap()

    private fun configToJson(c: FocusConfig) = JSONObject()
        .put("work", c.workMinutes ?: -1)
        .put("breaks", c.breaksEnabled)
        .put("short", c.shortBreakMinutes)
        .put("long", c.longBreakMinutes)
        .put("every", c.blocksBeforeLongBreak)

    private fun configFromJson(j: JSONObject) = FocusConfig(
        workMinutes = j.optInt("work", 25).takeIf { it > 0 },
        breaksEnabled = j.optBoolean("breaks", true),
        shortBreakMinutes = j.optInt("short", 5),
        longBreakMinutes = j.optInt("long", 15),
        blocksBeforeLongBreak = j.optInt("every", 4),
    )

    private fun sessionToJson(s: FocusSession) = JSONObject()
        .put("taskId", s.taskId)
        .put("config", configToJson(s.config))
        .put("phase", s.phase.name)
        .put("runningSince", s.runningSince ?: -1L)
        .put("elapsedBefore", s.elapsedBeforeMs)
        .put("blocks", s.completedBlocks)
        .put("focused", s.focusedMs)
        .put("startedAt", s.startedAt)

    private fun sessionFromJson(j: JSONObject) = FocusSession(
        taskId = j.getString("taskId"),
        config = configFromJson(j.getJSONObject("config")),
        phase = FocusPhase.valueOf(j.getString("phase")),
        runningSince = j.optLong("runningSince", -1L).takeIf { it > 0 },
        elapsedBeforeMs = j.optLong("elapsedBefore"),
        completedBlocks = j.optInt("blocks"),
        focusedMs = j.optLong("focused"),
        startedAt = j.optLong("startedAt"),
    )

    private companion object {
        const val KEY_SESSION = "active_session"
        const val KEY_CONFIG = "last_config"
        const val STATS_PREFIX = "stats_"
    }
}
