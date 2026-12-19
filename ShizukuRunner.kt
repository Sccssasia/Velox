package com.danidu.adbopt

import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

enum class ShizukuStatus { NOT_RUNNING, NO_PERMISSION, READY }

object ShizukuRunner {

    fun currentStatus(): ShizukuStatus = try {
        when {
            !Shizuku.pingBinder() -> ShizukuStatus.NOT_RUNNING
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> ShizukuStatus.READY
            else -> ShizukuStatus.NO_PERMISSION
        }
    } catch (e: Throwable) {
        ShizukuStatus.NOT_RUNNING
    }

    // Shizuku.newProcess private කරලා තියෙන නිසා reflection වලින් call කරනවා
    private val newProcessMethod by lazy {
        Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        ).apply { isAccessible = true }
    }

    /** Shell command එකක් Shizuku (shell uid) හරහා run කරලා exit code එක දෙනවා. */
    suspend fun exec(command: String, onLine: (String) -> Unit): Int =
        withContext(Dispatchers.IO) {
            val process = newProcessMethod.invoke(
                null, arrayOf("sh", "-c", command), null, null
            ) as Process
            val main = Handler(Looper.getMainLooper())
            coroutineScope {
                listOf(process.inputStream, process.errorStream).forEach { stream ->
                    launch {
                        stream.bufferedReader().forEachLine { line ->
                            main.post { onLine(line) }
                        }
                    }
                }
            }
            process.waitFor()
        }
}
