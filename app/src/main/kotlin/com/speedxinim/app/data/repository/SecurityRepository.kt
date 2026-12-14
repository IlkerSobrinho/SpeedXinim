package com.speedxinim.app.data.repository

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Environment
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class CheckStatus {
    GREAT,      // Tudo tranquilo!
    ATTENTION,  // Vale dar uma olhadinha
    NEEDS_CARE  // Precisa de um cuidado extra
}

data class AppSecurityFinding(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val activePermissions: List<String>,
    val isTrusted: Boolean,
    val status: CheckStatus
)

data class SystemCheckItem(
    val id: String,
    val title: String,
    val friendlyDescription: String,
    val status: CheckStatus
)

data class HealthReport(
    val score: Int,
    val headline: String,
    val subtitle: String,
    val userAppsScanned: Int,
    val systemAppsScanned: Int,
    val userAppFindings: List<AppSecurityFinding>,
    val systemAppFindings: List<AppSecurityFinding>,
    val trustedFindings: List<AppSecurityFinding>,
    val systemChecks: List<SystemCheckItem>
)

/**
 * Auditoria real de segurança:
 * - Ignora apps desativados (!applicationInfo.enabled)
 * - Separa apps do usuário de apps do sistema/fabricante
 * - Lê apenas permissões EFETIVAMENTE CONCEDIDAS + 4 acessos especiais ativos
 */
class SecurityRepository(private val context: Context) {

    suspend fun runFullCheckup(trustedPackages: Set<String>): HealthReport = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)

        // 1. Coletar os 4 acessos especiais realmente ATIVOS no sistema
        val activeAccessibilityPkgs = getActiveAccessibilityPackages()
        val activeNotificationListenerPkgs = try {
            NotificationManagerCompat.getEnabledListenerPackages(context)
        } catch (_: Exception) {
            emptySet()
        }
        val activeDeviceAdminPkgs = getActiveDeviceAdminPackages()
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager

        var userAppsScanned = 0
        var systemAppsScanned = 0
        val userFindings = mutableListOf<AppSecurityFinding>()
        val systemFindings = mutableListOf<AppSecurityFinding>()
        val trustedFindings = mutableListOf<AppSecurityFinding>()

        for (pkgInfo in packages) {
            val appInfo = pkgInfo.applicationInfo ?: continue
            // Ignorar apps desativados (corrige falso positivo de apps pré-instalados desativados como Smart Tutor)
            if (!appInfo.enabled) continue
            if (pkgInfo.packageName == context.packageName) continue

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem) systemAppsScanned++ else userAppsScanned++

            val grantedRuntime = extractGrantedSensitivePermissions(pkgInfo)
            val specialAccesses = mutableListOf<String>()

            if (activeAccessibilityPkgs.contains(pkgInfo.packageName)) {
                specialAccesses.add("Serviço de Acessibilidade ativo")
            }
            if (activeNotificationListenerPkgs.contains(pkgInfo.packageName)) {
                specialAccesses.add("Leitura de notificações ativa")
            }
            if (activeDeviceAdminPkgs.contains(pkgInfo.packageName)) {
                specialAccesses.add("Administrador do dispositivo ativo")
            }
            if (hasActiveOverlayPermission(appOps, appInfo.uid, pkgInfo.packageName)) {
                specialAccesses.add("Aparecer sobre outros apps (ativo)")
            }

            val allActive = specialAccesses + grantedRuntime
            // Só sinaliza se realmente tiver acesso especial ativo OU combinação sensível concedida
            val shouldFlag = if (!isSystem) {
                specialAccesses.isNotEmpty() || grantedRuntime.size >= 2
            } else {
                // Para apps de sistema/fabricante, só destaca se tiver acesso especial de alto impacto ativo
                activeAccessibilityPkgs.contains(pkgInfo.packageName) ||
                    activeDeviceAdminPkgs.contains(pkgInfo.packageName)
            }

            if (shouldFlag && allActive.isNotEmpty()) {
                val appName = try {
                    pm.getApplicationLabel(appInfo).toString()
                } catch (_: Exception) {
                    pkgInfo.packageName
                }
                val isTrusted = trustedPackages.contains(pkgInfo.packageName)
                val status = if (activeAccessibilityPkgs.contains(pkgInfo.packageName) ||
                    activeDeviceAdminPkgs.contains(pkgInfo.packageName)
                ) {
                    CheckStatus.NEEDS_CARE
                } else {
                    CheckStatus.ATTENTION
                }

                val finding = AppSecurityFinding(
                    packageName = pkgInfo.packageName,
                    appName = appName,
                    isSystemApp = isSystem,
                    activePermissions = allActive,
                    isTrusted = isTrusted,
                    status = status
                )

                when {
                    isTrusted -> trustedFindings.add(finding)
                    isSystem -> systemFindings.add(finding)
                    else -> userFindings.add(finding)
                }
            }
        }

        // 2. Verificações do aparelho
        val systemChecks = mutableListOf<SystemCheckItem>()
        var score = 100

        // Penalidade justa apenas para apps do usuário não silenciados
        val highImpactCount = userFindings.count { it.status == CheckStatus.NEEDS_CARE }
        val attentionCount = userFindings.count { it.status == CheckStatus.ATTENTION }
        score -= (highImpactCount * 10 + attentionCount * 5).coerceAtMost(25)

        // Bloqueio de tela
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (keyguard.isDeviceSecure) {
            systemChecks.add(
                SystemCheckItem(
                    id = "lock_ok",
                    title = "Tela protegida com senha",
                    friendlyDescription = "Seu celular tem bloqueio configurado. Ótimo para proteger seus dados!",
                    status = CheckStatus.GREAT
                )
            )
        } else {
            score -= 15
            systemChecks.add(
                SystemCheckItem(
                    id = "lock_missing",
                    title = "Celular sem senha na tela",
                    friendlyDescription = "Ativar PIN, padrão ou digital evita acesso indevido se você perder o aparelho.",
                    status = CheckStatus.NEEDS_CARE
                )
            )
        }

        // Depuração USB
        val adbEnabled = try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        } catch (_: Exception) {
            false
        }
        if (adbEnabled) {
            score -= 8
            systemChecks.add(
                SystemCheckItem(
                    id = "adb_on",
                    title = "Depuração USB ativada",
                    friendlyDescription = "Se você não está conectando o celular para desenvolver no PC, vale desligar para ficar mais protegido.",
                    status = CheckStatus.ATTENTION
                )
            )
        } else {
            systemChecks.add(
                SystemCheckItem(
                    id = "adb_ok",
                    title = "Conexão USB protegida",
                    friendlyDescription = "Depuração USB desativada — nenhuma porta de desenvolvimento exposta.",
                    status = CheckStatus.GREAT
                )
            )
        }

        // Temperatura da bateria
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tempC = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300) ?: 300) / 10f
        if (tempC >= 41f) {
            score -= 10
            systemChecks.add(
                SystemCheckItem(
                    id = "temp_warm",
                    title = "Bateria aquecida (${String.format("%.1f", tempC)}°C)",
                    friendlyDescription = "O aparelho está acima do ideal. Dê uma pausa em jogos ou tire da tomada por alguns minutos.",
                    status = CheckStatus.NEEDS_CARE
                )
            )
        } else {
            systemChecks.add(
                SystemCheckItem(
                    id = "temp_ok",
                    title = "Temperatura saudável (${String.format("%.1f", tempC)}°C)",
                    friendlyDescription = "A bateria está operando em temperatura confortável.",
                    status = CheckStatus.GREAT
                )
            )
        }

        // APKs esquecidos em Downloads
        val leftoverApks = findLeftoverApks()
        if (leftoverApks.isNotEmpty()) {
            score -= 4
            systemChecks.add(
                SystemCheckItem(
                    id = "apks_found",
                    title = "${leftoverApks.size} instalador(es) .apk em Downloads",
                    friendlyDescription = "Há arquivos .apk antigos na pasta Downloads ocupando espaço sem necessidade.",
                    status = CheckStatus.ATTENTION
                )
            )
        } else {
            systemChecks.add(
                SystemCheckItem(
                    id = "apks_ok",
                    title = "Downloads sem instaladores sobrando",
                    friendlyDescription = "Nenhum arquivo .apk esquecido foi encontrado na pasta Downloads.",
                    status = CheckStatus.GREAT
                )
            )
        }

        val finalScore = score.coerceIn(40, 100)
        val (headline, subtitle) = when {
            finalScore >= 92 -> "Tudo tranquilo por aqui!" to
                "O Xinim revisou permissões realmente ativas e está tudo sob controle."
            finalScore >= 78 -> "Quase perfeito!" to
                "Alguns apps têm permissões amplas ativas — se você já confia neles, pode marcar como confiável."
            else -> "Vale uma revisão com calma" to
                "Sem sustos! Confira abaixo os acessos ativos que merecem sua atenção."
        }

        HealthReport(
            score = finalScore,
            headline = headline,
            subtitle = subtitle,
            userAppsScanned = userAppsScanned,
            systemAppsScanned = systemAppsScanned,
            userAppFindings = userFindings.sortedByDescending { it.activePermissions.size },
            systemAppFindings = systemFindings.sortedByDescending { it.activePermissions.size },
            trustedFindings = trustedFindings.sortedBy { it.appName.lowercase() },
            systemChecks = systemChecks
        )
    }

    private fun extractGrantedSensitivePermissions(pkgInfo: PackageInfo): List<String> {
        val perms = pkgInfo.requestedPermissions ?: return emptyList()
        val flags = pkgInfo.requestedPermissionsFlags ?: return emptyList()
        val granted = mutableListOf<String>()

        val sensitiveLabels = mapOf(
            "android.permission.READ_SMS" to "Ler mensagens SMS",
            "android.permission.RECEIVE_SMS" to "Receber mensagens SMS",
            "android.permission.SEND_SMS" to "Enviar mensagens SMS",
            "android.permission.READ_CALL_LOG" to "Ler histórico de chamadas",
            "android.permission.PROCESS_OUTGOING_CALLS" to "Monitorar chamadas",
            "android.permission.ACCESS_BACKGROUND_LOCATION" to "Localização o tempo todo (2º plano)",
            "android.permission.RECORD_AUDIO" to "Acesso ao microfone",
            "android.permission.CAMERA" to "Acesso à câmera",
            "android.permission.READ_CONTACTS" to "Ler seus contatos"
        )

        val count = minOf(perms.size, flags.size)
        for (i in 0 until count) {
            val isGranted = (flags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            if (isGranted) {
                val label = sensitiveLabels[perms[i]]
                if (label != null && !granted.contains(label)) {
                    granted.add(label)
                }
            }
        }
        return granted
    }

    private fun getActiveAccessibilityPackages(): Set<String> {
        return try {
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
            am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .mapNotNull { it.resolveInfo?.serviceInfo?.packageName }
                .toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun getActiveDeviceAdminPackages(): Set<String> {
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            dpm.activeAdmins?.map { it.packageName }?.toSet() ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun hasActiveOverlayPermission(appOps: AppOpsManager, uid: Int, packageName: String): Boolean {
        return try {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,
                uid,
                packageName
            ) == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    private fun findLeftoverApks(): List<File> {
        return try {
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            downloads?.listFiles { file ->
                file.isFile && file.name.endsWith(".apk", ignoreCase = true)
            }?.toList() ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }
}
