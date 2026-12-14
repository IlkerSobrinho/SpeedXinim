package com.speedxinim.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.speedxinim.app.data.repository.AppSecurityFinding
import com.speedxinim.app.data.repository.CheckStatus
import com.speedxinim.app.data.repository.SystemCheckItem
import com.speedxinim.app.ui.SpeedXinimUiState
import com.speedxinim.app.ui.components.RaccoonMascot
import com.speedxinim.app.ui.components.RaccoonMood
import com.speedxinim.app.ui.theme.SkyAccent
import com.speedxinim.app.ui.theme.StatusAttention
import com.speedxinim.app.ui.theme.StatusGreat
import com.speedxinim.app.ui.theme.StatusNeedsCare

@Composable
fun HealthCheckScreen(
    state: SpeedXinimUiState,
    onRunCheckup: () -> Unit,
    onOpenAppSettings: (String) -> Unit,
    onTrustApp: (String) -> Unit,
    onUntrustApp: (String) -> Unit
) {
    val report = state.healthReport
    var showSystemApps by rememberSaveable { mutableStateOf(false) }
    var showTrustedApps by rememberSaveable { mutableStateOf(false) }

    val mood = when {
        state.isScanningHealth -> RaccoonMood.DETECTIVE
        report == null -> RaccoonMood.DETECTIVE
        report.score >= 88 -> RaccoonMood.HAPPY
        else -> RaccoonMood.CHILL
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Check-up do Xinim",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Auditoria real de permissões concedidas e acessos especiais ativos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Card principal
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
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RaccoonMascot(mood = mood, size = 140.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    if (report != null && !state.isScanningHealth) {
                        val scoreColor = when {
                            report.score >= 90 -> StatusGreat
                            report.score >= 75 -> StatusAttention
                            else -> StatusNeedsCare
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = scoreColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Nota de Saúde: ${report.score}/100",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = scoreColor,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = report.headline,
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = report.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = if (state.isScanningHealth) {
                                "Verificando permissões realmente ativas..."
                            } else {
                                "Bora fazer um check-up real?"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ignoro apps desativados e mostro apenas permissões que estão realmente ligadas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onRunCheckup,
                        enabled = !state.isScanningHealth,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SkyAccent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 15.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isScanningHealth) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Auditando...", style = MaterialTheme.typography.titleMedium)
                        } else {
                            Icon(imageVector = Icons.Rounded.HealthAndSafety, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (report == null) "Fazer Check-up Agora" else "Refazer Check-up",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }

        if (report != null) {
            // Resumo transparente de quantos apps ativos foram auditados
            item {
                Text(
                    text = "Apps do Usuário (${report.userAppsScanned} ativos)",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            if (report.userAppFindings.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = StatusGreat
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Nenhum app do usuário com acessos sensíveis fora do esperado!",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                items(report.userAppFindings, key = { "user_${it.packageName}" }) { finding ->
                    AppFindingCard(
                        finding = finding,
                        onOpenDetails = { onOpenAppSettings(finding.packageName) },
                        onTrustClick = { onTrustApp(finding.packageName) }
                    )
                }
            }

            // Apps do Sistema / Fabricante (separados claramente e recolhíveis)
            if (report.systemAppFindings.isNotEmpty()) {
                item {
                    CollapsibleHeader(
                        title = "Apps do Sistema / Fabricante (${report.systemAppFindings.size})",
                        subtitle = "${report.systemAppsScanned} pacotes de sistema ativos analisados",
                        expanded = showSystemApps,
                        onToggle = { showSystemApps = !showSystemApps }
                    )
                }
                if (showSystemApps) {
                    items(report.systemAppFindings, key = { "sys_${it.packageName}" }) { finding ->
                        AppFindingCard(
                            finding = finding,
                            onOpenDetails = { onOpenAppSettings(finding.packageName) },
                            onTrustClick = { onTrustApp(finding.packageName) }
                        )
                    }
                }
            }

            // Apps confiáveis (silenciados pelo usuário)
            if (report.trustedFindings.isNotEmpty()) {
                item {
                    CollapsibleHeader(
                        title = "Apps Confiáveis / Ignorados (${report.trustedFindings.size})",
                        subtitle = "Não descontam da sua Nota de Saúde",
                        expanded = showTrustedApps,
                        onToggle = { showTrustedApps = !showTrustedApps }
                    )
                }
                if (showTrustedApps) {
                    items(report.trustedFindings, key = { "trusted_${it.packageName}" }) { finding ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = StatusGreat
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = finding.appName,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onUntrustApp(finding.packageName) },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Monitorar")
                                }
                            }
                        }
                    }
                }
            }

            // Verificações do aparelho
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Proteções do aparelho",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            items(report.systemChecks, key = { it.id }) { check ->
                SystemCheckCard(item = check)
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppFindingCard(
    finding: AppSecurityFinding,
    onOpenDetails: () -> Unit,
    onTrustClick: () -> Unit
) {
    val accent = when (finding.status) {
        CheckStatus.GREAT -> StatusGreat
        CheckStatus.ATTENTION -> StatusAttention
        CheckStatus.NEEDS_CARE -> StatusNeedsCare
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (finding.status == CheckStatus.NEEDS_CARE) {
                            Icons.Rounded.Shield
                        } else {
                            Icons.Rounded.TipsAndUpdates
                        },
                        contentDescription = null,
                        tint = accent
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = finding.appName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (finding.isSystemApp) "App do sistema/fabricante" else "App instalado por você",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Permissões sensíveis realmente ativas:",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                finding.activePermissions.forEach { permLabel ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = permLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenDetails,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver detalhes")
                }

                OutlinedButton(
                    onClick = onTrustClick,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Confio")
                }
            }
        }
    }
}

@Composable
private fun CollapsibleHeader(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onToggle() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null
            )
        }
    }
}

@Composable
private fun SystemCheckCard(item: SystemCheckItem) {
    val (accent, icon) = when (item.status) {
        CheckStatus.GREAT -> StatusGreat to Icons.Rounded.CheckCircle
        CheckStatus.ATTENTION -> StatusAttention to Icons.Rounded.TipsAndUpdates
        CheckStatus.NEEDS_CARE -> StatusNeedsCare to Icons.Rounded.Shield
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.friendlyDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
