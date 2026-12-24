package io.github.shuretokki.sonnet.probe

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class ProbeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        when (intent.getStringExtra("run")) {
            "download" -> {
                val work =
                    OneTimeWorkRequestBuilder<DownloadWorker>().build()
                val _ =
                    WorkManager
                        .getInstance(this)
                        .enqueueUniqueWork(
                            "probe",
                            ExistingWorkPolicy.REPLACE,
                            work
                        )
            }

            "speak" -> {
                val _ =
                    startForegroundService(
                        Intent(this, SpeechService::class.java)
                    )
            }
        }
    }
}
