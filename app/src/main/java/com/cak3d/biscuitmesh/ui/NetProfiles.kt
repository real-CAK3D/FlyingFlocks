package com.cak3d.biscuitmesh.ui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Network Profiles — named buckets of saved recon. When the user runs something in the terminal
 * (an nmap sweep in Kali, say) they can `save <name>` the output under a profile, so each network's
 * findings stay grouped and separate from everything else. Stored as JSON in the app's own files dir
 * so a future Profiles screen can read the same data.
 */
object NetProfiles {
    data class Entry(val cmd: String, val out: String, val ts: Long)
    data class Profile(val name: String, val created: Long, val entries: List<Entry>)

    private fun file(ctx: Context) = File(ctx.filesDir, "netprofiles.json")

    fun loadAll(ctx: Context): MutableList<Profile> {
        val f = file(ctx)
        if (!f.exists()) return mutableListOf()
        return try {
            val arr = JSONArray(f.readText())
            MutableList(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val es = o.optJSONArray("entries") ?: JSONArray()
                Profile(
                    name = o.getString("name"),
                    created = o.optLong("created"),
                    entries = List(es.length()) { j ->
                        val e = es.getJSONObject(j)
                        Entry(e.optString("cmd"), e.optString("out"), e.optLong("ts"))
                    },
                )
            }
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    private fun saveAll(ctx: Context, list: List<Profile>) {
        val arr = JSONArray()
        for (p in list) {
            val o = JSONObject()
            o.put("name", p.name)
            o.put("created", p.created)
            val es = JSONArray()
            for (e in p.entries) {
                es.put(JSONObject().put("cmd", e.cmd).put("out", e.out).put("ts", e.ts))
            }
            o.put("entries", es)
            arr.put(o)
        }
        file(ctx).writeText(arr.toString())
    }

    /** Appends an entry to profile [name], creating it if new. Returns the number of entries it now holds. */
    fun add(ctx: Context, name: String, cmd: String, out: String): Int {
        val list = loadAll(ctx)
        val now = System.currentTimeMillis()
        val entry = Entry(cmd, out, now)
        val idx = list.indexOfFirst { it.name.equals(name, ignoreCase = true) }
        val count: Int
        if (idx >= 0) {
            val p = list[idx]
            val merged = p.entries + entry
            list[idx] = p.copy(entries = merged)
            count = merged.size
        } else {
            list.add(Profile(name, now, listOf(entry)))
            count = 1
        }
        saveAll(ctx, list)
        return count
    }

    fun get(ctx: Context, name: String): Profile? =
        loadAll(ctx).firstOrNull { it.name.equals(name, ignoreCase = true) }

    fun remove(ctx: Context, name: String): Boolean {
        val list = loadAll(ctx)
        val removed = list.removeAll { it.name.equals(name, ignoreCase = true) }
        if (removed) saveAll(ctx, list)
        return removed
    }
}
