package com.mont01.app

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.content.Intent
import android.widget.*
import java.io.OutputStream
import java.util.Locale
import java.util.UUID

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val hc05Uuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var socket: BluetoothSocket? = null
    private var output: OutputStream? = null
    private var tts: TextToSpeech? = null
    private lateinit var status: TextView
    private lateinit var command: EditText
    private val speechRequest = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
            setBackgroundColor(0xFFF8FAFC.toInt())
        }
        fun button(label: String, action: () -> Unit) =
            Button(this).apply { text = label; setOnClickListener { action() } }

        val title = TextView(this).apply {
            text = "mont01"
            textSize = 30f
            setTextColor(0xFF0F172A.toInt())
        }
        status = TextView(this).apply {
            text = "Bluetooth: bağlı değil"
            textSize = 16f
            setPadding(0, 18, 0, 18)
            setTextColor(0xFF475569.toInt())
        }
        command = EditText(this).apply {
            hint = "Örn. 13. pini yak"
            textSize = 16f
        }

        layout.addView(title)
        layout.addView(TextView(this).apply {
            text = "Sesli Arduino kontrolü"
            textSize = 16f
            setTextColor(0xFF64748B.toInt())
        })
        layout.addView(status)
        layout.addView(button("HC-05'e bağlan", ::connectToPairedHC05))
        layout.addView(command)
        layout.addView(button("Komutu gönder", ::handleTypedCommand))
        layout.addView(button("Konuş", ::startSpeech))
        layout.addView(button("Pin 13 AÇ", { sendSerial("PIN13_ON"); speak("On üçüncü pin açıldı") }))
        layout.addView(button("Pin 13 KAPAT", { sendSerial("PIN13_OFF"); speak("On üçüncü pin kapatıldı") }))
        layout.addView(TextView(this).apply {
            text = "\nNot: İlk sürüm Bluetooth ve temel sesli komut testidir. ChatGPT API bağlantısı sonraki aşamada güvenli bir sunucu üzerinden eklenecek."
            textSize = 13f
            setTextColor(0xFF64748B.toInt())
        })
        setContentView(layout)

        requestNeededPermissions()
    }

    private fun requestNeededPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.RECORD_AUDIO)
        }
        if (permissions.isNotEmpty()) requestPermissions(permissions.toTypedArray(), 7)
    }

    private fun connectToPairedHC05() {
        try {
            val adapter = BluetoothAdapter.getDefaultAdapter()
            if (adapter == null) { status.text = "Bu telefonda Bluetooth yok"; return }
            if (Build.VERSION.SDK_INT >= 31 &&
                checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                status.text = "Bluetooth izni gerekli"; requestNeededPermissions(); return
            }
            val device = adapter.bondedDevices.firstOrNull {
                it.name?.contains("HC-05", true) == true
            }
            if (device == null) {
                status.text = "HC-05 eşleştirilmemiş. Önce Android Bluetooth ayarlarından eşleştir."
                return
            }
            Thread {
                try {
                    val s = device.createRfcommSocketToServiceRecord(hc05Uuid)
                    adapter.cancelDiscovery()
                    s.connect()
                    socket = s
                    output = s.outputStream
                    runOnUiThread { status.text = "Bluetooth: HC-05 bağlı" ; speak("Bluetooth bağlantısı kuruldu") }
                } catch (e: Exception) {
                    runOnUiThread { status.text = "Bağlantı hatası: ${e.message}" }
                }
            }.start()
        } catch (e: SecurityException) {
            status.text = "Bluetooth izni verilmedi"
        }
    }

    private fun sendSerial(message: String) {
        try {
            val stream = output
            if (stream == null) { status.text = "Önce HC-05'e bağlan"; return }
            Thread { try {
                stream.write((message + "\n").toByteArray())
                stream.flush()
            } catch (e: Exception) {
                runOnUiThread { status.text = "Gönderme hatası: ${e.message}" }
            } }.start()
        } catch (e: Exception) { status.text = "Gönderilemedi: ${e.message}" }
    }

    private fun handleTypedCommand() {
        val text = command.text.toString().lowercase(Locale("tr", "TR"))
        handleCommandText(text)
    }

    private fun startSpeech() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "mont01'e komut ver")
        }
        try { startActivityForResult(intent, speechRequest) }
        catch (_: Exception) { status.text = "Bu cihazda konuşma tanıma kullanılamıyor" }
    }

    @Deprecated("Legacy speech result callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == speechRequest && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
            command.setText(spoken)
            handleCommandText(spoken.lowercase(Locale("tr", "TR")))
        }
    }

    private fun handleCommandText(text: String) {
        when {
            text.contains("13") && (text.contains("yak") || text.contains("aç")) -> {
                sendSerial("PIN13_ON"); speak("On üçüncü pini açıyorum")
            }
            text.contains("13") && (text.contains("kapat") || text.contains("söndür")) -> {
                sendSerial("PIN13_OFF"); speak("On üçüncü pini kapatıyorum")
            }
            else -> speak("Bu komut ilk sürümde tanımlı değil")
        }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mont01")
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) tts?.language = Locale("tr", "TR")
    }

    override fun onDestroy() {
        try { socket?.close() } catch (_: Exception) {}
        tts?.shutdown()
        super.onDestroy()
    }
}
