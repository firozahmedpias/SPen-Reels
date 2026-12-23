package com.spenreels

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }
        box.addView(button("1. Open Accessibility settings") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        box.addView(button("Pen remote on / off") {
            startActivity(Intent(this, ToggleActivity::class.java))
        })
        addPicker(box, "Press once", "single", Action.NEXT)
        addPicker(box, "Press twice", "double", Action.PREVIOUS)
        setContentView(ScrollView(this).apply { addView(box) })
    }

    private fun button(label: String, click: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { click() }
    }

    private fun addPicker(box: LinearLayout, label: String, key: String, fallback: Action) {
        val prefs = getSharedPreferences("pen", MODE_PRIVATE)
        box.addView(TextView(this).apply {
            text = label
            textSize = 18f
            setPadding(0, 40, 0, 8)
        })
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, Action.values().map { it.title }
        )
        spinner.setSelection(Action.valueOf(prefs.getString(key, fallback.name)!!).ordinal)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                prefs.edit().putString(key, Action.values()[pos].name).apply()
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        box.addView(spinner)
    }
}
