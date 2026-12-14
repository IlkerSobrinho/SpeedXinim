package com.speedxinim.app.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import com.speedxinim.app.data.local.SpeedTestDao
import com.speedxinim.app.data.local.SpeedTestHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SpeedPhase {
    IDLE,
    WARMUP,
    PING,
    DOWNLOAD,
    UPLOAD,
    DONE,
    ERROR
}

data class SpeedTestState(
    val phase: SpeedPhase = SpeedPhase.IDLE,
    val connectionType: String = "Verificando...",
    val ssid: String? = null,
    val pingMs: Int = 0,
    val jitterMs: Int = 0,
    val downloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val liveMbps: Double = 0.0,
    val progress: Float = 0f,
    val verdictTitle: String = "",
    val verdictSubtitle: String = "",
    val errorMessage: String? = null
)

/**
 * Motor calibrado de SpeedTest:
 * - CDN Cloudflare (baixa latência no Brasil)
 * - 1 requisição de warm-up (aquece DNS + TLS)
 * - Mediana de 5 pings + cálculo de Jitter
 * - Download e Upload com múltiplas streams paralelas via Coroutines
 * - Histórico persistido no Room
 */
class NetworkRepository(
    private val context: Context,
    private val speedTestDao: SpeedTestDao
) {

    fun observeHistory(): Flow<List<SpeedTestHistoryEntity>> = speedTestDao.observeRecent()

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        speedTestDao.clearAll()
    }

    fun detectConnectionInfo(): Pair<String, String?> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork ?: return "Sem internet" to null
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return "Sem internet" to null
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                val ssid = tryReadWifiSsid()
                "Wi-Fi" to ssid
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Dados Móveis" to null
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet" to null
            else -> "Conectado" to null
        }
    }

    @Suppress("DEPRECATION")
    private fun tryReadWifiSsid(): String? {
        return try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val raw = wm.connectionInfo?.ssid?.trim('"')
            if (raw.isNullOrBlank() || raw.equals("<unknown ssid>", ignoreCase = true)) null else raw
        } catch (_: Exception) {
            null
        }
    }

    suspend fun runCalibratedSpeedTest(onProgress: (SpeedTestState) -> Unit) = withContext(Dispatchers.IO) {
        val (connType, ssid) = detectConnectionInfo()
        if (connType == "Sem internet") {
            onProgress(
                SpeedTestState(
                    phase = SpeedPhase.ERROR,
                    connectionType = connType,
                    errorMessage = "Você está sem conexão no momento. Ligue o Wi-Fi ou os dados móveis e tente novamente!"
                )
            )
            return@withContext
        }

        try {
            // Fase 0: Warm-up (aquece DNS e handshake TLS antes de medir)
            onProgress(
                SpeedTestState(
                    phase = SpeedPhase.WARMUP,
                    connectionType = connType,
                    ssid = ssid,
                    progress = 0.08f
                )
            )
            doSingleLightweightPing()

            // Fase 1: Ping (mediana de 5 requisições) + Jitter
            onProgress(
                SpeedTestState(
                    phase = SpeedPhase.PING,
                    connectionType = connType,
                    ssid = ssid,
                    progress = 0.16f
                )
            )
            val (pingMs, jitterMs) = measurePingAndJitter()

            // Fase 2: Download multi-stream (4 conexões paralelas x 4 MB = 16 MB)
            onProgress(
                SpeedTestState(
                    phase = SpeedPhase.DOWNLOAD,
                    connectionType = connType,
                    ssid = ssid,
                    pingMs = pingMs,
                    jitterMs = jitterMs,
                    progress = 0.28f
                )
            )
            val downloadMbps = measureParallelDownloadMbps(streams = 4, bytesPerStream = 4_000_000L) { live, pct ->
                onProgress(
                    SpeedTestState(
                        phase = SpeedPhase.DOWNLOAD,
                        connectionType = connType,
                        ssid = ssid,
                        pingMs = pingMs,
                        jitterMs = jitterMs,
                        downloadMbps = live,
                        liveMbps = live,
                        progress = 0.28f + pct * 0.42f
                    )
                )
            }

            // Fase 3: Upload multi-stream (3 conexões paralelas x 1.5 MB = 4.5 MB)
            onProgress(
                SpeedTestState(
                    phase = SpeedPhase.UPLOAD,
                    connectionType = connType,
                    ssid = ssid,
                    pingMs = pingMs,
                    jitterMs = jitterMs,
                    downloadMbps = downloadMbps,
                    liveMbps = 0.0,
                    progress = 0.72f
                )
            )
            val uploadMbps = measureParallelUploadMbps(streams = 3, bytesPerStream = 1_500_000) { live, pct ->
                onProgress(
                    SpeedTestState(
                        phase = SpeedPhase.UPLOAD,
                        connectionType = connType,
                        ssid = ssid,
                        pingMs = pingMs,
                        jitterMs = jitterMs,
                        downloadMbps = downloadMbps,
                        uploadMbps = live,
                        liveMbps = live,
                        progress = 0.72f + pct * 0.26f
                    )
                )
            }

            // Salva no histórico Room
            speedTestDao.insert(
                SpeedTestHistoryEntity(
                    timestampMillis = System.currentTimeMillis(),
                    networkType = connType,
                    ssid = ssid,
                    pingMs = pingMs,
                    jitterMs = jitterMs,
                    downloadMbps = downloadMbps,
                    uploadMbps = uploadMbps
                )
            )

            val (verdictTitle, verdictSubtitle) = friendlyVerdict(downloadMbps, pingMs, jitterMs)
            onProgress(
                SpeedTestState(
                    phase = SpeedPhase.DONE,
                    connectionType = connType,
                    ssid = ssid,
                    pingMs = pingMs,
                    jitterMs = jitterMs,
                    downloadMbps = downloadMbps,
                    uploadMbps = uploadMbps,
                    liveMbps = downloadMbps,
                    progress = 1f,
                    verdictTitle = verdictTitle,
                    verdictSubtitle = verdictSubtitle
                )
            )
        } catch (_: Exception) {
            onProgress(
                SpeedTestState(
                    phase = SpeedPhase.ERROR,
                    connectionType = connType,
                    ssid = ssid,
                    errorMessage = "A conexão oscilou durante o teste. Tente novamente em alguns segundos!"
                )
            )
        }
    }

    private fun doSingleLightweightPing(): Long {
        val url = URL("https://speed.cloudflare.com/__down?bytes=0")
        val start = System.nanoTime()
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            requestMethod = "GET"
            useCaches = false
            setRequestProperty("Connection", "keep-alive")
        }
        return try {
            conn.responseCode
            conn.inputStream.use { it.readBytes() }
            (System.nanoTime() - start) / 1_000_000L
        } finally {
            conn.disconnect()
        }
    }

    private fun measurePingAndJitter(): Pair<Int, Int> {
        val samples = mutableListOf<Long>()
        repeat(5) {
            samples.add(doSingleLightweightPing())
        }
        val sorted = samples.sorted()
        val median = sorted[sorted.size / 2].toInt()

        val diffs = mutableListOf<Long>()
        for (i in 1 until samples.size) {
            diffs.add(abs(samples[i] - samples[i - 1]))
        }
        val jitter = if (diffs.isEmpty()) 0 else diffs.average().roundToInt()
        return median to jitter
    }

    private suspend fun measureParallelDownloadMbps(
        streams: Int,
        bytesPerStream: Long,
        onSample: (Double, Float) -> Unit
    ): Double = coroutineScope {
        val totalExpected = bytesPerStream * streams
        val totalDownloaded = AtomicLong(0L)
        val startNano = System.nanoTime()
        val lastNotify = AtomicLong(startNano)

        val jobs = (0 until streams).map {
            async(Dispatchers.IO) {
                val url = URL("https://speed.cloudflare.com/__down?bytes=$bytesPerStream")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 15000
                    requestMethod = "GET"
                    useCaches = false
                }
                try {
                    val buffer = ByteArray(64 * 1024)
                    conn.inputStream.use { input ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            val acc = totalDownloaded.addAndGet(read.toLong())
                            val now = System.nanoTime()
                            val prev = lastNotify.get()
                            if (now - prev >= 150_000_000L && lastNotify.compareAndSet(prev, now)) {
                                val elapsedSec = ((now - startNano) / 1_000_000_000.0).coerceAtLeast(0.05)
                                val mbps = (acc * 8.0) / (elapsedSec * 1_000_000.0)
                                val pct = (acc.toFloat() / totalExpected.toFloat()).coerceIn(0f, 1f)
                                onSample(mbps, pct)
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }

        jobs.awaitAll()
        val totalSec = ((System.nanoTime() - startNano) / 1_000_000_000.0).coerceAtLeast(0.05)
        (totalDownloaded.get() * 8.0) / (totalSec * 1_000_000.0)
    }

    private suspend fun measureParallelUploadMbps(
        streams: Int,
        bytesPerStream: Int,
        onSample: (Double, Float) -> Unit
    ): Double = coroutineScope {
        val totalExpected = bytesPerStream.toLong() * streams
        val totalUploaded = AtomicLong(0L)
        val startNano = System.nanoTime()
        val lastNotify = AtomicLong(startNano)
        val chunk = ByteArray(64 * 1024) { 0x5A }

        val jobs = (0 until streams).map {
            async(Dispatchers.IO) {
                val url = URL("https://speed.cloudflare.com/__up")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 15000
                    requestMethod = "POST"
                    doOutput = true
                    setFixedLengthStreamingMode(bytesPerStream)
                    setRequestProperty("Content-Type", "application/octet-stream")
                }
                try {
                    var sent = 0
                    conn.outputStream.use { out: OutputStream ->
                        while (sent < bytesPerStream) {
                            val toWrite = minOf(chunk.size, bytesPerStream - sent)
                            out.write(chunk, 0, toWrite)
                            sent += toWrite
                            val acc = totalUploaded.addAndGet(toWrite.toLong())
                            val now = System.nanoTime()
                            val prev = lastNotify.get()
                            if (now - prev >= 150_000_000L && lastNotify.compareAndSet(prev, now)) {
                                val elapsedSec = ((now - startNano) / 1_000_000_000.0).coerceAtLeast(0.05)
                                val mbps = (acc * 8.0) / (elapsedSec * 1_000_000.0)
                                val pct = (acc.toFloat() / totalExpected.toFloat()).coerceIn(0f, 1f)
                                onSample(mbps, pct)
                            }
                        }
                        out.flush()
                    }
                    conn.responseCode
                } finally {
                    conn.disconnect()
                }
            }
        }

        jobs.awaitAll()
        val totalSec = ((System.nanoTime() - startNano) / 1_000_000_000.0).coerceAtLeast(0.05)
        (totalUploaded.get() * 8.0) / (totalSec * 1_000_000.0)
    }

    private fun friendlyVerdict(downloadMbps: Double, pingMs: Int, jitterMs: Int): Pair<String, String> {
        val stabilityNote = if (jitterMs > 30) {
            " A estabilidade (jitter de ${jitterMs} ms) oscilou um pouco."
        } else {
            " Sinal bem estável (jitter de ${jitterMs} ms)."
        }

        return when {
            downloadMbps >= 100.0 -> "Voando baixo!" to
                "Internet muito rápida! Aguenta 4K, jogos online e chamadas de vídeo com folga.$stabilityNote"
            downloadMbps >= 35.0 -> "Muito boa!" to
                "Ótima para filmes, vídeos, redes sociais e jogos online.$stabilityNote"
            downloadMbps >= 10.0 -> "Boa para o dia a dia" to
                "Dá conta de mensagens, músicas e vídeos em boa qualidade.$stabilityNote"
            else -> "Meio devagar hoje..." to
                if (pingMs > 120) {
                    "O sinal parece distante. Tente se aproximar do roteador Wi-Fi!$stabilityNote"
                } else {
                    "A velocidade está baixinha agora — pode ser oscilação da operadora.$stabilityNote"
                }
        }
    }
}
