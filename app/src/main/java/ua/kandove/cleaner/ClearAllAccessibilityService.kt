package ua.kandove.cleaner

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Fallback for non-rooted devices: opens Recents, finds (or scrolls to) the system
 * "Clear all" / "Очистити все" button, taps it, and returns Home.
 */
class ClearAllAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: ClearAllAccessibilityService? = null
            private set

        fun isEnabled(): Boolean = instance != null

        fun triggerClearAll(): Boolean {
            val svc = instance ?: return false
            svc.startClearFlow()
            return true
        }

        fun triggerLockScreen(): Boolean {
            val svc = instance ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                svc.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } else {
                false
            }
        }

        fun triggerPowerDialog(): Boolean {
            val svc = instance ?: return false
            return svc.performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
        }

        private val CLEAR_LABELS = listOf(
            "очистити все",
            "закрити все",
            "завершити все",
            "clear all",
            "close all",
            "dismiss all",
            "очистить все",
            "закрыть все"
        )

        private val CLEAR_VIEW_IDS = listOf(
            "clear_all",
            "clear_all_button",
            "dismiss_all",
            "btn_clear_all",
            "clear_recents"
        )
    }

    private val handler = Handler(Looper.getMainLooper())
    private var isRunning = false
    private var swipeAttempts = 0
    private val maxSwipes = 10

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Driven explicitly on shortcut trigger; no passive background scanning
    }

    override fun onInterrupt() {
        isRunning = false
        handler.removeCallbacksAndMessages(null)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        isRunning = false
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    private fun startClearFlow() {
        if (isRunning) return
        isRunning = true
        swipeAttempts = 0
        handler.removeCallbacksAndMessages(null)

        performGlobalAction(GLOBAL_ACTION_RECENTS)
        handler.postDelayed({ tryFindAndClickClearAll() }, 550L)
    }

    private fun tryFindAndClickClearAll() {
        if (!isRunning) return

        val clearNode = findClearAllNode()
        if (clearNode != null) {
            clickNodeOrParent(clearNode)
            handler.postDelayed({ finishFlow() }, 450L)
            return
        }

        if (swipeAttempts < maxSwipes) {
            swipeAttempts++
            performSwipeRight {
                handler.postDelayed({ tryFindAndClickClearAll() }, 320L)
            }
        } else {
            finishFlow()
        }
    }

    private fun finishFlow() {
        isRunning = false
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun findClearAllNode(): AccessibilityNodeInfo? {
        val roots = mutableListOf<AccessibilityNodeInfo>()
        rootInActiveWindow?.let { roots.add(it) }
        try {
            windows?.forEach { w -> w.root?.let { roots.add(it) } }
        } catch (_: Exception) {
        }

        for (root in roots) {
            val found = searchTree(root)
            if (found != null) return found
        }
        return null
    }

    private fun searchTree(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null

        val text = node.text?.toString()?.trim()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.trim()?.lowercase().orEmpty()
        val viewId = node.viewIdResourceName?.lowercase().orEmpty()

        val matchesText = CLEAR_LABELS.any { label -> text == label || desc == label }
        val matchesId = CLEAR_VIEW_IDS.any { id -> viewId.endsWith(":id/$id") || viewId.contains(id) }

        if ((matchesText || matchesId) && node.isVisibleToUser) {
            return node
        }

        for (i in 0 until node.childCount) {
            val res = searchTree(node.getChild(i))
            if (res != null) return res
        }
        return null
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo) {
        var current: AccessibilityNodeInfo? = node
        while (current != null) {
            if (current.isClickable) {
                current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                return
            }
            current = current.parent
        }
        node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    private fun performSwipeRight(onDone: () -> Unit) {
        val dm = resources.displayMetrics
        val y = dm.heightPixels * 0.5f
        val startX = dm.widthPixels * 0.15f
        val endX = dm.widthPixels * 0.88f

        val path = Path().apply {
            moveTo(startX, y)
            lineTo(endX, y)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 180L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        val dispatched = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    onDone()
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    onDone()
                }
            },
            null
        )
        if (!dispatched) {
            onDone()
        }
    }
}
