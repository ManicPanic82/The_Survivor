package com.manicpanic82.survivor.ui

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.manicpanic82.survivor.domain.camera.PhotoStore
import java.io.File
import java.util.concurrent.Executors

/**
 * CameraX capture panel (ROADMAP Phase 10). Shown only after the user grants the
 * CAMERA permission just-in-time. Capture writes a JPEG into [PhotoStore] under
 * app-private filesDir/photos — there is no upload code anywhere in this flow.
 * The capture indicator text is always visible while the preview is bound.
 */
@Composable
fun CameraCapturePanel(
    photoStore: PhotoStore,
    onPhotoCaptured: (File) -> Unit,
    onError: (String) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val imageCapture = remember { ImageCapture.Builder().build() }
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture,
                )
            } catch (e: Exception) {
                onError("Camera is unavailable on this device. You can still type your message.")
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            captureExecutor.shutdown()
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Camera active — preview below. Photo stays on this phone.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                "Survivor cannot identify plants/medical conditions from photos. Photos are stored locally only and never uploaded.",
                style = MaterialTheme.typography.bodySmall,
            )
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxWidth().height(240.dp),
            )
            Button(
                onClick = {
                    val file = photoStore.newPhotoFile()
                    val options = ImageCapture.OutputFileOptions.Builder(file).build()
                    imageCapture.takePicture(options, captureExecutor, object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            // Report on the main thread via the view's executor.
                            previewView.post { onPhotoCaptured(file) }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            previewView.post {
                                onError("Photo capture failed: ${exception.message ?: "unknown error"}. No photo was saved.")
                            }
                        }
                    })
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text("Take photo") }
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text("Cancel — no photo") }
        }
    }
}

/** Sampled thumbnail decode for the attachment chip (never loads the full-size image). */
fun decodeThumbnail(file: File, maxSizePx: Int = 512): android.graphics.Bitmap? {
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxSizePx || bounds.outHeight / sample > maxSizePx) sample *= 2
    val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
    return runCatching { android.graphics.BitmapFactory.decodeFile(file.absolutePath, options) }.getOrNull()
}
