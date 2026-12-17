package com.example.ipdialer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class MainActivity : AppCompatActivity() {
    private var pendingNumber: String? = null
    private lateinit var tabs: List<TextView>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val tabFav = findViewById<TextView>(R.id.tabFavorites)
        val tabRecents = findViewById<TextView>(R.id.tabRecents)
        val tabDialpad = findViewById<TextView>(R.id.tabDialpad)
        val tabContacts = findViewById<TextView>(R.id.tabContacts)
        tabs = listOf(tabFav, tabRecents, tabDialpad, tabContacts)

        tabFav.setOnClickListener { open(ContactsFragment.newInstance(true), tabFav) }
        tabRecents.setOnClickListener { open(RecentsFragment(), tabRecents) }
        tabDialpad.setOnClickListener { open(DialpadFragment(), tabDialpad) }
        tabContacts.setOnClickListener { open(ContactsFragment.newInstance(false), tabContacts) }

        findViewById<TextView>(R.id.menuButton).setOnClickListener { anchor ->
            val popup = PopupMenu(this, anchor)
            popup.menu.add("Settings")
            popup.setOnMenuItemClickListener {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            popup.show()
        }

        if (savedInstanceState == null) open(DialpadFragment(), tabDialpad)
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences("sip", Context.MODE_PRIVATE)
        val user = prefs.getString("username", "") ?: ""
        findViewById<TextView>(R.id.sipStatus).text =
            if (user.isEmpty()) "Smart Dialer" else user
    }

    private fun open(fragment: Fragment, tab: TextView) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
        for (t in tabs) {
            t.setTextColor(if (t == tab) 0xFF03A9F4.toInt() else 0xFFFFFFFF.toInt())
        }
    }

    fun startCall(number: String) {
        AlertDialog.Builder(this)
            .setTitle("Call with")
            .setItems(arrayOf("SIM দিয়ে কল", "IP দিয়ে কল")) { _, which ->
                if (which == 0) {
                    simCall(number)
                } else {
                    val server = getSharedPreferences("sip", Context.MODE_PRIVATE)
                        .getString("server", "") ?: ""
                    val msg = if (server.isEmpty()) {
                        "আগে ৩ ডট মেনু > Settings-এ SIP বসান"
                    } else {
                        "IP কল ইঞ্জিন পরের ধাপে যোগ হবে"
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                }
            }
            .show()
    }

    private fun simCall(number: String) {
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = Uri.fromParts("tel", number, null)
            startActivity(Intent(Intent.ACTION_CALL, uri))
        } else {
            pendingNumber = number
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.CALL_PHONE), 1
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            pendingNumber?.let { simCall(it) }
        }
    }
}
