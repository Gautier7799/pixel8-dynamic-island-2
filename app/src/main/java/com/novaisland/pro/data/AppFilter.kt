package com.novaisland.pro.data

import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Which apps are allowed to surface in the capsule. Everything is allowed until the user
 * narrows the list in Réglages → Applications.
 */
object AppFilter {
    private const val KEY_ALLOW_ALL = "filter_allow_all"
    private const val KEY_ALLOWED = "filter_allowed_packages"

    fun allowsAll(prefs: SharedPreferences): Boolean = prefs.getBoolean(KEY_ALLOW_ALL, true)

    fun allowed(prefs: SharedPreferences): Set<String> =
        prefs.getStringSet(KEY_ALLOWED, emptySet())?.toSet() ?: emptySet()

    fun allows(prefs: SharedPreferences, packageName: String): Boolean =
        allowsAll(prefs) || allowed(prefs).contains(packageName)

    fun setAllowsAll(prefs: SharedPreferences, allowAll: Boolean) = prefs.edit {
        putBoolean(KEY_ALLOW_ALL, allowAll)
    }

    fun setAllowed(prefs: SharedPreferences, packageName: String, allowed: Boolean) {
        val updated = allowed(prefs).toMutableSet().apply {
            if (allowed) add(packageName) else remove(packageName)
        }
        prefs.edit { putStringSet(KEY_ALLOWED, updated) }
    }
}
