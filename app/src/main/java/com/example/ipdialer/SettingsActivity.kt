package com.example.ipdialer

import android.content.Context
import android.os.Bundle
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class SettingsActivity : AppCompatActivity() {

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("sip", Context.MODE_PRIVATE)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(16), dp(16), dp(32))
        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)

        fun heading(t: String) {
            val tv = TextView(this)
            tv.text = t
            tv.textSize = 20f
            tv.setPadding(0, dp(20), 0, dp(8))
            root.addView(tv)
        }

        fun caption(t: String) {
            val tv = TextView(this)
            tv.text = t
            tv.textSize = 15f
            tv.setPadding(0, dp(12), 0, dp(4))
            root.addView(tv)
        }

        fun field(hint: String, value: String, type: Int): EditText {
            val e = EditText(this)
            e.hint = hint
            e.setText(value)
            e.inputType = type
            root.addView(e)
            return e
        }

        fun spinner(items: List<String>, selected: Int): Spinner {
            val s = Spinner(this)
            s.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
            s.setSelection(selected)
            root.addView(s)
            return s
        }

        fun slider(label: String, key: String, def: Int): SeekBar {
            caption(label)
            val s = SeekBar(this)
            s.max = 100
            s.progress = prefs.getInt(key, def)
            root.addView(s)
            return s
        }

        heading("SIP অ্যাকাউন্ট")
        val server = field(
            "Server (e.g. sip.example.com)",
            prefs.getString("server", "") ?: "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        )
        val port = field(
            "Port (e.g. 5060)",
            prefs.getString("port", "5060") ?: "5060",
            InputType.TYPE_CLASS_NUMBER
        )
        val user = field(
            "Username",
            prefs.getString("username", "") ?: "",
            InputType.TYPE_CLASS_TEXT
        )
        val pass = field(
            "Password",
            prefs.getString("password", "") ?: "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        )
        caption("Transport")
        val transport = spinner(listOf("UDP", "TCP", "TLS"), prefs.getInt("transport", 0))

        heading("অডিও")
        caption("কোডেক")
        val codec = spinner(
            listOf("Auto", "Opus", "G.722", "PCMU", "PCMA"),
            prefs.getInt("codec", 0)
        )
        val auto = SwitchCompat(this)
        auto.text = "কলের সময় অটো স্পিকার"
        auto.isChecked = prefs.getBoolean("autoSpeaker", true)
        auto.setPadding(0, dp(16), 0, dp(8))
        root.addView(auto)
        val volume = slider("কল ভলিউম", "volume", 80)
        val mic = slider("মাইক্রোফোন লেভেল", "mic", 80)

        val save = Button(this)
        save.text = "Save"
        save.setOnClickListener {
            prefs.edit()
                .putString("server", server.text.toString().trim())
                .putString("port", port.text.toString().trim())
                .putString("username", user.text.toString().trim())
                .putString("password", pass.text.toString())
                .putInt("transport", transport.selectedItemPosition)
                .putInt("codec", codec.selectedItemPosition)
                .putBoolean("autoSpeaker", auto.isChecked)
                .putInt("volume", volume.progress)
                .putInt("mic", mic.progress)
                .apply()
            Toast.makeText(this, "সেভ হয়েছে", Toast.LENGTH_SHORT).show()
            finish()
        }
        root.addView(save)
    }
}
