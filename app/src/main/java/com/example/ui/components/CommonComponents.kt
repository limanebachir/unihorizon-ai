package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ApplicationStatus
import com.example.ui.theme.DangerRose
import com.example.ui.theme.DangerRoseSoftDark
import com.example.ui.theme.DangerRoseSoftLight
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoSoftDark
import com.example.ui.theme.InfoIndigoSoftLight
import com.example.ui.theme.PurpleInterview
import com.example.ui.theme.PurpleInterviewSoftDark
import com.example.ui.theme.PurpleInterviewSoftLight
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SuccessEmeraldSoftDark
import com.example.ui.theme.SuccessEmeraldSoftLight
import com.example.ui.theme.UniHorizonThemeTokens
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoftDark
import com.example.ui.theme.WarningAmberSoftLight

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = UniHorizonThemeTokens.isDark
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.72f else 0.9f)
    val surfaceColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.94f else 1f)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = surfaceColor,
        tonalElevation = if (isDark) 2.dp else 1.dp,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        content()
    }
}

@Composable
fun MatchScoreRing(
    score: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 62.dp,
    strokeWidth: Dp = 6.dp
) {
    val strings = UniHorizonThemeTokens.strings
    val isDark = UniHorizonThemeTokens.isDark
    val animatedFraction by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "match_score_arc"
    )
    val ringColor = when {
        score >= 82 -> SuccessEmerald
        score >= 68 -> MaterialTheme.colorScheme.primary
        score >= 55 -> WarningAmber
        else -> DangerRose
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.95f else 0.85f)

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(ringColor.copy(alpha = 0.78f), ringColor, ringColor.copy(alpha = 0.95f))
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedFraction,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "$score%",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = strings.matchLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DeadlineBadge(
    daysLeft: Long?,
    deadlineIso: String,
    modifier: Modifier = Modifier
) {
    val strings = UniHorizonThemeTokens.strings
    val isDark = UniHorizonThemeTokens.isDark
    val (bg, fg, label) = when {
        daysLeft == null -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            deadlineIso.take(10)
        )
        daysLeft < 0 -> Triple(
            if (isDark) DangerRoseSoftDark else DangerRoseSoftLight,
            DangerRose,
            strings.deadlinePassed
        )
        daysLeft == 0L -> Triple(
            if (isDark) DangerRoseSoftDark else DangerRoseSoftLight,
            DangerRose,
            strings.deadlineToday
        )
        daysLeft <= 21L -> Triple(
            if (isDark) WarningAmberSoftDark else WarningAmberSoftLight,
            WarningAmber,
            strings.deadlineDaysLeft(daysLeft)
        )
        else -> Triple(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.75f else 0.9f),
            MaterialTheme.colorScheme.primary,
            strings.deadlineDaysLeft(daysLeft)
        )
    }

    Row(
        modifier = modifier
            .background(bg, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun statusPillColors(status: ApplicationStatus): Pair<Color, Color> {
    val isDark = UniHorizonThemeTokens.isDark
    return when (status) {
        ApplicationStatus.SAVED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        ApplicationStatus.PREPARING -> (if (isDark) WarningAmberSoftDark else WarningAmberSoftLight) to WarningAmber
        ApplicationStatus.SUBMITTED -> (if (isDark) InfoIndigoSoftDark else InfoIndigoSoftLight) to InfoIndigo
        ApplicationStatus.INTERVIEW -> (if (isDark) PurpleInterviewSoftDark else PurpleInterviewSoftLight) to PurpleInterview
        ApplicationStatus.ACCEPTED -> (if (isDark) SuccessEmeraldSoftDark else SuccessEmeraldSoftLight) to SuccessEmerald
        ApplicationStatus.REJECTED -> (if (isDark) DangerRoseSoftDark else DangerRoseSoftLight) to DangerRose
    }
}

@Composable
fun StatusPill(
    status: ApplicationStatus,
    modifier: Modifier = Modifier
) {
    val strings = UniHorizonThemeTokens.strings
    val (bg, fg) = statusPillColors(status)
    Box(
        modifier = modifier
            .background(bg, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = strings.statusText(status),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1
        )
    }
}
