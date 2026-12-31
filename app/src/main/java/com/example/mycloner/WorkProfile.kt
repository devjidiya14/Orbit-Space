package com.example.mycloner

import android.app.Activity
import android.app.PendingIntent
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.UserManager
import android.widget.Toast
import java.io.File

private const val STATUS = "com.example.mycloner.STATUS"

/** Work profile banne par uski setting karta hai. */
class AdminReceiver : DeviceAdminReceiver() {
    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        val admin = ComponentName(context, AdminReceiver::class.java)
        val pm = context.packageManager

        dpm.setProfileName(admin, "Orbit Space")
        dpm.clearUserRestriction(admin, UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES)
        pm.setComponentEnabledSetting(
            ComponentName(context, BridgeActivity::class.java),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP
        )
        val filter = IntentFilter("com.example.mycloner.CLONE").apply {
            addAction("com.example.mycloner.REMOVE")
            addCategory(Intent.CATEGORY_DEFAULT)
        }
        dpm.addCrossProfileIntentFilter(admin, filter, DevicePolicyManager.FLAG_PARENT_CAN_ACCESS_MANAGED)
        pm.setComponentEnabledSetting(
            ComponentName(context, MainActivity::class.java),
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP
        )
        dpm.setProfileEnabled(admin)
    }
}

/** Work profile ke andar install / uninstall karta hai. */
class BridgeActivity : Activity() {
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    @Suppress("DEPRECATION")
                    val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                    if (confirm != null) startActivity(confirm)
                }
                PackageInstaller.STATUS_SUCCESS -> done("Ho gaya")
                else -> done("Fail: " + intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, IntentFilter(STATUS), Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, IntentFilter(STATUS))
        }

        val pkg = intent.getStringExtra("pkg") ?: return finish()
        when (intent.action) {
            "com.example.mycloner.CLONE" -> {
                val apks = intent.getStringArrayExtra("apks") ?: return finish()
                if (apks.any { !File(it).canonicalPath.startsWith("/data/app/") }) return finish()
                Thread {
                    try {
                        install(pkg, apks)
                    } catch (e: Exception) {
                        runOnUiThread { done("Fail: ${e.message}") }
                    }
                }.start()
            }
            "com.example.mycloner.REMOVE" -> packageManager.packageInstaller.uninstall(pkg, callback())
            else -> finish()
        }
    }

    private fun install(pkg: String, apks: Array<String>) {
        val installer = packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(pkg)
        installer.openSession(installer.createSession(params)).use { session ->
            apks.forEachIndexed { i, path ->
                val file = File(path)
                session.openWrite("part$i.apk", 0, file.length()).use { out ->
                    file.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
            }
            session.commit(callback())
        }
    }

    private fun callback() = PendingIntent.getBroadcast(
        this, 0, Intent(STATUS).setPackage(packageName),
        PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
    ).intentSender

    private fun done(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
        finish()
    }

    override fun onDestroy() {
        unregisterReceiver(receiver)
        super.onDestroy()
    }
}
