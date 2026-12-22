package app.otto.ui

import android.content.Context
import android.content.Intent
import app.otto.R
import app.otto.storage.sharedFileUri
import java.io.File

fun shareWalk(context: Context, zip: File, carName: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/zip")
        .putExtra(Intent.EXTRA_STREAM, sharedFileUri(context, zip))
        .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.walk_send_subject, carName))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, context.getString(R.string.walk_send)))
}
