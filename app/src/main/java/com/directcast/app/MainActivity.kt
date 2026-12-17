package com.directcast.app

import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private var hotspotReservation: WifiManager.LocalOnlyHotspotReservation? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val tvLog = findViewById<TextView>(R.id.tvLog)
        val btnStartHotspot = findViewById<Button>(R.id.btnStartHotspot)
        val btnStartCast = findViewById<Button>(R.id.btnStartCast)

        btnStartHotspot.setOnClickListener {
            startLocalHotspot(tvStatus, tvLog)
        }

        btnStartCast.setOnClickListener {
            val serviceIntent = Intent(this, CastEngineService::class.java)
            ContextCompat.startForegroundService(this, serviceIntent)
            tvStatus.text = "Служба трансляции запущена"
            tvLog.append("\nПорт потока: ${CastConfig.STREAM_PORT}")
        }
    }

    private fun startLocalHotspot(tvStatus: TextView, tvLog: TextView) {
        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (wifiManager == null) {
            tvStatus.text = "Wi-Fi недоступен"
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                wifiManager.startLocalOnlyHotspot(object : WifiManager.LocalOnlyHotspotCallback() {
                    override fun onStarted(reservation: WifiManager.LocalOnlyHotspotReservation) {
                        hotspotReservation = reservation
                        val ssid = reservation.wifiConfiguration?.SSID ?: "LocalHotspot"
                        val pass = reservation.wifiConfiguration?.preSharedKey ?: "см. настройки"
                        tvStatus.text = "Точка доступа активна"
                        tvLog.text = "SSID: $ssid\nПароль: $pass\nПорт: ${CastConfig.STREAM_PORT}"
                    }

                    override fun onFailed(reason: Int) {
                        tvStatus.text = "Ошибка запуска точки доступа (код $reason)"
                    }
                }, null)
            } catch (e: SecurityException) {
                tvStatus.text = "Не выданы разрешения для точки доступа"
                tvLog.text = e.message ?: "SecurityException"
            }
        } else {
            tvStatus.text = "Требуется Android 8.0+"
        }
    }

    override fun onDestroy() {
        hotspotReservation?.close()
        super.onDestroy()
    }
}
