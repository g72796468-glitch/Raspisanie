package com.example.schedule5v

import android.app.Activity
import android.content.Intent
import android.os.Bundle

class WidgetActionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ScheduleWidgetProvider.refreshAll(this)
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
