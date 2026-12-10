package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FaultStatus
import com.example.ui.theme.DiagnosticGold
import com.example.ui.theme.DiagnosticGoldSoft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlateInk
import com.example.ui.theme.PlateYellow
import com.example.ui.theme.StatusInvestigatingBorder
import com.example.ui.theme.StatusInvestigatingContainer
import com.example.ui.theme.StatusInvestigatingContent
import com.example.ui.theme.StatusOpenBorder
import com.example.ui.theme.StatusOpenContainer
import com.example.ui.theme.StatusOpenContent
import com.example.ui.theme.StatusResolvedBorder
import com.example.ui.theme.StatusResolvedContainer
import com.example.ui.theme.StatusResolvedContent
import com.example.ui.theme.WorkshopSlateDark

data class StatusColors(
  val container: Color,
  val content: Color,
  val border: Color,
  val accent: Color,
  val icon: ImageVector,
)

fun FaultStatus.colors(): StatusColors = when (this) {
  FaultStatus.OPEN -> StatusColors(
    container = StatusOpenContainer,
    content = StatusOpenContent,
    border = StatusOpenBorder,
    accent = StatusOpenContent,
    icon = Icons.Filled.ErrorOutline,
  )
  FaultStatus.IN_ONDERZOEK -> StatusColors(
    container = StatusInvestigatingContainer,
    content = StatusInvestigatingContent,
    border = StatusInvestigatingBorder,
    accent = DiagnosticGold,
    icon = Icons.Filled.Build,
  )
  FaultStatus.OPGELOST -> StatusColors(
    container = StatusResolvedContainer,
    content = StatusResolvedContent,
    border = StatusResolvedBorder,
    accent = StatusResolvedContent,
    icon = Icons.Filled.CheckCircle,
  )
}

@Composable
fun StatusBadge(
  status: FaultStatus,
  modifier: Modifier = Modifier,
) {
  val colors = status.colors()
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = colors.container,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = colors.icon,
        contentDescription = null,
        tint = colors.content,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = status.labelNl,
        style = MaterialTheme.typography.labelMedium,
        color = colors.content,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun DtcCodeBadge(
  code: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = DiagnosticGoldSoft,
    border = BorderStroke(1.dp, DiagnosticGold),
  ) {
    Text(
      text = code.uppercase(),
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      color = WorkshopSlateDark,
    )
  }
}

@Composable
fun SystemTag(
  system: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.secondaryContainer,
  ) {
    Text(
      text = system,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSecondaryContainer,
    )
  }
}

@Composable
fun LicensePlateTag(
  plate: String,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(6.dp))
      .background(PlateYellow)
      .border(1.dp, PlateInk.copy(alpha = 0.45f), RoundedCornerShape(6.dp)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .background(Color(0xFF003399))
        .padding(horizontal = 4.dp, vertical = 3.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "NL",
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
    }
    Text(
      text = plate.uppercase(),
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp,
      color = PlateInk,
      letterSpacing = 0.6.sp,
    )
  }
}

@Composable
fun SectionHeader(
  title: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.secondary,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
