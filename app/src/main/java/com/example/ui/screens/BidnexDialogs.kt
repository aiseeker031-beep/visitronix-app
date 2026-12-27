package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QaReportEntity
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.CardDarkSurface
import com.example.ui.theme.DeepForestSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun QaReportsDialog(
    reports: List<QaReportEntity>,
    onClearReports: () -> Unit,
    onDismiss: () -> Unit
) {
    val formatter = SimpleDateFormat("HH:mm:ss", Locale.US)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepForestSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("QA Test Reports (${reports.size})", color = TextPrimary, fontWeight = FontWeight.Bold)
                if (reports.isNotEmpty()) {
                    TextButton(onClick = onClearReports) {
                        Text("Clear", color = SignalRed)
                    }
                }
            }
        },
        text = {
            if (reports.isEmpty()) {
                Text(
                    "No QA reports logged yet. Run Quick Check, Workflow, or Auto Engine to generate real reports.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(reports, key = { it.id }) { rep ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardDarkSurface,
                            border = BorderStroke(
                                1.dp,
                                if (rep.passed) NeonGreen.copy(alpha = 0.45f) else SignalRed.copy(alpha = 0.55f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${rep.profileName} • ${rep.modeName.replace("_", " ")}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill(
                                        text = if (rep.passed) "HTTP ${rep.httpStatus}" else "ERR",
                                        color = if (rep.passed) NeonGreen else SignalRed,
                                        containerColor = if (rep.passed) NeonGreenContainer else Color(0xFF2B0F15)
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = rep.targetUrl,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = rep.summary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.5.sp,
                                    color = if (rep.passed) NeonGreen else SignalRed
                                )
                                Text(
                                    text = "Logged at ${formatter.format(Date(rep.timestamp))} • ${rep.responseTimeMs}ms",
                                    fontSize = 10.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            NeonPrimaryButton(text = "Close", onClick = onDismiss)
        }
    )
}

@Composable
fun MaxPlanDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepForestSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("BIDNEX V6.6 Suite", color = TextPrimary, fontWeight = FontWeight.Bold)
                StatusPill(text = "MAX ACTIVE")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "All local automation, QA, multi-profile browser, proxy testing, and fingerprint inspection tools are unlocked in this build.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardDarkSurface,
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Included Capabilities", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("• Up to 50 isolated browser profile tabs", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                        Text("• 7 Website QA modes (Quick, Deep, Browser, Links, Forms, Workflow, Monitor)", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                        Text("• Bulk proxy paste, live IP/latency probe & public proxy feeds", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                        Text("• Per-profile Device Fingerprint inspector & JSON Import/Export", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                        Text("• Real Android Phone System Live Monitor (RAM / CPU / Network)", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            NeonPrimaryButton(text = "Awesome", onClick = onDismiss)
        }
    )
}
