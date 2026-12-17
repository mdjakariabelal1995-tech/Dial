package com.example.ipdialer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.ContactsContract
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class ContactsFragment : Fragment() {
    private lateinit var list: ListView
    private val numbers = mutableListOf<String>()

    companion object {
        fun newInstance(starred: Boolean): ContactsFragment {
            val f = ContactsFragment()
            val b = Bundle()
            b.putBoolean("starred", starred)
            f.arguments = b
            return f
        }
    }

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
            requireContext(), Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) load() else permLauncher.launch(Manifest.permission.READ_CONTACTS)
    }

    private fun load() {
        numbers.clear()
        val labels = mutableListOf<String>()
        val nameCol = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
        val numCol = ContactsContract.CommonDataKinds.Phone.NUMBER
        val onlyStarred = arguments?.getBoolean("starred") == true
        val selection = if (onlyStarred) "starred=1" else null
        val cursor = requireContext().contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(nameCol, numCol), selection, null, "$nameCol COLLATE NOCASE ASC"
        )
        cursor?.use {
            while (it.moveToNext()) {
                val name = it.getString(0) ?: ""
                val num = it.getString(1) ?: ""
                labels.add("$name\n$num")
                numbers.add(num)
            }
        }
        list.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_list_item_1, labels
        )
    }
}
