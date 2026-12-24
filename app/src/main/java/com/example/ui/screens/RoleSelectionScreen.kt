package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserRole
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.ForestTealDeep
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SunlitAmber

@Composable
fun RoleSelectionScreen(
  onSelectRole: (UserRole) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .safeDrawingPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 540.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 24.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Illustrated Brand Header
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = ForestTealDeep,
        shadowElevation = 3.dp,
        modifier = Modifier
          .fillMaxWidth()
          .height(192.dp),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          Image(
            painter = painterResource(id = R.drawable.img_hero_classroom),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    ForestTealDeep.copy(alpha = 0.44f),
                    ForestTealDeep.copy(alpha = 0.94f),
                  )
                )
              )
          )
          Column(
            modifier = Modifier
              .align(Alignment.BottomStart)
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, Color(0xFFF3C677).copy(alpha = 0.8f)),
                shadowElevation = 4.dp,
                modifier = Modifier.size(62.dp),
              ) {
                Image(
                  painter = painterResource(id = R.drawable.icon_safeschool_fg),
                  contentDescription = stringResource(R.string.app_name),
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "SCHOOL SECURITY",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF3C677),
                  ),
                )
                Text(
                  text = stringResource(R.string.role_select_title),
                  style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = DisplayFontFamily,
                    color = Color.White,
                  ),
                )
              }
            }
            Text(
              text = stringResource(R.string.role_select_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.9f),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = "Choose how you want to continue",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      RoleChoiceCard(
        icon = Icons.Rounded.School,
        title = stringResource(R.string.role_teacher_title),
        badge = "MANAGE & SCAN",
        description = stringResource(R.string.role_teacher_body),
        accentColor = ForestTeal,
        onClick = { onSelectRole(UserRole.TEACHER) },
        testTag = "select_teacher_role_card",
      )

      RoleChoiceCard(
        icon = Icons.Rounded.FamilyRestroom,
        title = stringResource(R.string.role_parent_title),
        badge = "LIVE UPDATES",
        description = stringResource(R.string.role_parent_body),
        accentColor = SunlitAmber,
        onClick = { onSelectRole(UserRole.PARENT) },
        testTag = "select_parent_role_card",
      )

      Text(
        text = "You can switch between Teacher & Parent anytime from the top bar.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
      )
    }
  }
}

@Composable
private fun RoleChoiceCard(
  icon: ImageVector,
  title: String,
  badge: String,
  description: String,
  accentColor: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.34f)),
    tonalElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(
        modifier = Modifier
          .size(60.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(32.dp),
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = badge,
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
          ),
          color = accentColor,
        )
        Text(
          text = title,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(accentColor),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = title,
          tint = Color.White,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
