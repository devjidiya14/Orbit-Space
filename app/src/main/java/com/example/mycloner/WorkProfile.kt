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
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import java.io.File

private const val INSTALL_STATUS = "com.example.mycloner.INSTALL_STATUS"
private const val REMOVE_STATUS = "com.example.mycloner.REMOVE_STATUS"

class AdminReceiver : DeviceAdminReceiver() {
    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        val admin = ComponentName(context, AdminReceiver::class.java)
        val pm = context.packageManager
        dpm.setProfileName(admin, "Orbit Space")
        pm.setComponentEnabledSetting(
            ComponentName(context, BridgeActivity::class.java),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        val filter = IntentFilter().apply {
            addAction(MainActivity.ACTION_INSTALL)
            addAction(MainActivity.ACTION_REMOVE)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
        dpm.addCrossProfileIntentFilter(
            admin, filter, DevicePolicyManager.FLAG_PARENT_CAN_ACCESS_MANAGED
        )
        dpm.setProfileEnabled(admin)
    }
}

/** Installs APK splits into the managed profile through Android's package installer. */
class BridgeActivity : Activity() {
    private var receiverRegistered = false
    private val resultReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                @Suppress("DEPRECATION")
                val confirmation = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirmation != null) {
                    startActivity(confirmation)
                    return
                }
            }
            val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
            val message = when (status) {
                PackageInstaller.STATUS_SUCCESS -> "Clone operation completed."
                else -> "Package installer failed: ${detail ?: "status $status"}"
            }
            finishWith(message)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val targetPackage = intent.getStringExtra(MainActivity.EXTRA_PACKAGE)
        if (targetPackage.isNullOrBlank() ||
            !targetPackage.matches(Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))) {
            finishWith("Invalid package name.")
            return
        }
        when (intent.action) {
            MainActivity.ACTION_INSTALL -> installPackage(targetPackage)
            MainActivity.ACTION_REMOVE -> removePackage(targetPackage)
            else -> finishWith("Unknown operation.")
        }
    }

    private fun installPackage(targetPackage: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            finishWith("Managed-profile installExistingPackage requires Android 9 or newer.")
            return
        }
        try {
            val dpm = getSystemService(DevicePolicyManager::class.java)
            val admin = ComponentName(this, AdminReceiver::class.java)
            val installed = dpm.installExistingPackage(admin, targetPackage)
            if (installed) finishWith("Clone installed in the work profile.")
            else finishWith("Android could not install this package in the work profile. This package may not be available for this Android user or may be restricted by the device.")
        } catch (e: Exception) {
            finishWith("Work-profile install failed: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun removePackage(targetPackage: String) {
        try {
            registerResultReceiver(REMOVE_STATUS)
            packageManager.packageInstaller.uninstall(targetPackage, callback(REMOVE_STATUS, targetPackage))
        } catch (e: Exception) {
            finishWith("Remove failed: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun callback(action: String, targetPackage: String) = PendingIntent.getBroadcast(
        this,
        31 * action.hashCode() + targetPackage.hashCode(),
        Intent(action).setPackage(packageName),
        PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
    ).intentSender

    private fun registerResultReceiver(action: String) {
        if (receiverRegistered) return
        val filter = IntentFilter(action)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(resultReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else {
            @Suppress("DEPRECATION")
            registerReceiver(resultReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun finishWith(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        finish()
    }

    override fun onDestroy() {
        if (receiverRegistered) unregisterReceiver(resultReceiver)
        super.onDestroy()
    }
}
