package com.example.mycloner

import android.content.Context
import java.util.UUID

data class CloneRecord(val packageName: String, val alias: String, val cloneId: String)

/** Orbit-only metadata; cloneId is not an Android or hardware identifier. */
class CloneStore(context: Context) {
    private val prefs = context.getSharedPreferences("orbit_clone_registry", Context.MODE_PRIVATE)

    fun get(packageName: String): CloneRecord? {
        val alias = prefs.getString("$packageName.alias", null) ?: return null
        val id = prefs.getString("$packageName.id", null) ?: return null
        return CloneRecord(packageName, alias, id)
    }

    fun save(packageName: String, alias: String): CloneRecord {
        val record = CloneRecord(packageName, alias, get(packageName)?.cloneId ?: UUID.randomUUID().toString())
        prefs.edit().putString("$packageName.alias", record.alias)
            .putString("$packageName.id", record.cloneId).apply()
        return record
    }

    fun remove(packageName: String) {
        prefs.edit().remove("$packageName.alias").remove("$packageName.id").apply()
    }
}
