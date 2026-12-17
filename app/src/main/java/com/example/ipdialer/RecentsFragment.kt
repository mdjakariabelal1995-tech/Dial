package com.example.ipdialer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.CallLog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class RecentsFragment : Fragment() {
    private lateinit var list: ListView
    private val numbers = mutableListOf<String>()

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            if (ok) load()
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        list = ListView(requireContext())
        list.setOnItemClickListener { _, _, pos, _ ->
            (activity as MainActivity).startCall(numbers[pos])
        }
        return list
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val granted = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) load() else permLauncher.launch(Manifest.permission.READ_CALL_LOG)
    }

    private fun load() {
        numbers.clear()
        val labels = mutableListOf<String>()
        val cursor = requireContext().contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE),
            null, null, CallLog.Calls.DATE + " DESC"
        )
        cursor?.use {
            while (it.moveToNext() && numbers.size < 100) {
                val name = it.getString(0)
                val num = it.getString(1) ?: ""
                val kind = when (it.getInt(2)) {
                    CallLog.Calls.INCOMING_TYPE -> "Incoming"
                    CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
                    CallLog.Calls.MISSED_TYPE -> "Missed"
                    else -> "Other"
                }
                val title = if (name.isNullOrEmpty()) num else name
                labels.add("$title\n$kind")
                numbers.add(num)
            }
        }
        list.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_list_item_1, labels
        )
    }
}
