package com.slimhome.launcher

import android.content.Context
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import org.json.JSONArray
import org.json.JSONObject

/** Entrada de la pantalla de inicio. Un "folder:" ID representa una carpeta. */
data class Fav(
    val pkg: String,
    val label: String? = null,
    val color: Int? = null,
    val apps: List<String> = emptyList()
) {
    val isFolder: Boolean get() = pkg.startsWith("folder:")

    fun toJson(): JSONObject = JSONObject().apply {
        put("pkg", pkg)
        label?.let { put("label", it) }
        color?.let { put("color", it) }
        if (apps.isNotEmpty()) put("apps", JSONArray(apps))
    }

    companion object {
        fun fromJson(o: JSONObject): Fav {
            val arr = o.optJSONArray("apps")
            val apps = if (arr != null) (0 until arr.length()).map { arr.optString(it) } else emptyList()
            return Fav(
                pkg = o.optString("pkg"),
                label = o.optString("label").ifEmpty { null },
                color = if (o.has("color")) o.optInt("color") else null,
                apps = apps
            )
        }
    }
}

/**
 * Preferencias guardadas como String para que el backup/restore sea un JSON plano.
 * Sin Base de datos, sin dependencias extra.
 */
class Prefs(context: Context) {
    private val appContext = context.applicationContext
    private val sp = appContext.getSharedPreferences("slim_home_prefs", Context.MODE_PRIVATE)

    fun text(key: String, default: String = ""): String = sp.getString(key, default) ?: default
    fun save(key: String, value: String) = sp.edit().putString(key, value).apply()

    var favorites: List<Fav>
        get() = try {
            val arr = JSONArray(text("favorites", "[]"))
            (0 until arr.length()).map { Fav.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            Log.w("SlimHome", "No se pudieron leer los favoritos", e)
            emptyList()
        }
        set(value) = save("favorites", JSONArray(value.map { it.toJson() }).toString())

    var hidden: Set<String>
        get() = try {
            val arr = JSONArray(text("hidden", "[]"))
            (0 until arr.length()).map { arr.optString(it) }.toSet()
        } catch (e: Exception) {
            emptySet()
        }
        set(value) = save("hidden", JSONArray(value).toString())

    var aliases: Map<String, String>
        get() = try {
            val o = JSONObject(text("aliases", "{}"))
            o.keys().asSequence().associateWith { o.optString(it) }
        } catch (e: Exception) {
            emptyMap()
        }
        set(value) {
            val o = JSONObject()
            value.forEach { (k, v) -> o.put(k, v) }
            save("aliases", o.toString())
        }

    var columns: Int
        get() = text("columns", "4").toIntOrNull()?.coerceIn(3, 6) ?: 4
        set(value) = save("columns", value.coerceIn(3, 6).toString())

    var dockSize: Int
        get() = text("dock", "4").toIntOrNull()?.coerceIn(3, 5) ?: 4
        set(value) = save("dock", value.coerceIn(3, 5).toString())

    var showLabels: Boolean
        get() = text("labels", "true") == "true"
        set(value) = save("labels", value.toString())

    /** 0 = sistema, 1 = claro, 2 = oscuro, 3 = AMOLED (negro puro). */
    var themeMode: Int
        get() = text("theme", "0").toIntOrNull()?.coerceIn(0, 3) ?: 0
        set(value) {
            save("theme", value.coerceIn(0, 3).toString())
            applyNightMode()
        }

    var accentHex: String
        get() {
            val v = text("accent", "#7AA2F7")
            return if (v.matches(Regex("#[0-9A-Fa-f]{6}"))) v else "#7AA2F7"
        }
        set(value) = save("accent", value)

    var animationMs: Long
        get() = text("anim", "140").toLongOrNull()?.coerceIn(0, 400) ?: 140
        set(value) = save("anim", value.coerceIn(0, 400).toString())

    var gesturesEnabled: Boolean
        get() = text("gestures", "true") == "true"
        set(value) = save("gestures", value.toString())

    var lockOnDoubleTap: Boolean
        get() = text("doubletap", "false") == "true"
        set(value) = save("doubletap", value.toString())

    var lastApp: String
        get() = text("last_app", "")
        set(value) = save("last_app", value)

    var seeded: Boolean
        get() = text("seeded", "false") == "true"
        set(value) = save("seeded", value.toString())

    fun applyNightMode() {
        val mode = when (themeMode) {
            1 -> AppCompatDelegate.MODE_NIGHT_NO
            2, 3 -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun useAmoledTheme(): Boolean = themeMode == 3

    fun exportJson(): String {
        val o = JSONObject()
        sp.all.forEach { (k, v) -> o.put(k, v.toString()) }
        return o.toString(2)
    }

    fun importJson(json: String): Boolean = try {
        val o = JSONObject(json)
        val editor = sp.edit().clear()
        o.keys().forEach { key -> editor.putString(key, o.optString(key)) }
        editor.apply()
        applyNightMode()
        true
    } catch (e: Exception) {
        Log.w("SlimHome", "Backup no válido", e)
        false
    }

    fun reset() = sp.edit().clear().apply()
}

class SlimHomeApp : android.app.Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs(this).applyNightMode()
    }
}
