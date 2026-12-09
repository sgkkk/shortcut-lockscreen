package ua.kandove.cleaner

import android.app.ActivityManager
import android.content.Intent
import android.os.Build

/**
 * Executed via `su` + `app_process` so it runs with uid=0 and invokes Android's exact
 * native Recents "Clear all" API (`removeTask`) without setting `stopped=true` on apps.
 * Push notifications and calls (Telegram, Viber, WhatsApp) continue to arrive normally.
 */
object RootTaskCleaner {

    @JvmStatic
    fun main(args: Array<String>) {
        val homePackage = args.firstOrNull().orEmpty()
        val ownPackage = "ua.kandove.cleaner"

        try {
            val service = getTaskService()
            if (service == null) {
                println("ERR:NO_SERVICE")
                return
            }

            val tasks = fetchRecentTasks(service)
            val removeMethod = findRemoveTaskMethod(service.javaClass)
            if (removeMethod == null) {
                println("ERR:NO_REMOVE_METHOD")
                return
            }

            var removed = 0
            for (task in tasks) {
                val baseIntent = task.baseIntent
                if (baseIntent != null && baseIntent.hasCategory(Intent.CATEGORY_HOME)) {
                    continue
                }
                val pkg = baseIntent?.component?.packageName
                    ?: task.topActivity?.packageName
                    ?: ""
                if (pkg == ownPackage || (homePackage.isNotBlank() && pkg == homePackage)) {
                    continue
                }

                val taskId = extractTaskId(task)
                if (taskId >= 0) {
                    try {
                        removeMethod.invoke(service, taskId)
                        removed++
                    } catch (_: Throwable) {
                    }
                }
            }
            println("OK:$removed")
        } catch (t: Throwable) {
            println("ERR:${t.javaClass.simpleName}:${t.message}")
        }
    }

    private fun getTaskService(): Any? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val atmClass = Class.forName("android.app.ActivityTaskManager")
                val getService = atmClass.getMethod("getService")
                val svc = getService.invoke(null)
                if (svc != null) return svc
            } catch (_: Throwable) {
            }
        }
        return try {
            val amClass = Class.forName("android.app.ActivityManager")
            val getService = amClass.getMethod("getService")
            getService.invoke(null)
        } catch (_: Throwable) {
            null
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun fetchRecentTasks(service: Any): List<ActivityManager.RecentTaskInfo> {
        val method = service.javaClass.methods.firstOrNull {
            it.name == "getRecentTasks" && it.parameterTypes.size == 3
        } ?: return emptyList()

        // flags = 0 (ignore excluded), userId = 0 (primary user)
        val raw = method.invoke(service, 100, 0, 0) ?: return emptyList()
        if (raw is List<*>) {
            return raw.filterIsInstance<ActivityManager.RecentTaskInfo>()
        }
        return try {
            val getList = raw.javaClass.getMethod("getList")
            val list = getList.invoke(raw) as? List<*>
            list?.filterIsInstance<ActivityManager.RecentTaskInfo>() ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun findRemoveTaskMethod(clazz: Class<*>): java.lang.reflect.Method? {
        return clazz.methods.firstOrNull {
            it.name == "removeTask" &&
                it.parameterTypes.size == 1 &&
                it.parameterTypes[0] == Int::class.javaPrimitiveType
        }
    }

    @Suppress("DEPRECATION")
    private fun extractTaskId(task: ActivityManager.RecentTaskInfo): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            task.taskId
        } else {
            if (task.persistentId >= 0) task.persistentId else task.id
        }
    }
}
