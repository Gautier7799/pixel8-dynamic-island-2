package com.novaisland.pro

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Thin wrapper over Shizuku. Everything is optional: without the Shizuku app, or without the
 * permission, each call reports failure and the caller falls back to doing nothing.
 */
object ShizukuBridge {
    fun isInstalled(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun hasPermission(): Boolean = runCatching {
        isInstalled() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun requestPermission(requestCode: Int) {
        runCatching { Shizuku.requestPermission(requestCode) }
    }

    /** Runs a command with the shell's rights and returns its output, or null on any failure. */
    fun run(command: String): String? = runCatching {
        if (!hasPermission()) return null
        val process = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
        val output = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor()
        output
    }.getOrNull()
}
