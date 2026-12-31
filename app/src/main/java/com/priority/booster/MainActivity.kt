package com.priority.booster

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val vpnLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            startService(Intent(this, PriorityVpnService::class.java))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(60, 120, 60, 60)
        }

        val statusText = TextView(this).apply {
            text = "حالة سارق الأولوية: متوقف"
            textSize = 20f
        }

        val btnStart = Button(this).apply {
            text = "تفعيل الأولوية القصوى (DSCP EF)"
            setOnClickListener {
                val intent = VpnService.prepare(this@MainActivity)
                if (intent != null) {
                    vpnLauncher.launch(intent)
                } else {
                    startService(Intent(this@MainActivity, PriorityVpnService::class.java))
                }
                statusText.text = "حالة سارق الأولوية: نشط (أولوية الصوت)"
            }
        }

        layout.addView(statusText)
        layout.addView(btnStart)
        setContentView(layout)
    }
}
