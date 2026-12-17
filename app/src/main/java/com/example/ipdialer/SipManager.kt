package com.example.ipdialer

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import org.linphone.core.Account
import org.linphone.core.AudioDevice
import org.linphone.core.Call
import org.linphone.core.Core
import org.linphone.core.CoreListenerStub
import org.linphone.core.Factory
import org.linphone.core.RegistrationState

object SipManager {
    private var core: Core? = null
    private var appContext: Context? = null
    private var appliedKey = ""
    private var speakerApplied = false
    private val main = Handler(Looper.getMainLooper())

    var status: String = "Not registered"
    var callState: Call.State = Call.State.Idle
    var lastMessage: String = ""
    var speakerOn: Boolean = false
    var onStatus: (() -> Unit)? = null
    var onCallUpdate: (() -> Unit)? = null

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences("sip", Context.MODE_PRIVATE)

    private val listener = object : CoreListenerStub() {
        override fun onAccountRegistrationStateChanged(
            core: Core, account: Account, state: RegistrationState, message: String
        ) {
            status = when (state) {
                RegistrationState.Ok -> "Registered"
                RegistrationState.Progress -> "Connecting"
                RegistrationState.Failed -> "Failed"
                else -> "Not registered"
            }
            main.post { onStatus?.invoke() }
        }

        override fun onCallStateChanged(
            core: Core, call: Call, state: Call.State, message: String
        ) {
            callState = state
            lastMessage = message
            val ctx = appContext
            if (state == Call.State.IncomingReceived && ctx != null) {
                speakerApplied = false
                speakerOn = false
                val i = Intent(ctx, CallActivity::class.java)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(i)
            }
            if (state == Call.State.Connected && !speakerApplied && ctx != null) {
                speakerApplied = true
                setSpeaker(prefs(ctx).getBoolean("autoSpeaker", true))
            }
            if (state == Call.State.End || state == Call.State.Released || state == Call.State.Error) {
                speakerApplied = false
            }
            main.post { onCallUpdate?.invoke() }
        }
    }

    private fun ensure(context: Context): Core {
        val existing = core
        if (existing != null) return existing
        val ctx = context.applicationContext
        appContext = ctx
        val factory = Factory.instance()
        factory.setDebugMode(false, "SmartDialer")
        val c = factory.createCore(null, null, ctx)
        c.addListener(listener)
        c.start()
        core = c
        return c
    }

    private fun applyAudio(c: Core, p: SharedPreferences) {
        val wanted = when (p.getInt("codec", 0)) {
            1 -> "opus"
            2 -> "g722"
            3 -> "pcmu"
            4 -> "pcma"
            else -> ""
        }
        for (pt in c.audioPayloadTypes) {
            val name = pt.mimeType.lowercase()
            pt.enable(wanted.isEmpty() || name == wanted)
        }
        c.micGainDb = (p.getInt("mic", 80) - 80) * 0.15f
        c.playbackGainDb = (p.getInt("volume", 80) - 80) * 0.15f
    }

    fun register(context: Context) {
        val c = ensure(context)
        val p = prefs(context)
        val server = p.getString("server", "") ?: ""
        val port = (p.getString("port", "5060") ?: "5060").ifEmpty { "5060" }
        val user = p.getString("username", "") ?: ""
        val pass = p.getString("password", "") ?: ""
        val transportIndex = p.getInt("transport", 0)
        applyAudio(c, p)
        if (server.isEmpty() || user.isEmpty()) {
            status = "Not registered"
            return
        }
        val key = "$server|$port|$user|$pass|$transportIndex"
        if (key == appliedKey) return
        val transport = when (transportIndex) {
            1 -> "tcp"
            2 -> "tls"
            else -> "udp"
        }
        val factory = Factory.instance()
        c.clearAccounts()
        c.clearAllAuthInfo()
        val auth = factory.createAuthInfo(user, null, pass, null, null, server, null) ?: return
        c.addAuthInfo(auth)
        val params = c.createAccountParams()
        val identity = factory.createAddress("sip:$user@$server") ?: return
        val serverAddress = factory.createAddress("sip:$server:$port;transport=$transport") ?: return
        params.identityAddress = identity
        params.serverAddress = serverAddress
        params.isRegisterEnabled = true
        val account = c.createAccount(params) ?: return
        c.addAccount(account)
        c.defaultAccount = account
        appliedKey = key
        status = "Connecting"
    }

    fun call(context: Context, number: String): Boolean {
        val c = ensure(context)
        val p = prefs(context)
        val server = p.getString("server", "") ?: ""
        if (server.isEmpty()) return false
        val clean = number.replace(" ", "").replace("#", "%23")
        val address = Factory.instance().createAddress("sip:$clean@$server") ?: return false
        applyAudio(c, p)
        callState = Call.State.OutgoingInit
        speakerApplied = false
        speakerOn = false
        c.inviteAddress(address)
        return true
    }

    fun answer() {
        val c = core ?: return
        val call = c.currentCall ?: c.calls.firstOrNull()
        call?.accept()
    }

    fun hangup() {
        core?.terminateAllCalls()
    }

    fun setSpeaker(on: Boolean) {
        speakerOn = on
        val c = core ?: return
        val type = if (on) AudioDevice.Type.Speaker else AudioDevice.Type.Earpiece
        for (d in c.audioDevices) {
            if (d.type == type) {
                c.outputAudioDevice = d
                c.currentCall?.outputAudioDevice = d
                return
            }
        }
    }

    fun remoteNumber(): String {
        val c = core ?: return ""
        val call = c.currentCall ?: c.calls.firstOrNull()
        return call?.remoteAddress?.username ?: ""
    }

    fun isIncoming(): Boolean = callState == Call.State.IncomingReceived

    fun isEnded(): Boolean =
        callState == Call.State.End || callState == Call.State.Released || callState == Call.State.Error

    fun statusText(): String = when (callState) {
        Call.State.OutgoingInit, Call.State.OutgoingProgress -> "কল হচ্ছে..."
        Call.State.OutgoingRinging -> "রিং হচ্ছে..."
        Call.State.IncomingReceived -> "ইনকামিং কল"
        Call.State.Connected, Call.State.StreamsRunning -> "কথা চলছে"
        Call.State.Error -> "কল ব্যর্থ: $lastMessage"
        Call.State.End, Call.State.Released -> "কল শেষ"
        else -> ""
    }
}
