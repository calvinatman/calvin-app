package com.calvin.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.*
import java.io.File

class LaunchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val f = File(filesDir, "crash.txt")
        if (f.exists()) {
            val text = f.readText()
            f.delete()
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 64, 32, 32) }
            box.addView(TextView(this).apply { this.text = "Calvin crash hua. Ye screenshot bhejo:"; textSize = 18f })
            box.addView(TextView(this).apply { this.text = text.take(1500); textSize = 11f })
            box.addView(Button(this).apply {
                this.text = "Dobara try karo"
                setOnClickListener {
                    startActivity(Intent(this@LaunchActivity, MainActivity::class.java))
                    finish()
                }
            })
            setContentView(ScrollView(this).apply { addView(box) })
        } else {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }
}
