package app.otto.photo

import android.content.Context
import android.net.Uri
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.OptionalModuleApi
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.Closeable
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val SMALL_PRINT_EDGE_PX = 3072

class MlKitPhotoText(private val context: Context, private val work: CoroutineContext = Dispatchers.IO) : PhotoTextReader {
    override suspend fun read(source: Uri): PhotoText = withContext(work) {
        readable {
            val image = InputImage.fromBitmap(uprightPhoto(SMALL_PRINT_EDGE_PX) { context.contentResolver.openInputStream(source) }, 0)
            val barcodes = readWith(BarcodeScanning.getClient()) { scanner -> scanner.process(image).await().mapNotNull { it.rawValue } }
            val print = readWith(TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)) { printedLines(it.process(image).await().pieces()) }
            PhotoText(barcodes.lines + print.lines, print.problem ?: barcodes.problem)
        }
    }

    private suspend fun <R> readWith(reader: R, lines: suspend (R) -> List<String>): PhotoText where R : OptionalModuleApi, R : Closeable = reader.use {
        readable {
            val modules = ModuleInstall.getClient(context)
            if (modules.areModulesAvailable(reader).await().areModulesAvailable()) {
                PhotoText(lines(reader))
            } else {
                modules.installModules(ModuleInstallRequest.newBuilder().addApi(reader).build())
                PhotoText(emptyList(), PhotoTextProblem.NotReady)
            }
        }
    }

    private inline fun readable(read: () -> PhotoText): PhotoText = try {
        read()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val notReady = e is ApiException || e is MlKitException && e.errorCode == MlKitException.UNAVAILABLE
        PhotoText(emptyList(), if (notReady) PhotoTextProblem.NotReady else PhotoTextProblem.Unreadable)
    }
}

private fun Text.pieces(): List<PrintedPiece> = textBlocks.flatMap { it.lines }.mapNotNull { line -> line.boundingBox?.let { PrintedPiece(line.text, it) } }
