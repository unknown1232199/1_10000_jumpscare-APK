package com.unknown.foxyiswatching

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.unknown.foxyiswatching.service.FoxyService

class MainActivity : Activity() {
    private lateinit var chanceInput: EditText
    private lateinit var volumeLabel: TextView
    private var volume = 0.65f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF101014.toInt()
        window.navigationBarColor = 0xFF101014.toInt()
        window.decorView.setBackgroundColor(0xFF101014.toInt())
        val prefs = getSharedPreferences("foxy_settings", MODE_PRIVATE)
        volume = prefs.getFloat("volume", 0.65f)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 36, 24, 24)
        }
        root.addView(TextView(this).apply {
            text = "FOXY IS WATCHING"; textSize = 27f
            setTextColor(0xFFFF3333.toInt()); gravity = Gravity.CENTER
        }, matchWidth())
        root.addView(TextView(this).apply {
            text = "No sabés cuándo va a aparecer."; textSize = 15f
            setTextColor(0xFFCCCCCC.toInt()); gravity = Gravity.CENTER
            setPadding(0, 12, 0, 28)
        }, matchWidth())
        root.addView(TextView(this).apply {
            text = "Probabilidad por segundo (ej. 1/10000)"
            setTextColor(0xFFFFFFFF.toInt()); textSize = 14f
        }, matchWidth())
        chanceInput = EditText(this).apply {
            setSingleLine(true); setText(prefs.getString("chance", "1/10000"))
            setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFF888888.toInt())
            setHint("1/10000"); setBackgroundColor(0xFF24242B.toInt())
            setPadding(14, 10, 14, 10)
        }
        root.addView(chanceInput, matchWidth().apply { topMargin = 8; bottomMargin = 22 })
        volumeLabel = TextView(this).apply { setTextColor(0xFFFFFFFF.toInt()); textSize = 14f }
        root.addView(volumeLabel, matchWidth())
        root.addView(SeekBar(this).apply {
            max = 100; progress = (volume * 100).toInt()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    volume = progress / 100f
                    volumeLabel.text = "Volumen del jumpscare: ${(volume * 100).toInt()}%"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }, matchWidth())
        volumeLabel.text = "Volumen del jumpscare: ${(volume * 100).toInt()}%"
        root.addView(Button(this).apply {
            text = "PERMITIR APARICIONES SOBRE OTRAS APPS"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")))
                }
            }
        }, matchWidth().apply { topMargin = 24 })
        root.addView(Button(this).apply {
            text = "GUARDAR Y ACTIVAR FOXY"
            setOnClickListener { saveAndStart() }
        }, matchWidth().apply { topMargin = 12 })
        root.addView(Button(this).apply {
            text = "QUITAR RESTRICCIÓN DE BATERÍA"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val power = getSystemService(POWER_SERVICE) as android.os.PowerManager
                    if (!power.isIgnoringBatteryOptimizations(packageName)) {
                        try {
                            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:$packageName")))
                        } catch (_: Exception) {
                            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }
                    }
                }
            }
        }, matchWidth().apply { topMargin = 12 })
        root.addView(Button(this).apply {
            text = "PROBAR JUMPSCARE"
            setOnClickListener { if (saveSettings()) startFoxyService(FoxyService.ACTION_TEST) }
        }, matchWidth().apply { topMargin = 8 })
        root.addView(TextView(this).apply {
            text = "Foxy usa un servicio en primer plano. Quitá la optimización de batería para reducir cierres en segundo plano. Android todavía puede detenerlo si forzás la detención o necesita recuperar memoria."
            setTextColor(0xFF999999.toInt()); textSize = 12f
            setPadding(0, 28, 0, 0)
        }, matchWidth())
        setContentView(root)
        requestNotificationPermission()
        if (Settings.canDrawOverlays(this)) startFoxyService()
    }

    override fun onResume() {
        super.onResume()
        if (Settings.canDrawOverlays(this)) startFoxyService()
    }

    private fun saveAndStart() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        if (saveSettings()) startFoxyService()
    }

    private fun saveSettings(): Boolean {
        val chance = chanceInput.text.toString().trim()
        if (!ChanceParser.isValid(chance)) {
            chanceInput.error = "Usá una fracción como 1/10000 o un decimal entre 0 y 1"
            return false
        }
        getSharedPreferences("foxy_settings", MODE_PRIVATE).edit()
            .putString("chance", chance).putFloat("volume", volume).apply()
        return true
    }

    private fun startFoxyService(action: String? = null) {
        val intent = Intent(this, FoxyService::class.java).apply { this.action = action }
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )
}
