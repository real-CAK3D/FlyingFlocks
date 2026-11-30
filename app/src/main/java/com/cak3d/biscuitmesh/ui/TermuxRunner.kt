package com.cak3d.biscuitmesh.ui

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.core.content.ContextCompat
import java.util.concurrent.atomic.AtomicInteger

/**
 * Bridges the app's Terminal to Termux via its public RUN_COMMAND service, so SHELL mode can run a
 * command in Termux's Linux environment (and, wrapped in `proot-distro login kali`, in Kali) and get
 * stdout/stderr/exit back — no root, no SSH.
 *
 * Requires, on the user's side: Termux installed, `allow-external-apps=true` in
 * ~/.termux/termux.properties, and the app granted `com.termux.permission.RUN_COMMAND`.
 */
object TermuxRunner {
    const val PERMISSION = "com.termux.permission.RUN_COMMAND"
    private const val TERMUX_PKG = "com.termux"
    private const val RUN_SERVICE = "com.termux.app.RunCommandService"
    private const val ACTION_RUN = "com.termux.RUN_COMMAND"
    private const val BASH = "/data/data/com.termux/files/usr/bin/bash"
    private const val HOME = "/data/data/com.termux/files/home"

    private const val EXTRA_PATH = "com.termux.RUN_COMMAND_PATH"
    private const val EXTRA_ARGS = "com.termux.RUN_COMMAND_ARGUMENTS"
    private const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    private const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    private const val EXTRA_PENDING = "com.termux.RUN_COMMAND_PENDING_INTENT"

    private const val RESULT_BUNDLE = "result"
    private const val RESULT_STDOUT = "stdout"
    private const val RESULT_STDERR = "stderr"
    private const val RESULT_EXIT = "exitCode"
    private const val RESULT_ERR = "err"
    private const val RESULT_ERRMSG = "errmsg"

    private val seq = AtomicInteger(1000)

    data class Result(val stdout: String, val stderr: String, val exit: Int?, val err: Int, val errmsg: String?)

    fun isInstalled(ctx: Context): Boolean = try {
        ctx.packageManager.getPackageInfo(TERMUX_PKG, 0); true
    } catch (e: Exception) {
        false
    }

    /** Shell-quotes [s] so it can be embedded inside another `bash -lc '…'`. */
    fun shq(s: String): String = "'" + s.replace("'", "'\\''") + "'"

    /** Runs [command] via `bash -lc` in Termux; [onResult] is called on the main thread. */
    fun run(ctx: Context, command: String, onResult: (Result) -> Unit) {
        val app = ctx.applicationContext
        val id = seq.incrementAndGet()
        val resultAction = "com.cak3d.biscuitmesh.TERMUX_RESULT.$id"

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                try {
                    app.unregisterReceiver(this)
                } catch (_: Exception) {
                }
                val b = i.getBundleExtra(RESULT_BUNDLE)
                onResult(
                    Result(
                        stdout = b?.getString(RESULT_STDOUT).orEmpty(),
                        stderr = b?.getString(RESULT_STDERR).orEmpty(),
                        exit = b?.let { if (it.containsKey(RESULT_EXIT)) it.getInt(RESULT_EXIT) else null },
                        err = b?.getInt(RESULT_ERR, 0) ?: 0,
                        errmsg = b?.getString(RESULT_ERRMSG),
                    ),
                )
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            app.registerReceiver(receiver, IntentFilter(resultAction), Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            app.registerReceiver(receiver, IntentFilter(resultAction))
        }

        val resultIntent = Intent(resultAction).setPackage(app.packageName)
        var piFlags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= 31) piFlags = piFlags or PendingIntent.FLAG_MUTABLE
        val pending = PendingIntent.getBroadcast(app, id, resultIntent, piFlags)

        val intent = Intent().apply {
            setClassName(TERMUX_PKG, RUN_SERVICE)
            action = ACTION_RUN
            putExtra(EXTRA_PATH, BASH)
            putExtra(EXTRA_ARGS, arrayOf("-lc", command))
            putExtra(EXTRA_WORKDIR, HOME)
            putExtra(EXTRA_BACKGROUND, true)
            putExtra(EXTRA_PENDING, pending)
        }
        try {
            ContextCompat.startForegroundService(app, intent)
        } catch (e: Exception) {
            try {
                app.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            onResult(
                Result(
                    "", "", null, 1,
                    (e.message ?: "couldn't reach Termux") +
                        " — is Termux installed with allow-external-apps=true and RUN_COMMAND granted?",
                ),
            )
        }
    }
}
