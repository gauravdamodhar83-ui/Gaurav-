package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.notifications.AttendanceNotifier
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.SunlitAmber

@Composable
fun CloudSyncBanner(
  isSignedIn: Boolean,
  userEmail: String?,
  promptText: String,
  isSyncing: Boolean = false,
  onSyncNow: (() -> Unit)? = null,
  onAuthChanged: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isBusy by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  if (isSignedIn) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = StatusPresent.copy(alpha = 0.09f),
      border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.28f)),
      modifier = modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(StatusPresent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.CloudDone,
            contentDescription = null,
            tint = StatusPresent,
            modifier = Modifier.size(18.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.cloud_sync_active),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = StatusPresent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = stringResource(
              R.string.cloud_signed_in_as,
              userEmail?.takeIf { it.isNotBlank() } ?: "Google Account",
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (onSyncNow != null) {
          OutlinedButton(
            onClick = onSyncNow,
            enabled = !isSyncing,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.4f)),
            modifier = Modifier
              .height(48.dp)
              .testTag("cloud_sync_now_button"),
          ) {
            if (isSyncing) {
              CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = StatusPresent,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Sync,
                contentDescription = null,
                tint = StatusPresent,
                modifier = Modifier.size(16.dp),
              )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.cloud_sync_now),
              style = MaterialTheme.typography.labelMedium,
              color = StatusPresent,
            )
          }
        }

        IconButton(
          onClick = {
            if (!isBusy) {
              isBusy = true
              signOutGoogle(
                credentialManager = credentialManager,
                scope = scope,
                onSignOutComplete = {
                  isBusy = false
                  onAuthChanged()
                },
              )
            }
          },
          modifier = Modifier.testTag("cloud_sign_out_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Logout,
            contentDescription = stringResource(R.string.cloud_sign_out_button),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  } else {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.CloudOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(19.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.cloud_badge_live),
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = promptText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (errorMessage != null) {
          Text(
            text = errorMessage.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        Button(
          onClick = {
            if (!isBusy) {
              errorMessage = null
              isBusy = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                  isBusy = false
                  onAuthChanged()
                },
                onAuthCancelled = {
                  isBusy = false
                },
                onAuthError = { msg ->
                  isBusy = false
                  errorMessage = msg
                },
              )
            }
          },
          enabled = !isBusy,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("google_sign_in_button"),
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.AccountCircle,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.cloud_sign_in_button))
        }
      }
    }
  }
}

@Composable
fun NotificationPermissionBanner(
  modifier: Modifier = Modifier,
) {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

  val context = LocalContext.current
  var hasPermission by remember { mutableStateOf(AttendanceNotifier.hasPermission(context)) }
  if (hasPermission) return

  val launcher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasPermission = granted
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = SunlitAmber.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, SunlitAmber.copy(alpha = 0.36f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(SunlitAmber.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.NotificationsActive,
          contentDescription = null,
          tint = SunlitAmber,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = stringResource(R.string.notif_prompt_title),
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
          text = stringResource(R.string.notif_prompt_body),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Button(
        onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
        colors = ButtonDefaults.buttonColors(containerColor = SunlitAmber),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .height(48.dp)
          .testTag("enable_notifications_button"),
      ) {
        Text(
          text = stringResource(R.string.notif_enable_button),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}
