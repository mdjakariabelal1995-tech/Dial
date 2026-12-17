package com.example.ipdialer

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.TextView
import androidx.fragment.app.Fragment

class DialpadFragment : Fragment(R.layout.fragment_dialpad) {
    private var number = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val text = view.findViewById<TextView>(R.id.numberText)
        val grid = view.findViewById<GridLayout>(R.id.keyGrid)
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#")

        for (k in keys) {
            val b = Button(requireContext())
            b.text = k
            b.textSize = 22f
            val lp = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, 1f)
            )
            lp.width = 0
            b.layoutParams = lp
            b.setOnClickListener {
                number += k
                text.text = number
            }
            grid.addView(b)
        }

        view.findViewById<Button>(R.id.deleteButton).setOnClickListener {
            number = number.dropLast(1)
            text.text = number
        }

        view.findViewById<Button>(R.id.callButton).setOnClickListener {
            if (number.isNotEmpty()) {
                (activity as MainActivity).startCall(number)
            }
        }
    }
}
