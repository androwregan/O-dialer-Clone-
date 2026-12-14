package com.custom.odialer

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CallRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    var isRecording: Boolean = false
        private set
    var currentFile: File? = null
        private set

    fun startRecording(phoneNumber: String): File? {
        if (isRecording) return currentFile

        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        val recordingsDir = File(baseDir, "ODialerRecordings").apply { mkdirs() }

        val cleanNum = phoneNumber.replace(Regex("[^0-9+]"), "").ifBlank { "Unknown" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outputFile = File(recordingsDir, "Call_${cleanNum}_$stamp.m4a")

        val sourcesToTry = listOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.MIC
        )

        for (source in sourcesToTry) {
            try {
                val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
                mr.apply {
                    setAudioSource(source)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioEncodingBitRate(128000)
                    setAudioSamplingRate(44100)
                    setOutputFile(outputFile.absolutePath)
                    prepare()
                    start()
                }
                recorder = mr
                currentFile = outputFile
                isRecording = true
                return outputFile
            } catch (_: Exception) {
                try { recorder?.release() } catch (_: Exception) {}
                recorder = null
            }
        }
        return null
    }

    fun stopRecording(): File? {
        val file = currentFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
        } finally {
            try { recorder?.release() } catch (_: Exception) {}
            recorder = null
            isRecording = false
        }
        return file
    }
}
