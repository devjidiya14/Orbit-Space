package com.example.mycloner

import android.app.Activity
import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.graphics.Typeface
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private val launcher by lazy { getSystemService(LauncherApps::class.java) }
    private val records by lazy { CloneStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            setBackgroundColor(0xFF10101A.toInt())
        }
        page.addView(TextView(this).apply {
            text = "Orbit Space"
            textSize = 28f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
        })
        page.addView(TextView(this).apply {
            text = "Work-profile app manager"
            textSize = 14f
            setTextColor(0xFFB8B8C8.toInt())
            setPadding(0, dp(4), 0, dp(16))
        })
        status = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFFE1DDFE.toInt())
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(0xFF242238.toInt())
        }
        page.addView(status, matchWrap())
        page.addView(Button(this).apply {
            text = "Set up / check Work Profile"
            setOnClickListener { setupProfile() }
        }, matchWrap().apply { topMargin = dp(12) })
        page.addView(TextView(this).apply {
            text = "APPS ON THIS PHONE"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFFAAA5D1.toInt())
            setPadding(0, dp(22), 0, dp(10))
        })
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.addView(ScrollView(this).apply { addView(content) }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        page.addView(TextView(this).apply {
            text = "Android 10 normally permits one managed work profile. Each package can be installed once in that profile."
            textSize = 12f
            setTextColor(0xFF88889A.toInt())
            setPadding(0, dp(12), 0, 0)
        })
        setContentView(page)
    }

    private fun refresh() {
        val work = workUser()
        status.text = if (work == null) {
            "Work profile: not found\nCreate a managed work profile to start."
        } else {
            "Work profile: detected\nNetwork: same device connection by default\nIdentity: Android-managed profile identity"
        }
        content.removeAllViews()
        val apps = try {
            launcher.getActivityList(null, Process.myUserHandle())
                .map { it.applicationInfo }
                .distinctBy { it.packageName }
                .filter { it.packageName != packageName && it.flags and ApplicationInfo.FLAG_SYSTEM == 0 }
                .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
        } catch (e: Exception) {
            status.text = "Unable to read launchable apps: ${e.message ?: "permission or profile error"}"
            emptyList()
        }
        if (apps.isEmpty()) {
            content.addView(message("No launchable user apps were found."))
            return
        }
        apps.forEach { app ->
            val installed = work?.let {
                try { launcher.getActivityList(app.packageName, it).isNotEmpty() }
                catch (_: Exception) { false }
            } ?: false
            if (installed && records.get(app.packageName) == null) {
                records.save(app.packageName, app.loadLabel(packageManager).toString())
            } else if (!installed && records.get(app.packageName) != null) {
                records.remove(app.packageName)
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                setBackgroundColor(0xFF1B1B29.toInt())
            }
            val label = records.get(app.packageName)?.alias ?: app.loadLabel(packageManager).toString()
            row.addView(TextView(this).apply {
                text = label
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(0xFFFFFFFF.toInt())
            })
            row.addView(TextView(this).apply {
                text = if (installed) "Installed in Orbit Space work profile" else "Not cloned yet"
                textSize = 12f
                setTextColor(if (installed) 0xFF9BE3B0.toInt() else 0xFFB8B8C8.toInt())
                setPadding(0, dp(3), 0, dp(8))
            })
            row.addView(Button(this).apply {
                text = if (installed) "Manage clone" else "Create clone"
                setOnClickListener {
                    val profile = workUser()
                    if (profile == null) setupProfile()
                    else if (installed) showCloneOptions(app, profile)
                    else sendToBridge(
                        Intent(ACTION_INSTALL)
                            .putExtra(EXTRA_PACKAGE, app.packageName)
                            .putExtra(EXTRA_APK_PATHS, arrayOf(app.sourceDir) + (app.splitSourceDirs ?: emptyArray()))
                    )
                }
            })
            content.addView(row, matchWrap().apply { bottomMargin = dp(8) })
        }
    }

    private fun showCloneOptions(app: ApplicationInfo, work: UserHandle) {
        val alias = records.get(app.packageName)?.alias ?: app.loadLabel(packageManager).toString()
        AlertDialog.Builder(this)
            .setTitle(alias)
            .setItems(arrayOf("Open clone", "Rename Orbit label", "Remove clone")) { _, choice ->
                when (choice) {
                    0 -> openClone(app.packageName, work)
                    1 -> renameClone(app, alias)
                    2 -> confirmRemove(app.packageName, alias)
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun openClone(packageName: String, work: UserHandle) {
        try {
            val activity = launcher.getActivityList(packageName, work).firstOrNull()
            if (activity == null) toast("Clone launcher activity not found.")
            else launcher.startMainActivity(activity.componentName, work, null, null)
        } catch (e: Exception) {
            toast("Unable to open clone: ${e.message ?: "unknown error"}")
        }
    }

    private fun renameClone(app: ApplicationInfo, oldAlias: String) {
        val input = EditText(this).apply {
            setText(oldAlias)
            setSelection(text.length)
            hint = "Clone display label"
        }
        AlertDialog.Builder(this)
            .setTitle("Rename Orbit label")
            .setMessage("This changes the name shown inside Orbit Space only. It does not change the app's Android device identity.")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val value = input.text.toString().trim()
                if (value.isBlank()) toast("Name cannot be empty.")
                else { records.save(app.packageName, value); refresh() }
            }
            .show()
    }

    private fun confirmRemove(packageName: String, alias: String) {
        AlertDialog.Builder(this)
            .setTitle("Remove $alias?")
            .setMessage("The copy inside the Orbit Space work profile and its work-profile app data will be removed. The personal-profile original stays installed.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Remove") { _, _ ->
                sendToBridge(Intent(ACTION_REMOVE).putExtra(EXTRA_PACKAGE, packageName))
            }
            .show()
    }

    private fun sendToBridge(intent: Intent) {
        try { startActivity(intent.setPackage(packageName).addCategory(Intent.CATEGORY_DEFAULT)) }
        catch (e: Exception) {
            toast("Orbit Space bridge was not found in the work profile. Open Settings > Work profile, make sure it is ON, then reopen Orbit Space and run Set up / Check Work Profile. Details: ${e.message ?: "unknown error"}")
        }
    }

    private fun workUser(): UserHandle? = try {
        getSystemService(UserManager::class.java).userProfiles
            .firstOrNull { it != Process.myUserHandle() }
    } catch (_: Exception) { null }

    private fun setupProfile() {
        val dpm = getSystemService(DevicePolicyManager::class.java)
        val action = DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE
        if (!dpm.isProvisioningAllowed(action)) {
            toast("Android does not currently allow managed-profile provisioning. Check whether a work profile already exists.")
            return
        }
        try {
            startActivity(Intent(action).putExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                ComponentName(this, AdminReceiver::class.java)
            ))
        } catch (e: Exception) {
            toast("Cannot start work-profile setup: ${e.message ?: "unknown error"}")
        }
    }

    private fun message(value: String) = TextView(this).apply {
        text = value
        textSize = 14f
        setTextColor(0xFFB8B8C8.toInt())
        setPadding(dp(8), dp(16), dp(8), dp(16))
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    )
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_LONG).show()

    companion object {
        const val ACTION_INSTALL = "com.example.mycloner.CLONE"
        const val ACTION_REMOVE = "com.example.mycloner.REMOVE"
        const val EXTRA_PACKAGE = "pkg"
        const val EXTRA_APK_PATHS = "apk_paths"
    }
}
