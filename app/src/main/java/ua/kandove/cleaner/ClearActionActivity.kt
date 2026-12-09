package ua.kandove.cleaner

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class ClearActionActivity : Activity() {

    companion object {
        const val ACTION_CLEAR_ALL = "ua.kandove.cleaner.ACTION_CLEAR_ALL"
        const val ACTION_LOCK_SCREEN = "ua.kandove.cleaner.ACTION_LOCK_SCREEN"
        const val ACTION_POWER_OFF = "ua.kandove.cleaner.ACTION_POWER_OFF"
        private val executor = Executors.newSingleThreadExecutor()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        when (intent?.action) {
            ACTION_LOCK_SCREEN -> {
                vibrateShort()
                performLockScreen()
                finishQuietly()
            }
            ACTION_POWER_OFF -> {
                vibrateShort()
                showShutdownConfirmation()
            }
            else -> {
                vibrateDouble()
                performClearAll()
                finishQuietly()
            }
        }
    }

    private fun performClearAll() {
        val appContext = applicationContext
        val mainHandler = Handler(Looper.getMainLooper())

        executor.execute {
            val rootResult = RootRunner.clearAllTasks(appContext)
            mainHandler.post {
                if (rootResult.success) {
                    val msg = if (rootResult.removedCount > 0) {
                        appContext.getString(R.string.toast_cleared_count, rootResult.removedCount)
                    } else {
                        appContext.getString(R.string.toast_already_clear)
                    }
                    Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
                } else if (ClearAllAccessibilityService.triggerClearAll()) {
                    Toast.makeText(
                        appContext,
                        appContext.getString(R.string.toast_clearing_acc),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        appContext,
                        appContext.getString(R.string.toast_need_setup),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun performLockScreen() {
        val appContext = applicationContext
        val mainHandler = Handler(Looper.getMainLooper())

        executor.execute {
            val lockedByRoot = RootRunner.lockScreen()
            if (!lockedByRoot) {
                mainHandler.post {
                    if (!ClearAllAccessibilityService.triggerLockScreen()) {
                        Toast.makeText(
                            appContext,
                            appContext.getString(R.string.toast_lock_failed),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private fun showShutdownConfirmation() {
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1E1E1E"))
            setPadding(dp(22), dp(24), dp(22), dp(20))
        }

        val title = TextView(this).apply {
            text = getString(R.string.dialog_shutdown_title)
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(20))
        }
        container.addView(title)

        val dialog = AlertDialog.Builder(this)
            .setView(container)
            .setCancelable(true)
            .create()

        val cancelBtn = Button(this).apply {
            text = getString(R.string.dialog_shutdown_no)
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            isAllCaps = false
            setTextColor(Color.WHITE)
            minimumHeight = dp(64)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2E7D32"))
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener {
                dialog.dismiss()
                finishQuietly()
            }
        }
        container.addView(
            cancelBtn,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
        )

        val confirmBtn = Button(this).apply {
            text = getString(R.string.dialog_shutdown_yes)
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            isAllCaps = false
            setTextColor(Color.WHITE)
            minimumHeight = dp(64)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#C62828"))
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener {
                vibrateDouble()
                dialog.dismiss()
                performShutdown()
                finishQuietly()
            }
        }
        container.addView(
            confirmBtn,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        dialog.setOnCancelListener { finishQuietly() }
        dialog.show()
    }

    private fun performShutdown() {
        val appContext = applicationContext
        val mainHandler = Handler(Looper.getMainLooper())

        executor.execute {
            val ok = RootRunner.shutdownPhone()
            if (!ok) {
                mainHandler.post {
                    if (!ClearAllAccessibilityService.triggerPowerDialog()) {
                        Toast.makeText(
                            appContext,
                            appContext.getString(R.string.toast_shutdown_failed),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private fun finishQuietly() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    private fun vibrateShort() {
        try {
            getVibrator()?.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {
        }
    }

    private fun vibrateDouble() {
        try {
            getVibrator()?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 35, 45, 35), -1))
        } catch (_: Exception) {
        }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
