package com.example.util

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.util.Log
import kotlin.concurrent.thread

object SoundPlayerHelper {
    private const val TAG = "SoundPlayerHelper"

    fun playAlertSound(context: Context, soundName: String?) {
        val sound = soundName ?: "default"
        Log.d(TAG, "Playing alert sound for profile: $sound")

        if (sound == "default" || sound.startsWith("content://") || sound.startsWith("android.resource://")) {
            // Play system sound
            try {
                val soundUri = if (sound == "default") {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                } else {
                    Uri.parse(sound)
                }
                val ringtone = RingtoneManager.getRingtone(context, soundUri)
                rin_tone_play_safe(ringtone)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to play ringtone Uri, sliding back to tone synthesizer", e)
                playSynthesizedMelody("digital_beep")
            }
        } else {
            // Play synthesized melodies
            playSynthesizedMelody(sound)
        }
    }

    private fun rin_tone_play_safe(ringtone: android.media.Ringtone?) {
        thread {
            try {
                ringtone?.play()
            } catch (e: Exception) {
                Log.e(TAG, "Ringtone play error", e)
            }
        }
    }

    fun playSynthesizedMelody(melodyName: String) {
        thread {
            var toneGen: ToneGenerator? = null
            try {
                // Initialize ToneGenerator
                toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
                
                when (melodyName) {
                    "crystal_chime" -> {
                        // High-pitched pitch-up melody
                        toneGen.startTone(ToneGenerator.TONE_CDMA_PIP, 100)
                        Thread.sleep(120)
                        toneGen.startTone(ToneGenerator.TONE_CDMA_KEYPAD_VOLUME_KEY_LITE, 120)
                        Thread.sleep(140)
                        toneGen.startTone(ToneGenerator.TONE_PROP_PROMPT, 150)
                    }
                    "radar_pulse" -> {
                        // Double wave tone
                        toneGen.startTone(ToneGenerator.TONE_SUP_DIAL, 150)
                        Thread.sleep(200)
                        toneGen.startTone(ToneGenerator.TONE_SUP_DIAL, 200)
                    }
                    "digital_beep" -> {
                        // Retro arcade chime
                        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
                        Thread.sleep(150)
                        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
                        Thread.sleep(150)
                        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 250)
                    }
                    "zen_bowl" -> {
                        // Prolonged, deep resonant alert
                        toneGen.startTone(ToneGenerator.TONE_SUP_CONGESTION, 400)
                        Thread.sleep(300)
                        toneGen.startTone(ToneGenerator.TONE_PROP_PROMPT, 300)
                    }
                    else -> {
                        // Default single pip
                        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error generating custom synth melody: $melodyName", e)
            } finally {
                // Let the tone finish playing before releasing
                try {
                    Thread.sleep(800)
                    toneGen?.release()
                } catch (ex: Exception) {
                    // Ignored
                }
            }
        }
    }
}
