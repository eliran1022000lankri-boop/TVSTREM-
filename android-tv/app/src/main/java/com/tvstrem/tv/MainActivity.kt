package com.tvstrem.tv

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 32, 48, 32)
            setBackgroundColor(0xFF07111F.toInt())
        }
        root.addView(TextView(this).apply {
            text = "TVSTREM"
            textSize = 42f
            setTextColor(0xFF22D3EE.toInt())
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "האפליקציה הותקנה בהצלחה. חיבור שרת הערוצים יוגדר בשלב הבא."
            textSize = 20f
            setTextColor(0xFFF3F7FC.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        })
        setContentView(root)
    }
}
