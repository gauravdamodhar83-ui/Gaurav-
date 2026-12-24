package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.QrCodeUtils
import com.example.ui.theme.MonoFontFamily

@Composable
fun StudentQrBadgeCard(
  studentName: String,
  className: String,
  rollNumber: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val payload = remember(className, rollNumber, studentName) {
    QrCodeUtils.buildStudentQrPayload(className, rollNumber, studentName)
  }
  val joinCode = remember(className, rollNumber) {
    QrCodeUtils.buildParentJoinCode(className, rollNumber)
  }
  val qrBitmap = remember(payload) {
    QrCodeUtils.generateQrImageBitmap(payload, sizePx = 512)
  }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.qr_id_card_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
      )

      if (qrBitmap != null) {
        Box(
          modifier = Modifier
            .size(184.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            bitmap = qrBitmap,
            contentDescription = "QR code for $studentName",
            modifier = Modifier.size(164.dp),
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = "Parent Join Code: $joinCode",
          style = MaterialTheme.typography.labelLarge.copy(
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
          ),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = payload,
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }

      OutlinedButton(
        onClick = {
          val message = buildString {
            appendLine("SafeSchool Student Join Card")
            appendLine("Student: $studentName")
            appendLine("Class: $className · Roll: $rollNumber")
            appendLine("Parent Join Code: $joinCode")
            appendLine("QR Data: $payload")
          }
          val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "SafeSchool Join Code for $studentName")
            putExtra(Intent.EXTRA_TEXT, message)
          }
          context.startActivity(Intent.createChooser(intent, "Share Student Join Code"))
        },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("share_student_join_code_button"),
      ) {
        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.qr_id_share))
      }
    }
  }
}

@Composable
fun PostNoticeDialog(
  targetLabel: String,
  onDismiss: () -> Unit,
  onSend: (title: String, body: String) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.Campaign,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(
        text = stringResource(R.string.notice_post_title),
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Sending to parents of $targetLabel",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(stringResource(R.string.notice_subject_label)) },
          placeholder = { Text("e.g. Tomorrow's Science Lab") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("notice_title_input"),
        )
        OutlinedTextField(
          value = body,
          onValueChange = { body = it },
          label = { Text(stringResource(R.string.notice_body_label)) },
          placeholder = { Text("Write a short update for parents…") },
          minLines = 3,
          maxLines = 5,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("notice_body_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSend(title, body) },
        enabled = title.isNotBlank() && body.isNotBlank(),
        modifier = Modifier.testTag("send_notice_button"),
      ) {
        Text(stringResource(R.string.notice_send))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}
