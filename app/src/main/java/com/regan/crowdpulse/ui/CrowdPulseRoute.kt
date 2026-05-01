package com.regan.crowdpulse.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.regan.crowdpulse.model.CrowdHistoryPoint
import com.regan.crowdpulse.model.CrowdSnapshot
import com.regan.crowdpulse.model.CrowdStatus
import com.regan.crowdpulse.util.formatWatchTimestamp

@Composable
fun CrowdPulseRoute(viewModel: CrowdPulseViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var notificationPermissionGranted by remember {
        mutableStateOf(hasNotificationPermission(context))
    }
    var pendingEnableAlerts by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationPermissionGranted = granted
        if (granted && pendingEnableAlerts) {
            viewModel.setAlertsEnabled(true)
        }
        pendingEnableAlerts = false
    }

    CrowdPulseScreen(
        uiState = uiState,
        notificationsBlocked = uiState.alertsEnabled && !notificationPermissionGranted,
        onRefresh = viewModel::refresh,
        onCheckIn = viewModel::checkIn,
        onToggleAlerts = { enable ->
            if (!enable) {
                pendingEnableAlerts = false
                viewModel.setAlertsEnabled(false)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationPermissionGranted) {
                pendingEnableAlerts = true
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.setAlertsEnabled(true)
            }
        },
    )
}

@Composable
private fun CrowdPulseScreen(
    uiState: CrowdPulseUiState,
    notificationsBlocked: Boolean,
    onRefresh: () -> Unit,
    onCheckIn: () -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CrowdPulsePalette.Background)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TopLabel(
                snapshot = uiState.snapshot,
                isRefreshing = uiState.isRefreshing,
            )
            HeroStatusCard(snapshot = uiState.snapshot)

            PrimaryChip(
                title = "Check in",
                subtitle = "Add what you see nearby",
                strong = true,
                onClick = onCheckIn,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CompactActionChip(
                    title = if (uiState.isRefreshing) "Refreshing" else "Refresh",
                    subtitle = "Update score",
                    modifier = Modifier.weight(1f),
                    onClick = onRefresh,
                )
                CompactActionChip(
                    title = if (uiState.alertsEnabled && !notificationsBlocked) "Alerts on" else "Alerts off",
                    subtitle = if (notificationsBlocked) "Need permission" else "Busy/quiet nudges",
                    modifier = Modifier.weight(1f),
                    onClick = { onToggleAlerts(!uiState.alertsEnabled) },
                )
            }

            SignalCard(snapshot = uiState.snapshot)
            TrendCard(
                history = uiState.history,
                totalCheckIns = uiState.totalCheckIns,
            )

            MetaCard(snapshot = uiState.snapshot)
            Spacer(modifier = Modifier.height(12.dp))
        }

        ScrollIndicator(
            state = scrollState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp),
        )
    }
}

@Composable
private fun TopLabel(
    snapshot: CrowdSnapshot,
    isRefreshing: Boolean,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(CrowdPulsePalette.Chrome)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(statusColor(snapshot.status)),
        )
        Text(
            text = "CrowdPulse",
            color = CrowdPulsePalette.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = if (isRefreshing) "Refreshing" else "Updated ${formatWatchTimestamp(snapshot.updatedAt)}",
            color = CrowdPulsePalette.TextMuted,
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun HeroStatusCard(snapshot: CrowdSnapshot) {
    Panel(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CrowdScoreDial(snapshot = snapshot)
            Text(
                text = snapshot.status.label,
                color = CrowdPulsePalette.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = snapshot.summary,
                color = CrowdPulsePalette.TextMuted,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 170.dp),
            )
        }
    }
}

@Composable
private fun CrowdScoreDial(snapshot: CrowdSnapshot) {
    val animatedProgress by animateFloatAsState(
        targetValue = snapshot.progress.coerceIn(0f, 1f),
        label = "crowd_score_progress",
    )
    val accent = statusColor(snapshot.status)

    Box(
        modifier = Modifier
            .size(118.dp)
            .semantics {
                contentDescription =
                    "Crowd density score ${snapshot.score} out of 100, status ${snapshot.status.label}"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 9.dp.toPx()
            val diameter = size.minDimension
            val topLeft = Offset(
                (size.width - diameter) / 2f,
                (size.height - diameter) / 2f,
            )
            val arcSize = Size(diameter, diameter)
            drawArc(
                color = CrowdPulsePalette.Track,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawArc(
                color = accent,
                startAngle = 140f,
                sweepAngle = maxOf(10f, 260f * animatedProgress),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = snapshot.score.toString(),
                color = CrowdPulsePalette.TextPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = "density",
                color = CrowdPulsePalette.TextMuted,
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun PrimaryChip(
    title: String,
    subtitle: String,
    strong: Boolean,
    onClick: () -> Unit,
) {
    val background = if (strong) CrowdPulsePalette.ActionPrimary else CrowdPulsePalette.Chrome
    val titleColor = if (strong) CrowdPulsePalette.ActionPrimaryText else CrowdPulsePalette.TextPrimary
    val subtitleColor = if (strong) CrowdPulsePalette.ActionPrimaryText.copy(alpha = 0.82f) else CrowdPulsePalette.TextMuted

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(background)
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = title,
            color = titleColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = subtitleColor,
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun CompactActionChip(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(CrowdPulsePalette.Chrome)
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = title,
            color = CrowdPulsePalette.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = CrowdPulsePalette.TextMuted,
            fontSize = 9.sp,
            lineHeight = 11.sp,
        )
    }
}

@Composable
private fun SignalCard(snapshot: CrowdSnapshot) {
    Panel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Signals")
        SignalRow(label = "Nearby devices", value = snapshot.nearbyDeviceSignal, tone = toneForSignal(snapshot.nearbyDeviceSignal))
        SignalRow(label = "Time pattern", value = snapshot.timePatternSignal, tone = toneForSignal(snapshot.timePatternSignal))
        SignalRow(label = "User check-ins", value = snapshot.userCheckInSignal, tone = toneForSignal(snapshot.userCheckInSignal))
    }
}

@Composable
private fun SignalRow(
    label: String,
    value: Int,
    tone: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = CrowdPulsePalette.TextMuted,
            fontSize = 11.sp,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(tone),
            )
            Text(
                text = value.toString(),
                color = CrowdPulsePalette.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun TrendCard(
    history: List<CrowdHistoryPoint>,
    totalCheckIns: Int,
) {
    val points = history.take(5).reversed()

    Panel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Recent trend")
        if (points.isEmpty()) {
            Text(
                text = "Trend appears after a few refreshes.",
                color = CrowdPulsePalette.TextMuted,
                fontSize = 11.sp,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                points.forEach { point ->
                    TrendBar(point = point)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Manual check-ins: $totalCheckIns",
            color = CrowdPulsePalette.TextMuted,
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun TrendBar(point: CrowdHistoryPoint) {
    val height = (14 + point.score * 0.42f).coerceAtMost(52f).dp

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(height)
                .clip(RoundedCornerShape(99.dp))
                .background(statusColor(point.status)),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = point.score.toString(),
            color = CrowdPulsePalette.TextMuted,
            fontSize = 8.sp,
        )
    }
}

@Composable
private fun MetaCard(snapshot: CrowdSnapshot) {
    Panel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel("How it works")
        Text(
            text = "CrowdPulse mixes nearby activity, time pressure, and local check-ins into one quick watch score.",
            color = CrowdPulsePalette.TextMuted,
            fontSize = 11.sp,
            lineHeight = 14.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Last watch update ${formatWatchTimestamp(snapshot.updatedAt)}",
            color = CrowdPulsePalette.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = CrowdPulsePalette.TextPrimary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun Panel(
    modifier: Modifier = Modifier,
    contentPadding: Modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(CrowdPulsePalette.Chrome)
            .border(1.dp, CrowdPulsePalette.ChromeBorder, RoundedCornerShape(26.dp))
            .then(contentPadding),
        content = content,
    )
}

private fun toneForSignal(value: Int): Color = when {
    value >= 70 -> CrowdPulsePalette.Busy
    value >= 40 -> CrowdPulsePalette.Steady
    else -> CrowdPulsePalette.Quiet
}

private fun statusColor(status: CrowdStatus): Color = when (status) {
    CrowdStatus.QUIET -> CrowdPulsePalette.Quiet
    CrowdStatus.STEADY -> CrowdPulsePalette.Steady
    CrowdStatus.BUSY -> CrowdPulsePalette.Busy
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

private object CrowdPulsePalette {
    val Background = Color(0xFF030504)
    val Chrome = Color(0xFF121715)
    val ChromeBorder = Color(0xFF1E2622)
    val Track = Color(0xFF1F2824)
    val TextPrimary = Color(0xFFF4F7F3)
    val TextMuted = Color(0xFFAFBBB3)
    val Quiet = Color(0xFF63D59F)
    val Steady = Color(0xFFFFC766)
    val Busy = Color(0xFFFF7B63)
    val ActionPrimary = Color(0xFFF4F7F3)
    val ActionPrimaryText = Color(0xFF08100D)
}
