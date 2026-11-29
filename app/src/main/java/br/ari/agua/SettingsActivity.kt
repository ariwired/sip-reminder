package br.ari.agua

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.TextView

/**
 * Ajustes de configuração inicial: cálculo da meta, liberação da otimização de
 * bateria, teste da notificação (necessário para o app aparecer no Mi Fitness)
 * e atalho para as configurações do app no Android.
 */
class SettingsActivity : Activity() {

    private lateinit var tvBattery: TextView
    private lateinit var btnBattery: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        Ui.applyInsets(findViewById(R.id.root))
        Ui.setupHeader(this, getString(R.string.settings))

        tvBattery = findViewById(R.id.tvBattery)
        btnBattery = findViewById(R.id.btnBattery)

        findViewById<Button>(R.id.btnCalc).setOnClickListener {
            startActivity(Intent(this, GoalActivity::class.java))
        }
        btnBattery.setOnClickListener { requestBatteryExemption() }
        findViewById<Button>(R.id.btnTest).setOnClickListener { testNotification() }
        findViewById<Button>(R.id.btnAppSettings).setOnClickListener { openAppSettings() }

        val version = packageManager.getPackageInfo(packageName, 0).versionName
        findViewById<TextView>(R.id.tvVersion).text = "${getString(R.string.app_name)} $version"
    }

    override fun onResume() {
        super.onResume()
        refreshBattery()
    }

    private fun refreshBattery() {
        if (isIgnoringBattery(this)) {
            tvBattery.text = "Liberado ✓ O Android não vai atrasar os lembretes por economia de bateria."
            btnBattery.visibility = View.GONE
        } else {
            tvBattery.text = "Otimização ativa: o Android pode atrasar ou cortar os lembretes."
            btnBattery.visibility = View.VISIBLE
        }
    }

    private fun requestBatteryExemption() {
        try {
            startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
            )
        } catch (e: ActivityNotFoundException) {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (e2: ActivityNotFoundException) {
                Ui.toast(this, "Abra Configurações > Bateria e libere o app manualmente")
            }
        }
    }

    private fun openAppSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        } catch (e: ActivityNotFoundException) {
            Ui.toast(this, "Abra Configurações > Apps manualmente")
        }
    }

    private fun testNotification() {
        if (!Notifications.canPost(this)) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
            return
        }
        Notifications.showReminder(this)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_NOTIF) return
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Notifications.showReminder(this)
        } else {
            Ui.toast(this, "Sem permissão de notificação. Ative em Configurações > Apps.")
        }
    }

    companion object {
        private const val REQ_NOTIF = 20

        fun isIgnoringBattery(context: Context): Boolean =
            context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    }
}
