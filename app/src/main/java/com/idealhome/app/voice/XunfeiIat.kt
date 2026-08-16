package com.idealhome.app.voice

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * 讯飞语音听写（原生层）：AudioRecord 采 16kHz PCM → OkHttp WebSocket 流式上传 iat API
 * 识别结果带标点（ptt=1），60s 上限（讯飞限制），凭证内置。
 */
class XunfeiIat(
    private val appId: String,
    private val apiKey: String,
    private val apiSecret: String
) {
    companion object {
        private const val HOST = "iat-api.xfyun.cn"
        private const val PATH = "/v2/iat"
        private const val SAMPLE_RATE = 16000
    }

    /** 识别中（增量，实时回灌输入框） */
    var onPartial: ((String) -> Unit)? = null
    /** 最终结果（带标点） */
    var onResult: ((String) -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    private val client = OkHttpClient()
    private var ws: WebSocket? = null
    private var audioRecord: AudioRecord? = null
    @Volatile private var recording = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val fullText = StringBuilder()
    private var watchdog: kotlinx.coroutines.Job? = null
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    fun start() {
        if (ws != null) return
        fullText.setLength(0)
        // 讯飞 iat 单次上限 60s：超时自动结束
        watchdog?.cancel()
        watchdog = scope.launch { delay(60_000); stop() }
        scope.launch {
            try {
                val req = Request.Builder().url(buildAuthUrl()).build()
                ws = client.newWebSocket(req, object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) = startAudio()
                    override fun onMessage(webSocket: WebSocket, text: String) = handleMessage(text)
                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        mainHandler.post { onError?.invoke(t.message ?: "连接失败") }
                        stopInternal()
                    }
                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = stopInternal()
                })
            } catch (e: Exception) {
                mainHandler.post { onError?.invoke(e.message ?: "鉴权失败") }
            }
        }
    }

    fun stop() {
        // 立即停采（音频循环退出），发结束帧后延迟关连接：给服务器回最终结果的时间
        recording = false
        sendEnd()
        scope.launch {
            delay(800)
            ws?.close(1000, "done")
            stopInternal()
        }
    }

    private fun startAudio() {
        try {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            val bufSize = maxOf(minBuf, SAMPLE_RATE * 2)
            val rec = AudioRecord(
                MediaRecorder.AudioSource.MIC, SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufSize
            )
            audioRecord = rec
            rec.startRecording()
            recording = true

            scope.launch {
                val shorts = ShortArray(640) // 1280B ≈ 40ms
                var first = true
                while (recording && isActive) {
                    val n = rec.read(shorts, 0, shorts.size)
                    if (n <= 0) continue
                    val pcm = ByteArray(n * 2)
                    ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(shorts, 0, n)
                    val b64 = Base64.encodeToString(pcm, Base64.NO_WRAP)
                    try {
                        val data = JSONObject()
                            .put("status", if (first) 0 else 1)
                            .put("format", "audio/L16;rate=16000")
                            .put("encoding", "raw")
                            .put("audio", b64)
                        val frame = JSONObject()
                        if (first) {
                            frame.put("common", JSONObject().put("app_id", appId))
                            frame.put(
                                "business", JSONObject()
                                    .put("language", "zh_cn").put("domain", "iat")
                                    .put("accent", "mandarin").put("vad_eos", 10000).put("ptt", 1)
                            )
                            first = false
                        }
                        frame.put("data", data)
                        ws?.send(frame.toString())
                    } catch (_: Exception) {}
                    delay(40)
                }
                sendEnd()
            }
        } catch (e: Exception) {
            onError?.invoke("录音失败：${e.message}")
            stopInternal()
        }
    }

    private fun handleMessage(text: String) {
        try {
            val json = JSONObject(text)
            if (json.optInt("code", 0) != 0) {
                onError?.invoke("讯飞：${json.optString("message")}")
                stopInternal()
                return
            }
            val data = json.optJSONObject("data") ?: return
            val result = data.optJSONObject("result")
            if (result != null) {
                val wsArr = result.optJSONArray("ws")
                if (wsArr != null) {
                    val sb = StringBuilder()
                    for (i in 0 until wsArr.length()) {
                        val w = wsArr.getJSONObject(i)
                        val cw = w.optJSONArray("cw") ?: continue
                        for (j in 0 until cw.length()) sb.append(cw.getJSONObject(j).optString("w"))
                    }
                    fullText.append(sb)
                    mainHandler.post { onPartial?.invoke(fullText.toString()) }
                }
                if (data.optInt("status", 0) == 2) {
                    mainHandler.post { onResult?.invoke(fullText.toString()) }
                    stopInternal()
                }
            }
        } catch (_: Exception) {}
    }

    private fun sendEnd() {
        try {
            val data = JSONObject()
                .put("status", 2).put("format", "audio/L16;rate=16000")
                .put("encoding", "raw").put("audio", "")
            ws?.send(JSONObject().put("data", data).toString())
        } catch (_: Exception) {}
    }

    private fun stopInternal() {
        recording = false
        watchdog?.cancel()
        watchdog = null
        try { audioRecord?.stop() } catch (_: Exception) {}
        try { audioRecord?.release() } catch (_: Exception) {}
        audioRecord = null
        ws = null
    }

    private fun buildAuthUrl(): String {
        val sdf = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("GMT")
        val date = sdf.format(Date())
        val signOrigin = "host: $HOST\ndate: $date\nGET $PATH HTTP/1.1"
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(apiSecret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val signature = Base64.encodeToString(mac.doFinal(signOrigin.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        val authOrigin = "api_key=\"$apiKey\", algorithm=\"hmac-sha256\", headers=\"host date request-line\", signature=\"$signature\""
        val authorization = Base64.encodeToString(authOrigin.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return "wss://$HOST$PATH?authorization=${URLEncoder.encode(authorization, "UTF-8")}" +
                "&date=${URLEncoder.encode(date, "UTF-8")}&host=$HOST"
    }

    fun release() {
        sendEnd()
        stopInternal()
        scope.cancel()
    }
}
