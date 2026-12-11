package app.otto.storage

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

fun sharedFileUri(context: Context, file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
