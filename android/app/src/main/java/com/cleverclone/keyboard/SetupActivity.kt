package com.cleverclone.keyboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * Launcher screen. A keyboard app is invisible to Android until the user
 * manually enables it in system settings - this screen exists purely to
 * walk them through that (the single biggest drop-off point for these apps).
 */
class SetupActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        layout.addView(TextView(this).apply {
            text = "Step 1: Enable CleverClone in your system keyboard list.\n\n" +
                    "Step 2: Switch to it while typing (tap the globe/keyboard icon)."
            textSize = 16f
        })

        layout.addView(Button(this).apply {
            text = "Open Keyboard Settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        })

        setContentView(layout)
    }
}
