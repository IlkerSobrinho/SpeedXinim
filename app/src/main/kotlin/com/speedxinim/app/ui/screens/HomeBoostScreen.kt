package com.speedxinim.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.speedxinim.app.data.repository.formatBytesFriendly
import com.speedxinim.app.ui.SpeedXinimUiState
import com.speedxinim.app.ui.components.RaccoonMascot
import com.speedxinim.app.ui.components.RaccoonMood
import com.speedxinim.app.ui.theme.CoralSecondary
import com.speedxinim.app.ui.theme.MintPrimary
import com.speedxinim.app.ui.theme.StatusAttention
import com.speedxinim.app.ui.theme.StatusGreat
import com.speedxinim.app.ui.theme.StatusNeedsCare

@Composable
fun HomeBoostScreen(
    state: SpeedXinimUiState,
    onRefreshClick: () -> Unit,
    onRequestUsagePermission: () -> Unit,
    onOpenAppSettings: (String) -> Unit
) {
    val metrics = state.metrics
    var showRamTooltip by rememberSaveable { mutableStateOf(false) }

    val mood = when {
        metrics.batteryTempCelsius >= 39f -> RaccoonMood.SLEEPY
        metrics.usedRamPercent >= 88 -> RaccoonMood.SLEEPY
        metrics.usedRamPercent >= 70 -> RaccoonMood.CHILL
        else -> RaccoonMood.HAPPY
    }

    val bubbleText = when {
        metrics.batteryTempCelsius >= 39f ->
            "Opa, o aparelho está quentinho (${String.format("%.1f", metrics.batteryTempCelsius)}°C). Vale dar uma folga!"
        metrics.usedRamPercent >= 88 ->
            "A memória está bem cheia agora (${metrics.usedRamPercent}%). Veja abaixo os apps mais ativos!"
        metrics.usedRamPercent >= 70 ->
            "Memória em ${metrics.usedRamPercent}% — no Android isso é super normal, ajuda os apps a abrirem rápido!"
        else ->
            "Tudo fresquinho e leve por aqui! Seu celular está ótimo."
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Cabeçalho
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SpeedXinim",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Painel honesto de saúde e desempenho",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefreshClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Atualizar leitura",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Cartão principal do Xinim (100% honesto, sem contagem placebo)
        item {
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
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 1.dp
                    ) {
                        Text(
                            text = bubbleText,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    RaccoonMascot(mood = mood, size = 156.dp)

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onRefreshClick,
                        enabled = !state.isRefreshingMetrics,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintPrimary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 15.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isRefreshingMetrics) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Lendo sensores...", style = MaterialTheme.typography.titleMedium)
                        } else {
                            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Atualizar Leitura Real", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }

        // Card de RAM com badge tocável + tooltip explicativo real
        item {
            val ramColor = when {
                metrics.usedRamPercent >= 90 -> StatusNeedsCare
                metrics.usedRamPercent >= 68 -> StatusAttention
                else -> StatusGreat
            }
            val ramLabel = when {
                metrics.usedRamPercent >= 90 -> "Bem cheia"
                metrics.usedRamPercent >= 68 -> "Normal"
                else -> "Com folga"
            }
            val animatedRam by animateFloatAsState(
                targetValue = metrics.usedRamPercent / 100f,
                animationSpec = tween(600),
                label = "ram_bar"
            )

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = ramColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Memória em uso (RAM)", style = MaterialTheme.typography.titleMedium)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ramColor.copy(alpha = 0.16f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showRamTooltip = !showRamTooltip }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ramLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ramColor
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.HelpOutline,
                                    contentDescription = "Entender uso da RAM",
                                    tint = ramColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { animatedRam.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50)),
                        color = ramColor,
                        trackColor = ramColor.copy(alpha = 0.16f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${formatBytesFriendly(metrics.availableRamBytes)} livres de ${formatBytesFriendly(metrics.totalRamBytes)} (${metrics.usedRamPercent}% em uso)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    AnimatedVisibility(visible = showRamTooltip) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Text(
                                text = "Por que 70% a 85% de RAM ocupada é saudável? O Android mantém apps recentes em cache na RAM de propósito para eles abrirem instantaneamente e gastarem menos bateria. RAM vazia é RAM desperdiçada — o sistema libera sozinho quando um app pesado precisa!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Espaço Livre + Bateria/Temperatura
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiniInfoCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Storage,
                    iconTint = CoralSecondary,
                    title = "Espaço livre",
                    value = formatBytesFriendly(metrics.freeStorageBytes),
                    subtitle = "${100 - metrics.usedStoragePercent}% disponível"
                )
                val tempWord = when {
                    metrics.batteryTempCelsius >= 40f -> "Quente"
                    metrics.batteryTempCelsius >= 36f -> "Morno"
                    else -> "Fresquinho"
                }
                MiniInfoCard(
                    modifier = Modifier.weight(1f),
                    icon = if (metrics.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                    iconTint = MintPrimary,
                    title = "Bateria",
                    value = "${metrics.batteryPercent}%",
                    subtitle = "${String.format("%.1f", metrics.batteryTempCelsius)}°C · $tempWord"
                )
            }
        }

        // Seção de Atividade Real via UsageStatsManager
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Atividade recente real",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Baseado nos dados reais de uso das últimas 3 horas. Abra o app nas configurações se quiser forçar parada ou limpar cache conscientemente.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!state.hasUsagePermission) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Ver apps realmente ativos",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Não chutamos quais apps estão abertos! Libere o Acesso a Dados de Uso para o Xinim ler o histórico real do Android.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = onRequestUsagePermission,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Permitir com 1 toque")
                        }
                    }
                }
            }
        } else if (state.recentApps.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nenhum app do usuário com atividade registrada nas últimas 3 horas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(state.recentApps, key = { it.packageName }) { app ->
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            val fgText = if (app.foregroundMinutes > 0) {
                                " · ${app.foregroundMinutes} min de uso"
                            } else {
                                ""
                            }
                            Text(
                                text = "Visto há ${app.minutesAgo} min$fgText",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onOpenAppSettings(app.packageName) },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SettingsApplications,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gerenciar")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun MiniInfoCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconTint: Color,
    title: String,
    value: String,
    subtitle: String
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
