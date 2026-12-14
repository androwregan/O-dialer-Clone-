package com.custom.odialer

import android.content.Intent
import android.telecom.Call
import android.telecom.InCallService

class ODialerInCallService : InCallService() {

    companion object {
        var instance: ODialerInCallService? = null
        var currentCall: Call? = null
        var onCallStateChangedListener: ((Call?, Int) -> Unit)? = null
    }

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            super.onStateChanged(call, state)
            onCallStateChangedListener?.invoke(call, state)
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        currentCall = call
        call.registerCallback(callCallback)

        val intent = Intent(this, CallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        onCallStateChangedListener?.invoke(call, call.state)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callCallback)
        if (currentCall == call) {
            currentCall = null
        }
        onCallStateChangedListener?.invoke(null, Call.STATE_DISCONNECTED)
    }
}
