package io.github.shuretokki.sonnet.probe

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log

private const val SENTENCES = 40
private const val VOLUME = 0.02f
private const val NOTICE_ID = 2
private const val TEXT =
    "This sentence checks that speech goes on while the screen is off."

class SpeechService : Service() {
    private var start = 0L
    private lateinit var speech: TextToSpeech

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        startForeground(NOTICE_ID, probeNotice(this))
        start = SystemClock.elapsedRealtime()
        speech = TextToSpeech(this, ::speak)
        return START_NOT_STICKY
    }

    private fun speak(status: Int) {
        Log.i(PROBE_TAG, "speech engine status $status")
        val _ = speech.setOnUtteranceProgressListener(progress)
        val options = Bundle()
        options.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, VOLUME)
        repeat(SENTENCES) {
            val _ =
                speech.speak(
                    TEXT,
                    TextToSpeech.QUEUE_ADD,
                    options,
                    "$it"
                )
        }
    }

    private val progress =
        object : UtteranceProgressListener() {
            override fun onStart(id: String) = Unit

            override fun onDone(id: String) {
                val time = SystemClock.elapsedRealtime() - start
                Log.i(PROBE_TAG, "sentence $id spoken at $time")
                if (id == "${SENTENCES - 1}") stopSelf()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String) {
                Log.i(PROBE_TAG, "sentence $id failed")
            }
        }

    override fun onDestroy() {
        speech.shutdown()
        super.onDestroy()
    }
}
