package com.example.mycloner

import android.app.Activity
import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var list: ListView
    private val launcher by lazy { getSystemService(LauncherApps::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        list = ListView(this).apply { fitsSystemWindows = true }
        setContentView(list)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private val cloneNames by lazy { getSharedPreferences("clone_names", MODE_PRIVATE) }

    private fun nameOf(app: ApplicationInfo): String =
        cloneNames.getString(app.packageName, null) ?: app.loadLabel(packageManager).toString()

    private fun rename(app: ApplicationInfo) {
        val input = EditText(this).apply { setText(nameOf(app)) }
        AlertDialog.Builder(this)
            .setTitle("Clone ka naam")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString().trim()
                cloneNames.edit().apply {
                    if (name.isEmpty()) remove(app.packageName) else putString(app.packageName, name)
                }.apply()
                refresh()
            }
            .show()
    }

    private fun workUser(): UserHandle? =
        getSystemService(UserManager::class.java).userProfiles.firstOrNull { it != Process.myUserHandle() }

    private fun refresh() {
        val work = workUser()
        val apps = launcher.getActivityList(null, Process.myUserHandle())
            .map { it.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != packageName && it.flags and ApplicationInfo.FLAG_SYSTEM == 0 }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }

        val cloned = apps.map { work != null && launcher.getActivityList(it.packageName, work).isNotEmpty() }
        val names = apps.mapIndexed { i, a ->
            if (cloned[i]) nameOf(a) + "  ✓ cloned" else a.loadLabel(packageManager).toString()
        }
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, names)
        list.setOnItemClickListener { _, _, i, _ ->
            when {
                work == null -> setupProfile()
                cloned[i] -> options(apps[i], work)
                else -> send(
                    Intent("com.example.mycloner.CLONE")
                        .putExtra("pkg", apps[i].packageName)
                        .putExtra("apks", arrayOf(apps[i].sourceDir) + (apps[i].splitSourceDirs ?: emptyArray()))
                )
            }
        }
    }

    private fun options(app: ApplicationInfo, work: UserHandle) {
        AlertDialog.Builder(this)
            .setTitle(nameOf(app))
            .setNeutralButton("Rename") { _, _ -> rename(app) }
            .setPositiveButton("Open") { _, _ ->
                launcher.getActivityList(app.packageName, work).firstOrNull()?.let {
                    launcher.startMainActivity(it.componentName, work, null, null)
                }
            }
            .setNegativeButton("Remove") { _, _ ->
                send(Intent("com.example.mycloner.REMOVE").putExtra("pkg", app.packageName))
            }
            .show()
    }

    private fun send(intent: Intent) {
        try {
            startActivity(intent.addCategory(Intent.CATEGORY_DEFAULT))
        } catch (e: Exception) {
            toast("Work profile band hai ya ready nahi hai")
        }
    }

    private fun setupProfile() {
        val dpm = getSystemService(DevicePolicyManager::class.java)
        val action = DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE
        if (!dpm.isProvisioningAllowed(action)) {
            toast("Is phone par naya work profile nahi ban sakta")
            return
        }
        startActivity(
            Intent(action).putExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                ComponentName(this, AdminReceiver::class.java)
            )
        )
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
}
