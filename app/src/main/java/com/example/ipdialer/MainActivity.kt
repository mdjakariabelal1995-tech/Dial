package com.example.ipdialer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class MainActivity : AppCompatActivity() {
    private var pendingNumber: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.tabDialpad).setOnClickListener { show(DialpadFragment()) }
        findViewById<Button>(R.id.tabContacts).setOnClickListener { show(ContactsFragment()) }
        findViewById<Button>(R.id.tabRecents).setOnClickListener { show(RecentsFragment()) }

        if (savedInstanceState == null) show(DialpadFragment())
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
    }

    fun startCall(number: String) {
        AlertDialog.Builder(this)
            .setTitle("Call with")
            .setItems(arrayOf("SIM দিয়ে কল", "IP দিয়ে কল")) { _, which ->
                if (which == 0) {
                    simCall(number)
                } else {
                    Toast.makeText(this, "IP call is not ready yet", Toast.LENGTH_SHORT).show()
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
