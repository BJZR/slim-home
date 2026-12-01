package com.slimhome.launcher

object Fuzzy {
    /** Mayor puntuación = mejor coincidencia. -1 = no coincide. */
    fun score(query: String, label: String): Int {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return 1
        val l = label.lowercase()
        if (l.startsWith(q)) return 100 - (l.length - q.length).coerceAtMost(50)
        val direct = l.indexOf(q)
        if (direct >= 0) return 70 - direct.coerceAtMost(40)

        var qi = 0
        var streak = 0
        var best = 0
        for (ch in l) {
            if (qi < q.length && ch == q[qi]) {
                qi++
                streak++
                if (streak > best) best = streak
            } else {
                streak = 0
            }
        }
        return if (qi == q.length) 30 + best.coerceAtMost(20) else -1
    }

    fun filter(
        apps: List<AppInfo>,
        query: String,
        aliases: Map<String, String> = emptyMap()
    ): List<AppInfo> {
        if (query.isBlank()) return apps
        return apps.mapNotNull { app ->
            val effectiveLabel = aliases[app.packageName] ?: app.label
            val s = maxOf(score(query, effectiveLabel), score(query, app.packageName.substringAfterLast('.')))
            if (s >= 0) s to app else null
        }.sortedWith(compareByDescending<Pair<Int, AppInfo>> { it.first }.thenBy { it.second.label })
            .map { it.second }
    }
}
