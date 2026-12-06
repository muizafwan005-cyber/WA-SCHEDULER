package com.wascheduler.app

import android.app.AlarmManager
import android.app.AppOpsManager
import android.content.Intent
import android.net.Uri
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

object Perms {
    fun accessibilityOn(c: Context): Boolean {
        val cn = ComponentName(c, WaAccessibilityService::class.java)
        val enabled = Settings.Secure.getString(
            c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any {
            it.equals(cn.flattenToString(), true) || it.equals(cn.flattenToShortString(), true)
        }
    }

    fun overlay(c: Context) = Settings.canDrawOverlays(c)

    fun exactAlarm(c: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
    }

    fun batteryOk(c: Context): Boolean =
        (c.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .isIgnoringBatteryOptimizations(c.packageName)

    // ---------- Xiaomi / MIUI: "Tampilkan jendela pop-up saat berjalan di latar belakang" ----------
    private const val PREFS = "wa_scheduler"
    private const val KEY_MIUI_POPUP_OPENED = "miui_popup_opened"
    private const val MIUI_OP_BACKGROUND_START = 10021

    fun isMiui(): Boolean {
        val m = Build.MANUFACTURER.lowercase()
        return m.contains("xiaomi") || m.contains("redmi") || m.contains("poco")
    }

    /**
     * true/false jika status izin bisa dibaca dari sistem, null jika tidak bisa dibaca.
     * (Izin ini khusus MIUI, tidak ada API resmi, jadi dibaca lewat AppOps secara refleksi.)
     */
    private fun miuiPopupOp(c: Context): Boolean? = try {
        val ops = c.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val m = AppOpsManager::class.java.getMethod(
            "checkOpNoThrow", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, String::class.java
        )
        val mode = m.invoke(ops, MIUI_OP_BACKGROUND_START, android.os.Process.myUid(), c.packageName) as Int
        mode == AppOpsManager.MODE_ALLOWED
    } catch (_: Throwable) {
        null
    }

    /** Selalu true di HP non-Xiaomi. Di Xiaomi: dari status sistem, atau (jika tak terbaca) dari penanda "sudah dibuka". */
    fun miuiPopupOk(c: Context): Boolean {
        if (!isMiui()) return true
        miuiPopupOp(c)?.let { return it }
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_MIUI_POPUP_OPENED, false)
    }

    /** Buka halaman izin aplikasi di MIUI (cari "Tampilkan jendela pop-up saat berjalan di latar belakang"). */
    fun openMiuiPopupSettings(c: Context) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_MIUI_POPUP_OPENED, true).apply()
        val candidates = listOf(
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                putExtra("extra_pkgname", c.packageName)
            },
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.AppPermissionsEditorActivity")
                putExtra("extra_pkgname", c.packageName)
            },
            Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}"))
        )
        for (i in candidates) {
            try {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                c.startActivity(i)
                return
            } catch (_: Throwable) {
            }
        }
    }
}
