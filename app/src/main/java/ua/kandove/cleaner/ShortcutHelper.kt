package ua.kandove.cleaner

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

object ShortcutHelper {

    private const val SHORTCUT_ID_CLEAR = "kandove_clear_all_tasks"
    private const val SHORTCUT_ID_LOCK = "kandove_lock_screen"
    private const val SHORTCUT_ID_SHUTDOWN = "kandove_shutdown_phone"

    fun buildClearShortcut(context: Context): ShortcutInfoCompat {
        val label = context.getString(R.string.shortcut_label)
        val intent = Intent(context, ClearActionActivity::class.java).apply {
            action = ClearActionActivity.ACTION_CLEAR_ALL
        }
        return ShortcutInfoCompat.Builder(context, SHORTCUT_ID_CLEAR)
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_clear_all))
            .setIntent(intent)
            .build()
    }

    fun buildLockShortcut(context: Context): ShortcutInfoCompat {
        val label = context.getString(R.string.lock_shortcut_label)
        val intent = Intent(context, ClearActionActivity::class.java).apply {
            action = ClearActionActivity.ACTION_LOCK_SCREEN
        }
        return ShortcutInfoCompat.Builder(context, SHORTCUT_ID_LOCK)
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_lock_screen))
            .setIntent(intent)
            .build()
    }

    fun buildShutdownShortcut(context: Context): ShortcutInfoCompat {
        val label = context.getString(R.string.shutdown_shortcut_label)
        val intent = Intent(context, ClearActionActivity::class.java).apply {
            action = ClearActionActivity.ACTION_POWER_OFF
        }
        return ShortcutInfoCompat.Builder(context, SHORTCUT_ID_SHUTDOWN)
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_power_off))
            .setIntent(intent)
            .build()
    }

    fun pinClearShortcut(context: Context) {
        requestPin(context, buildClearShortcut(context), context.getString(R.string.shortcut_label))
    }

    fun pinLockShortcut(context: Context) {
        requestPin(context, buildLockShortcut(context), context.getString(R.string.lock_shortcut_label))
    }

    fun pinShutdownShortcut(context: Context) {
        requestPin(context, buildShutdownShortcut(context), context.getString(R.string.shutdown_shortcut_label))
    }

    private fun requestPin(context: Context, shortcut: ShortcutInfoCompat, label: String) {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            Toast.makeText(
                context,
                context.getString(R.string.toast_pin_unsupported),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val ok = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        if (ok) {
            Toast.makeText(
                context,
                context.getString(R.string.toast_pin_sent, label),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun syncDynamicShortcut(context: Context) {
        try {
            ShortcutManagerCompat.setDynamicShortcuts(
                context,
                listOf(
                    buildClearShortcut(context),
                    buildLockShortcut(context),
                    buildShutdownShortcut(context)
                )
            )
        } catch (_: Exception) {
        }
    }
}
