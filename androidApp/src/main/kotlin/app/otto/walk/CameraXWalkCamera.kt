package app.otto.walk

import android.content.Context
import android.graphics.BitmapFactory
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.camera2.interop.applyCamera2InteropAsync
import androidx.camera.camera2.interop.cameraCharacteristics
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.garage.walk.WalkFrame
import java.io.File
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

private val wantedPhoto = Size(2048, 1536)
private const val JPEG_QUALITY = 90

private fun fourByThree() = ResolutionSelector.Builder().setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)

class CameraXWalkCamera(private val context: Context) : WalkCamera {
    private enum class Colors { Changing, Settled, Kept }

    private class Open(val camera: Camera, val capture: ImageCapture, val lens: Lens?, var colors: Colors = Colors.Changing)

    private val surfaces = MutableStateFlow<SurfaceRequest?>(null)
    private val mainThread: Executor = ContextCompat.getMainExecutor(context)
    private var open: Open? = null

    override suspend fun runUntilItFails(owner: LifecycleOwner): WalkCameraFailure = try {
        run(ProcessCameraProvider.awaitInstance(context), owner)
    } catch (e: InitializationException) {
        WalkCameraFailure("the camera did not start", e)
    } catch (e: IllegalArgumentException) {
        WalkCameraFailure("no back camera takes these photos", e)
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private suspend fun run(cameras: ProcessCameraProvider, owner: LifecycleOwner): WalkCameraFailure {
        val preview = Preview.Builder().setResolutionSelector(fourByThree().build()).build().apply { setSurfaceProvider(mainThread) { surfaces.value = it } }
        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setJpegQuality(JPEG_QUALITY)
            .setFlashMode(ImageCapture.FLASH_MODE_OFF)
            .setResolutionSelector(fourByThree().setResolutionStrategy(ResolutionStrategy(wantedPhoto, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)).build())
            .build()
        try {
            val camera = cameras.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
            open = Open(camera, capture, Lens.of(camera.cameraInfo.cameraCharacteristics)).apply { watchColors() }
            return camera.failure(owner)
        } finally {
            open = null
            surfaces.value = null
            cameras.unbind(preview, capture)
        }
    }

    override suspend fun take(into: File): WalkFrame {
        val using = open ?: throw WalkCameraFailure("the camera is closed")
        using.keepSettledColors()
        suspendCancellableCoroutine { saved ->
            using.capture.takePicture(
                ImageCapture.OutputFileOptions.Builder(into).build(),
                mainThread,
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(results: ImageCapture.OutputFileResults) = saved.resume(Unit)

                    override fun onError(e: ImageCaptureException) = saved.resumeWithException(WalkCameraFailure("the photo was not taken", e))
                },
            )
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        withContext(Dispatchers.IO) { BitmapFactory.decodeFile(into.path, bounds) }
        if (bounds.outWidth <= 0) throw WalkCameraFailure("the camera saved no image")
        return using.lens.frame(bounds.outWidth, bounds.outHeight)
    }

    @Composable
    override fun Picture(modifier: Modifier) {
        val surface by surfaces.collectAsStateWithLifecycle()
        surface?.let { CameraXViewfinder(it, modifier, contentScale = ContentScale.Fit) }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun Open.watchColors() {
        val watch = object : CameraCaptureSession.CaptureCallback() {
            override fun onCaptureCompleted(session: CameraCaptureSession, request: CaptureRequest, result: TotalCaptureResult) {
                val settled = result[CaptureResult.CONTROL_AWB_STATE] == CaptureResult.CONTROL_AWB_STATE_CONVERGED
                if (settled && colors == Colors.Changing) colors = Colors.Settled
            }
        }
        camera.cameraControl.applyCamera2InteropAsync { setRepeatingCaptureCallback(mainThread, watch) }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun Open.keepSettledColors() {
        if (colors != Colors.Settled) return
        camera.cameraControl.applyCamera2InteropAsync { setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, true) }
        colors = Colors.Kept
    }

    private suspend fun Camera.failure(owner: LifecycleOwner): WalkCameraFailure = suspendCancellableCoroutine { failed ->
        val states = cameraInfo.cameraState
        val leftByTheLastWalk = states.value
        val watch = object : Observer<CameraState> {
            override fun onChanged(value: CameraState) {
                if (value === leftByTheLastWalk) return
                val error = value.error?.takeIf { it.type == CameraState.ErrorType.CRITICAL } ?: return
                states.removeObserver(this)
                failed.resume(WalkCameraFailure("the camera stopped with error ${error.code}", error.cause))
            }
        }
        states.observe(owner, watch)
        failed.invokeOnCancellation { mainThread.execute { states.removeObserver(watch) } }
    }
}
