package com.monixa.app.knowledge

import android.content.Context
import java.io.File

/**
 * Finds teaching packs. Two places:
 *  1. assets, .json files (built from /packs in the repo) — shipped inside the APK (works offline from day 1)
 *  2. filesDir/packs, .json files — downloaded updates (override the APK copy if version is higher)
 * Everything is read from the phone. No server is needed to teach.
 */
class PackStore(private val context: Context) {

    private fun readAssets(): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        try {
            val names = context.assets.list("") ?: emptyArray()
            for (n in names) {
                if (!n.endsWith(".json") || n == "index.json") continue
                try {
                    out.add(n to context.assets.open(n).bufferedReader().use { it.readText() })
                } catch (e: Exception) {
                }
            }
        } catch (e: Exception) {
        }
        return out
    }

    private fun readDownloaded(): List<Pair<String, String>> {
        val dir = File(context.filesDir, "packs")
        val files = dir.listFiles { f -> f.name.endsWith(".json") } ?: return emptyList()
        return files.mapNotNull { f -> try { f.name to f.readText() } catch (e: Exception) { null } }
    }

    @Synchronized
    fun teachPacks(): List<Pack> {
        val best = HashMap<String, Pack>()
        for ((_, json) in readAssets() + readDownloaded()) {
            val p = PackParser.parsePack(json) ?: continue
            val old = best[p.id]
            if (old == null || p.version >= old.version) best[p.id] = p
        }
        return best.values.sortedBy { it.title }
    }

    @Synchronized
    fun coachPack(): CoachPack? {
        var best: CoachPack? = null
        for ((_, json) in readAssets() + readDownloaded()) {
            val c = PackParser.parseCoach(json) ?: continue
            if (best == null || c.version >= best.version) best = c
        }
        return best
    }

    /** id -> version of what is installed right now (for the updater and the settings screen). */
    fun installedVersions(): Map<String, Int> {
        val m = HashMap<String, Int>()
        for (p in teachPacks()) m[p.id] = p.version
        coachPack()?.let { m[it.id] = it.version }
        return m
    }
}
