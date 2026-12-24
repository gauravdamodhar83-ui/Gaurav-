package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.DateUtils
import com.example.ui.QrScanResult
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ForestTealDeep
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.SunlitAmber
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalGetImage::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrScannerScreen(
  targetClassName: String?,
  dateEpochDay: Long,
  onBack: () -> Unit,
  onQrDetected: (rawQr: String, onResult: (QrScanResult) -> Unit) -> Unit,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptics = LocalHapticFeedback.current

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    hasCameraPermission = granted
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
  val barcodeScanner = remember { BarcodeScanning.getClient() }
  val alreadyScanned = remember { AtomicBoolean(false) }

  var statusText by remember { mutableStateOf("Scanner starting…") }
  var scanResult by remember { mutableStateOf<QrScanResult?>(null) }
  var scannedCount by remember { mutableIntStateOf(0) }
  var torchEnabled by remember { mutableStateOf(false) }
  var activeCamera by remember { mutableStateOf<Camera?>(null) }
  val previewView = remember {
    PreviewView(context).apply {
      scaleType = PreviewView.ScaleType.FILL_CENTER
    }
  }

  DisposableEffect(hasCameraPermission, lifecycleOwner) {
    var provider: ProcessCameraProvider? = null
    if (hasCameraPermission) {
      val future = ProcessCameraProvider.getInstance(context)
      future.addListener({
        try {
          val camProvider = future.get()
          provider = camProvider

          val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
          }

          val imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

          imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
            val mediaImage = imageProxy.image
            if (mediaImage == null || alreadyScanned.get()) {
              imageProxy.close()
              return@setAnalyzer
            }
            val inputImage = InputImage.fromMediaImage(
              mediaImage,
              imageProxy.imageInfo.rotationDegrees,
            )
            barcodeScanner.process(inputImage)
              .addOnSuccessListener { barcodes ->
                for (barcode in barcodes) {
                  if (barcode.format == Barcode.FORMAT_QR_CODE) {
                    val raw = barcode.rawValue
                    if (!raw.isNullOrBlank() && alreadyScanned.compareAndSet(false, true)) {
                      ContextCompat.getMainExecutor(context).execute {
                        onQrDetected(raw) { result ->
                          scanResult = result
                          when (result) {
                            is QrScanResult.MarkedPresent -> {
                              scannedCount += 1
                              statusText = "Attendance marked: PRESENT"
                              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            is QrScanResult.Invalid -> {
                              statusText = "Invalid QR or wrong class"
                              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                          }
                        }
                      }
                      break
                    }
                  }
                }
              }
              .addOnFailureListener {
                ContextCompat.getMainExecutor(context).execute {
                  statusText = "QR reading failed"
                }
              }
              .addOnCompleteListener {
                imageProxy.close()
              }
          }

          camProvider.unbindAll()
          val camera = camProvider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            preview,
            imageAnalysis,
          )
          activeCamera = camera
          statusText = "Camera ready — align student QR code"
        } catch (e: Exception) {
          statusText = "Camera error: ${e.localizedMessage ?: "unavailable"}"
        }
      }, ContextCompat.getMainExecutor(context))
    }

    onDispose {
      try {
        provider?.unbindAll()
      } catch (_: Exception) {
      }
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      barcodeScanner.close()
      cameraExecutor.shutdown()
    }
  }

  Scaffold(
    containerColor = ForestTealDeep,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = ForestTealDeep.copy(alpha = 0.92f),
          titleContentColor = Color.White,
          navigationIconContentColor = Color.White,
          actionIconContentColor = Color.White,
        ),
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("qr_scanner_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.action_back),
            )
          }
        },
        title = {
          Column {
            Text(
              text = stringResource(R.string.qr_scanner_title),
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = buildString {
                append(targetClassName ?: "All Classes")
                append(" · ")
                append(DateUtils.formatShortDate(dateEpochDay))
                if (scannedCount > 0) append(" · $scannedCount scanned")
              },
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFFF3C677),
              maxLines = 1,
            )
          }
        },
        actions = {
          if (hasCameraPermission && activeCamera?.cameraInfo?.hasFlashUnit() == true) {
            IconButton(
              onClick = {
                val next = !torchEnabled
                torchEnabled = next
                activeCamera?.cameraControl?.enableTorch(next)
              },
              modifier = Modifier.testTag("qr_torch_button"),
            ) {
              Icon(
                imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                contentDescription = stringResource(R.string.qr_scanner_torch),
                tint = if (torchEnabled) SunlitAmber else Color.White,
              )
            }
          }
        },
      )
    },
  ) { innerPadding ->
    if (!hasCameraPermission) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = RoundedCornerShape(26.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Box(
              modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
              )
            }
            Text(
              text = stringResource(R.string.qr_scanner_permission_title),
              style = MaterialTheme.typography.headlineSmall,
              textAlign = TextAlign.Center,
            )
            Text(
              text = stringResource(R.string.qr_scanner_permission_body),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Button(
              onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("grant_camera_permission_button"),
            ) {
              Text(stringResource(R.string.qr_scanner_grant_permission))
            }
          }
        }
      }
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        // Camera Preview + Viewfinder Frame
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black),
          contentAlignment = Alignment.Center,
        ) {
          AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
          )

          // Crisp corner viewfinder overlay
          ViewfinderFrame(
            frameColor = when (scanResult) {
              is QrScanResult.MarkedPresent -> StatusPresent
              is QrScanResult.Invalid -> StatusAbsent
              null -> Color(0xFFF3C677)
            },
            modifier = Modifier.size(220.dp),
          )

          // Status badge pinned at bottom of preview
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.68f),
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 16.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.QrCodeScanner,
                contentDescription = null,
                tint = Color(0xFFF3C677),
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // Student Details & Scan Next Card
        Surface(
          shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          tonalElevation = 4.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            AnimatedVisibility(visible = scanResult == null) {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = stringResource(R.string.qr_scanner_waiting),
                  style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFontFamily),
                )
                Text(
                  text = stringResource(R.string.qr_scanner_format_hint),
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            when (val res = scanResult) {
              is QrScanResult.MarkedPresent -> {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = StatusPresent.copy(alpha = 0.11f),
                  border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.35f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = StatusPresent,
                      modifier = Modifier.size(36.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = res.studentName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "${res.className} · Roll ${res.rollNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = if (res.newlyAdded) {
                          "PRESENT · Added to roster"
                        } else {
                          "Attendance: PRESENT"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = StatusPresent,
                      )
                    }
                  }
                }
              }

              is QrScanResult.Invalid -> {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = StatusAbsent.copy(alpha = 0.10f),
                  border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.35f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.ErrorOutline,
                      contentDescription = null,
                      tint = StatusAbsent,
                      modifier = Modifier.size(34.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = stringResource(R.string.qr_scanner_invalid),
                        style = MaterialTheme.typography.titleMedium,
                        color = StatusAbsent,
                      )
                      Text(
                        text = res.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }

              null -> Unit
            }

            Button(
              onClick = {
                alreadyScanned.set(false)
                scanResult = null
                statusText = "Camera ready — align student QR code"
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (scanResult != null) MaterialTheme.colorScheme.primary else SunlitAmber,
                contentColor = Color.White,
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("scan_next_student_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (scanResult == null) {
                  "READY TO SCAN"
                } else {
                  stringResource(R.string.qr_scanner_next_student).uppercase()
                },
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ViewfinderFrame(
  frameColor: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val corner = 30.dp.toPx()
    val stroke = 4.dp.toPx()
    val w = size.width
    val h = size.height

    // Top-left
    drawLine(frameColor, Offset(0f, corner), Offset(0f, 0f), stroke, StrokeCap.Round)
    drawLine(frameColor, Offset(0f, 0f), Offset(corner, 0f), stroke, StrokeCap.Round)
    // Top-right
    drawLine(frameColor, Offset(w - corner, 0f), Offset(w, 0f), stroke, StrokeCap.Round)
    drawLine(frameColor, Offset(w, 0f), Offset(w, corner), stroke, StrokeCap.Round)
    // Bottom-left
    drawLine(frameColor, Offset(0f, h - corner), Offset(0f, h), stroke, StrokeCap.Round)
    drawLine(frameColor, Offset(0f, h), Offset(corner, h), stroke, StrokeCap.Round)
    // Bottom-right
    drawLine(frameColor, Offset(w - corner, h), Offset(w, h), stroke, StrokeCap.Round)
    drawLine(frameColor, Offset(w, h - corner), Offset(w, h), stroke, StrokeCap.Round)
  }
}
