package com.example.expressivewidgets

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

class WidgetAddedActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Toast.makeText(this, R.string.widget_added, Toast.LENGTH_LONG).show()
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }
}
