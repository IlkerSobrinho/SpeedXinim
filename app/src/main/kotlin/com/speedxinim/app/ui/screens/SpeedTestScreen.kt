package com.speedxinim.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speedxinim.app.data.local.SpeedTestHistoryEntity
import com.speedxinim.app.data.repository.SpeedPhase
import com.speedxinim.app.ui.SpeedXinimUiState
import com.speedxinim.app.ui.components.RaccoonMascot
import com.speedxinim.app.ui.components.RaccoonMood
import com.speedxinim.app.ui.theme.CoralSecondary
import com.speedxinim.app.ui.theme.MintPrimary
import com.speedxinim.app.ui.theme.SkyAccent
import com.speedxinim.app.ui.theme.VioletTurbo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SpeedTestScreen(
    state: SpeedXinimUiState,
    onStartTest: () -> Unit,
    onClearHistory: () -> Unit
) {
    val st = state.speedTest
    val isRunning = st.phase == SpeedPhase.WARMUP ||
        st.phase == SpeedPhase.PING ||
        st.phase == SpeedPhase.DOWNLOAD ||
        st.phase == SpeedPhase.UPLOAD

    val mood = when {
        isRunning -> RaccoonMood.SPEEDING
        st.phase == SpeedPhase.DONE -> RaccoonMood.HAPPY
        st.phase == SpeedPhase.ERROR -> RaccoonMood.SLEEPY
        else -> RaccoonMood.CHILL
    }

    val phaseLabel = when (st.phase) {
        SpeedPhase.IDLE -> "Pronto para testar sua internet!"
        SpeedPhase.WARMUP -> "Aquecendo conexão com servidor próximo..."
        SpeedPhase.PING -> "Medindo Ping e Jitter (5 amostras)..."
        SpeedPhase.DOWNLOAD -> "Testando Download (4 conexões paralelas)..."
        SpeedPhase.UPLOAD -> "Testando Upload (3 conexões paralelas)..."
        SpeedPhase.DONE -> "Teste calibrado concluído!"
        SpeedPhase.ERROR -> "Ops, deu uma travadinha"
    }

    val gaugeFractionTarget = when (st.phase) {
        SpeedPhase.IDLE, SpeedPhase.ERROR -> 0f
        SpeedPhase.WARMUP -> 0.08f
        SpeedPhase.PING -> 0.16f
        else -> (st.liveMbps / 200.0).toFloat().coerceIn(0.05f, 1f)
    }

    val animatedGauge by animateFloatAsState(
        targetValue = gaugeFractionTarget,
        animationSpec = tween(420),
        label = "speed_gauge"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Turbo Internet",
                    style = MaterialTheme.typography.headlineLarge,
                    color = VioletTurbo
                )
                Text(
                    text = "SpeedTest calibrado (Cloudflare CDN)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = VioletTurbo.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = null,
                        tint = VioletTurbo,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = st.ssid ?: st.connectionType,
                        style = MaterialTheme.typography.labelLarge,
                        color = VioletTurbo
                    )
                }
            }
        }

        // Card principal com Velocímetro + Mascote
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                VioletTurbo.copy(alpha = 0.10f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RaccoonMascot(mood = mood, size = 112.dp)

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(196.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 18.dp.toPx()
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                        drawArc(
                            color = VioletTurbo.copy(alpha = 0.14f),
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(SkyAccent, VioletTurbo, MintPrimary, SkyAccent)
                            ),
                            startAngle = 140f,
                            sweepAngle = 260f * animatedGauge,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (st.liveMbps > 0.0) String.format("%.1f", st.liveMbps) else "0.0",
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Mbps",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = phaseLabel,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onStartTest,
                    enabled = !isRunning,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletTurbo,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 15.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Testando...", style = MaterialTheme.typography.titleMedium)
                    } else {
                        Icon(imageVector = Icons.Rounded.Bolt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (st.phase == SpeedPhase.DONE) "Testar Novamente" else "Testar Internet Agora",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        // 4 Mini cards em 2 linhas: Ping + Jitter / Baixar + Enviar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SpeedStatPill(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.NetworkPing,
                tint = CoralSecondary,
                label = "Ping (mediana)",
                value = if (st.pingMs > 0) "${st.pingMs} ms" else "--"
            )
            SpeedStatPill(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.GraphicEq,
                tint = VioletTurbo,
                label = "Jitter",
                value = if (st.pingMs > 0) "${st.jitterMs} ms" else "--"
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SpeedStatPill(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.ArrowDownward,
                tint = MintPrimary,
                label = "Download",
                value = if (st.downloadMbps > 0) "${String.format("%.1f", st.downloadMbps)} Mbps" else "--"
            )
            SpeedStatPill(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.ArrowUpward,
                tint = SkyAccent,
                label = "Upload",
                value = if (st.uploadMbps > 0) "${String.format("%.1f", st.uploadMbps)} Mbps" else "--"
            )
        }

        if (st.phase == SpeedPhase.DONE && st.verdictTitle.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = st.verdictTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = st.verdictSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                    )
                }
            }
        } else if (st.phase == SpeedPhase.ERROR && st.errorMessage != null) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = st.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }

        // Histórico salvo no Room
        if (state.speedHistory.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Histórico recente",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onClearHistory) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Limpar histórico",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            state.speedHistory.take(8).forEach { entry ->
                SpeedHistoryRow(entry = entry)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SpeedHistoryRow(entry: SpeedTestHistoryEntity) {
    val formatter = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
    val dateLabel = formatter.format(Date(entry.timestampMillis))
    val netLabel = if (!entry.ssid.isNullOrBlank()) "${entry.networkType} · ${entry.ssid}" else entry.networkType

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = netLabel, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "$dateLabel · Ping ${entry.pingMs} ms (Jitter ${entry.jitterMs} ms)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "↓ ${String.format("%.1f", entry.downloadMbps)} Mbps",
                    style = MaterialTheme.typography.labelLarge,
                    color = MintPrimary
                )
                Text(
                    text = "↑ ${String.format("%.1f", entry.uploadMbps)} Mbps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SkyAccent
                )
            }
        }
    }
}

@Composable
private fun SpeedStatPill(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}
