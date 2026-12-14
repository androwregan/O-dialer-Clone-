package com.custom.odialer

import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.VideoProfile
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.custom.odialer.databinding.ActivityCallBinding
import java.util.Locale

class CallActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCallBinding
    private lateinit var repository: CallLogRepository
    private lateinit var recorder: CallRecorder

    private var isMuted = false
    private var isSpeakerOn = false
    private var isOnHold = false
    private var callStartTimeMs = 0L

    private val timerHandler = Handler(Looper.getMainLooper())
    private val timerRunnable = object : Runnable {
        override fun run() {
            if (callStartTimeMs > 0L) {
                val elapsedSec = (System.currentTimeMillis() - callStartTimeMs) / 1000
                val mins = elapsedSec / 60
                val secs = elapsedSec % 60
                binding.tvCallStatus.text = String.format(Locale.US, "%02d:%02d", mins, secs)
                timerHandler.postDelayed(this, 1000)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        binding = ActivityCallBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = CallLogRepository(this)
        recorder = CallRecorder(this)

        setupControls()

        ODialerInCallService.onCallStateChangedListener = { call, state ->
            runOnUiThread { updateUiForCall(call, state) }
        }

        val activeCall = ODialerInCallService.currentCall
        if (activeCall != null) {
            updateUiForCall(activeCall, activeCall.state)
        } else {
            finish()
        }
    }

    private fun setupControls() {
        binding.btnAnswer.setOnClickListener {
            ODialerInCallService.currentCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
        }

        binding.btnDecline.setOnClickListener {
            ODialerInCallService.currentCall?.reject(false, null)
        }

        binding.btnEndCall.setOnClickListener {
            stopRecordingIfNeeded()
            ODialerInCallService.currentCall?.disconnect()
        }

        binding.btnMute.setOnClickListener {
            isMuted = !isMuted
            ODialerInCallService.instance?.setMuted(isMuted)
            binding.btnMute.alpha = if (isMuted) 1.0f else 0.7f
            binding.btnMute.text = if (isMuted) "Unmute" else "Mute"
        }

        binding.btnSpeaker.setOnClickListener {
            isSpeakerOn = !isSpeakerOn
            val route = if (isSpeakerOn) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
            ODialerInCallService.instance?.setAudioRoute(route)
            binding.btnSpeaker.alpha = if (isSpeakerOn) 1.0f else 0.7f
            binding.btnSpeaker.text = if (isSpeakerOn) "Speaker On" else "Speaker"
        }

        binding.btnHold.setOnClickListener {
            val call = ODialerInCallService.currentCall ?: return@setOnClickListener
            isOnHold = !isOnHold
            if (isOnHold) call.hold() else call.unhold()
            binding.btnHold.text = if (isOnHold) "Resume" else "Hold"
        }

        binding.btnRecord.setOnClickListener {
            if (!recorder.isRecording) {
                val number = ODialerInCallService.currentCall?.details?.handle?.schemeSpecificPart ?: "Unknown"
                val file = recorder.startRecording(number)
                if (file != null) {
                    binding.btnRecord.text = "Stop Rec"
                    Toast.makeText(this, "Recording started", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Recording failed (check Mic permission)", Toast.LENGTH_SHORT).show()
                }
            } else {
                val saved = recorder.stopRecording()
                binding.btnRecord.text = "Record"
                Toast.makeText(this, "Saved: ${saved?.name ?: "recording"}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateUiForCall(call: Call?, state: Int) {
        if (call == null || state == Call.STATE_DISCONNECTED) {
            stopRecordingIfNeeded()
            timerHandler.removeCallbacks(timerRunnable)
            binding.tvCallStatus.text = "Call Ended"
            binding.root.postDelayed({ finish() }, 900)
            return
        }

        val number = call.details?.handle?.schemeSpecificPart ?: "Unknown"
        val contactName = repository.lookupContactName(number)
        binding.tvCallerName.text = contactName ?: number
        binding.tvCallerNumber.text = if (contactName != null) number else ""

        when (state) {
            Call.STATE_RINGING -> {
                binding.tvCallStatus.text = "Incoming Call..."
                binding.incomingControls.visibility = View.VISIBLE
                binding.activeControls.visibility = View.GONE
            }
            Call.STATE_DIALING, Call.STATE_CONNECTING -> {
                binding.tvCallStatus.text = "Calling..."
                binding.incomingControls.visibility = View.GONE
                binding.activeControls.visibility = View.VISIBLE
            }
            Call.STATE_ACTIVE -> {
                binding.incomingControls.visibility = View.GONE
                binding.activeControls.visibility = View.VISIBLE
                if (callStartTimeMs == 0L) {
                    callStartTimeMs = System.currentTimeMillis()
                    timerHandler.post(timerRunnable)
                }
            }
            Call.STATE_HOLDING -> {
                binding.tvCallStatus.text = "On Hold"
            }
        }
    }

    private fun stopRecordingIfNeeded() {
        if (recorder.isRecording) {
            recorder.stopRecording()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRecordingIfNeeded()
        timerHandler.removeCallbacks(timerRunnable)
        ODialerInCallService.onCallStateChangedListener = null
    }
}
