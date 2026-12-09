package ua.kandove.cleaner

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private lateinit var rootStatusText: TextView
    private lateinit var accStatusText: TextView
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())
        ShortcutHelper.syncDynamicShortcut(this)
    }

    override fun onResume() {
        super.onResume()
        refreshStatuses()
    }

    private fun buildUi(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0D47A1"))
            setPadding(dp(16), dp(18), dp(16), dp(16))
        }
        header.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        header.addView(TextView(this).apply {
            text = getString(R.string.header_subtitle)
            textSize = 13f
            setTextColor(Color.parseColor("#BBDEFB"))
            setPadding(0, dp(4), 0, 0)
        })
        root.addView(header)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(16), dp(14), dp(24))
        }

        // Pin shortcut buttons
        val pinBtn = makeButton(
            getString(R.string.btn_pin_clear),
            Color.parseColor("#1565C0")
        ).apply {
            setOnClickListener { ShortcutHelper.pinClearShortcut(this@MainActivity) }
        }
        content.addView(pinBtn, marginBottom(dp(8)))

        val pinLockBtn = makeButton(
            getString(R.string.btn_pin_lock),
            Color.parseColor("#EF6C00")
        ).apply {
            setOnClickListener { ShortcutHelper.pinLockShortcut(this@MainActivity) }
        }
        content.addView(pinLockBtn, marginBottom(dp(8)))

        val pinShutdownBtn = makeButton(
            getString(R.string.btn_pin_shutdown),
            Color.parseColor("#C62828")
        ).apply {
            setOnClickListener { ShortcutHelper.pinShutdownShortcut(this@MainActivity) }
        }
        content.addView(pinShutdownBtn, marginBottom(dp(14)))

        // Test now button
        val testBtn = makeButton(
            getString(R.string.btn_test_clear),
            Color.parseColor("#2E7D32")
        ).apply {
            setOnClickListener {
                startActivity(Intent(this@MainActivity, ClearActionActivity::class.java).apply {
                    action = ClearActionActivity.ACTION_CLEAR_ALL
                })
            }
        }
        content.addView(testBtn, marginBottom(dp(18)))

        // Root status card
        val rootCard = makeCard()
        rootCard.addView(TextView(this).apply {
            text = getString(R.string.card_root_title)
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        rootStatusText = TextView(this).apply {
            text = getString(R.string.card_root_checking)
            textSize = 14f
            setTextColor(Color.parseColor("#B0BEC5"))
            setPadding(0, dp(4), 0, dp(10))
        }
        rootCard.addView(rootStatusText)
        rootCard.addView(makeButton(getString(R.string.btn_check_root), Color.parseColor("#424242")).apply {
            setOnClickListener { checkRootNow() }
        })
        content.addView(rootCard, marginBottom(dp(12)))

        // Accessibility status card
        val accCard = makeCard()
        accCard.addView(TextView(this).apply {
            text = getString(R.string.card_acc_title)
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        accStatusText = TextView(this).apply {
            text = getString(R.string.card_root_checking)
            textSize = 14f
            setTextColor(Color.parseColor("#B0BEC5"))
            setPadding(0, dp(4), 0, dp(10))
        }
        accCard.addView(accStatusText)
        accCard.addView(makeButton(getString(R.string.btn_open_acc), Color.parseColor("#424242")).apply {
            setOnClickListener {
                try {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.toast_open_acc_fallback),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        })
        content.addView(accCard, marginBottom(dp(12)))

        // Hint
        content.addView(TextView(this).apply {
            text = getString(R.string.footer_hint)
            textSize = 13f
            setTextColor(Color.parseColor("#9E9E9E"))
            setPadding(dp(4), dp(4), dp(4), dp(4))
        })

        scroll.addView(content)
        root.addView(scroll)
        return root
    }

    private fun refreshStatuses() {
        val accEnabled = ClearAllAccessibilityService.isEnabled()
        accStatusText.text = if (accEnabled) {
            getString(R.string.card_acc_enabled)
        } else {
            getString(R.string.card_acc_disabled)
        }
        accStatusText.setTextColor(
            if (accEnabled) Color.parseColor("#81C784") else Color.parseColor("#B0BEC5")
        )
        checkRootNow(silent = true)
    }

    private fun checkRootNow(silent: Boolean = false) {
        rootStatusText.text = getString(R.string.card_root_checking_now)
        executor.execute {
            val hasRoot = RootRunner.isRootAvailable()
            runOnUiThread {
                if (hasRoot) {
                    rootStatusText.text = getString(R.string.card_root_ok)
                    rootStatusText.setTextColor(Color.parseColor("#81C784"))
                } else {
                    rootStatusText.text = getString(R.string.card_root_missing)
                    rootStatusText.setTextColor(Color.parseColor("#FFAB91"))
                }
                if (!silent) {
                    Toast.makeText(
                        this,
                        if (hasRoot) getString(R.string.toast_root_ok) else getString(R.string.toast_root_fail),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun makeCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1E1E1E"))
                cornerRadius = dp(10).toFloat()
            }
        }
    }

    private fun makeButton(label: String, bgColor: Int): Button {
        return Button(this).apply {
            text = label
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            minimumHeight = dp(48)
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dp(8).toFloat()
            }
        }
    }

    private fun marginBottom(bottomPx: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = bottomPx
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
