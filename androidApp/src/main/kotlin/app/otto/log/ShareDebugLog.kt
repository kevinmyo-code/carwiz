package app.otto.log

import android.content.Context
import android.content.Intent
import app.otto.R
import app.otto.storage.sharedFileUri
import java.io.File

fun sharedDebugLog(context: Context) = File(context.cacheDir, "logs/otto-debug.log")

fun shareDebugLog(context: Context, log: AndroidDebugLog) {
    val export = log.file.exportTo(sharedDebugLog(context))
    val uri = sharedFileUri(context, export)
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.debug_log_subject))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_debug_log)))
}
