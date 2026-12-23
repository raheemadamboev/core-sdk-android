package xyz.teamgravity.coresdkandroid.android

import android.app.Activity
import android.os.Bundle
import android.widget.EditText

class TestActivity : Activity() {

    lateinit var field: EditText
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        field = EditText(this)
        setContentView(field)
    }
}
