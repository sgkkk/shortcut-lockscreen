package ua.kandove.cleaner

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class RootClearResult(
    val success: Boolean,
    val removedCount: Int = 0,
    val error: String = ""
)

object RootRunner {

    fun isRootAvailable(): Boolean {
        return try {
            val process = ProcessBuilder("su", "-c", "id")
                .redirectErrorStream(true)
                .start()
            val output = readOutput(process)
            val finished = process.waitFor(4, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return false
            }
            process.exitValue() == 0 && output.contains("uid=0")
        } catch (_: Exception) {
            false
        }
    }

    fun clearAllTasks(context: Context): RootClearResult {
        val apkPath = context.packageCodePath
        val homePkg = resolveHomePackage(context)
        val cmd = "CLASSPATH='$apkPath' app_process / ua.kandove.cleaner.RootTaskCleaner '$homePkg'"

        return try {
            val process = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val output = readOutput(process)
            val finished = process.waitFor(8, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return RootClearResult(false, error = "Timeout")
            }

            val okLine = output.lines().firstOrNull { it.startsWith("OK:") }
            if (okLine != null) {
                val count = okLine.removePrefix("OK:").trim().toIntOrNull() ?: 0
                RootClearResult(true, removedCount = count)
            } else {
                RootClearResult(false, error = output.trim().ifBlank { "Exit ${process.exitValue()}" })
            }
        } catch (e: Exception) {
            RootClearResult(false, error = e.message ?: "Error")
        }
    }

    fun lockScreen(): Boolean {
        return runSimpleSuCommand("input keyevent 26")
    }

    fun shutdownPhone(): Boolean {
        return runSimpleSuCommand("svc power shutdown")
    }

    private fun runSimpleSuCommand(command: String): Boolean {
        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(5, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return false
            }
            process.exitValue() == 0
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveHomePackage(context: Context): String {
        return try {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            @Suppress("DEPRECATION")
            val info = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            info?.activityInfo?.packageName.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun readOutput(process: Process): String {
        val sb = StringBuilder()
        BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
            var line: String? = reader.readLine()
            while (line != null) {
                sb.append(line).append('\n')
                line = reader.readLine()
            }
        }
        return sb.toString()
    }
}
