package com.metrolist.android.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import java.io.File

open class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                val started =
                    confirm != null &&
                        runCatching { context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
                // The installer's own confirmation screen is the normal path. When it cannot be
                // shown the downloaded package is still opened through the package-archive viewer,
                // so an update is never left sitting in the cache without a way to install it.
                if (!started && !openPackageArchive(context, intent.getStringExtra(EXTRA_APK_PATH))) {
                    AppUpdateManager.onInstallFinished(success = false)
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                AppUpdateManager.onInstallFinished(success = true)
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                AppUpdateManager.onInstallAborted()
            }

            else -> {
                if (!openPackageArchive(context, intent.getStringExtra(EXTRA_APK_PATH))) {
                    AppUpdateManager.onInstallFinished(success = false)
                }
            }
        }
    }

    /** Hands the APK to the system installer through the app's FileProvider. */
    private fun openPackageArchive(
        context: Context,
        path: String?,
    ): Boolean {
        val file = path?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.isFile } ?: return false
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent =
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.isSuccess
    }

    companion object {
        const val EXTRA_APK_PATH = "com.metrolist.android.update.extra.APK_PATH"
    }
}

class CrashUpdateInstallReceiver : UpdateInstallReceiver()
