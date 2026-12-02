package com.novaisland.pro

import android.content.pm.PackageManager
import java.lang.reflect.Method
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

    /**
     * Runs a command with the shell's rights and returns its output, or null on any failure.
     * `Shizuku.newProcess` is not part of the public API surface, so it is reached reflectively;
     * if the field is renamed in a future release the feature simply turns itself off.
     */
    fun run(command: String): String? = runCatching {
        if (!hasPermission()) return null
        val method = newProcess ?: return null
        val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as? Process
            ?: return null
        val output = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor()
        output
    }.getOrNull()

    private val newProcess: Method? by lazy {
        runCatching {
            Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
        }.getOrNull()
    }
}
