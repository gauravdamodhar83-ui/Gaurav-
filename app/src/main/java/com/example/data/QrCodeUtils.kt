package com.example.data

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

object QrCodeUtils {

  /**
   * Normalizes a class name (e.g. "8th A", "Grade 9B") into a compact QR class code
   * (e.g. "8A", "9B") compatible with SMARTSCHOOL|<CLASS_CODE>|<ROLL>|<NAME>.
   */
  fun normalizeClassCode(raw: String): String =
    raw.uppercase()
      .replace("GRADE", "")
      .replace("CLASS", "")
      .replace("TH", "")
      .replace("ST", "")
      .replace("ND", "")
      .replace("RD", "")
      .filter { it.isLetterOrDigit() }
      .ifEmpty { "CLS" }

  fun buildStudentQrPayload(
    className: String,
    rollNumber: String,
    studentName: String,
  ): String {
    val cleanCode = normalizeClassCode(className)
    val cleanRoll = rollNumber.trim().ifEmpty { "001" }
    val cleanName = studentName.trim().replace("|", " ")
    return "SMARTSCHOOL|$cleanCode|$cleanRoll|$cleanName"
  }

  fun buildParentJoinCode(className: String, rollNumber: String): String =
    "${normalizeClassCode(className)}-${rollNumber.trim().uppercase()}"

  fun generateQrImageBitmap(payload: String, sizePx: Int = 512): ImageBitmap? =
    try {
      val hints = mapOf(
        EncodeHintType.MARGIN to 1,
        EncodeHintType.CHARACTER_SET to "UTF-8",
      )
      val matrix = QRCodeWriter().encode(
        payload,
        BarcodeFormat.QR_CODE,
        sizePx,
        sizePx,
        hints,
      )
      val width = matrix.width
      val height = matrix.height
      val pixels = IntArray(width * height)
      for (y in 0 until height) {
        val offset = y * width
        for (x in 0 until width) {
          pixels[offset + x] = if (matrix[x, y]) {
            AndroidColor.rgb(15, 67, 56) // Deep forest teal QR modules for brand polish
          } else {
            AndroidColor.WHITE
          }
        }
      }
      val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
      bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
      bitmap.asImageBitmap()
    } catch (_: Exception) {
      null
    }
}
