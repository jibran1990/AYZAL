package com.ayzal.player.ui.longpress

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout

/**
 * Skip button view for intro/outro skipping.
 */
class SkipButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val button: Button

    init {
        LayoutInflater.from(context).inflate(R.layout.ayzaal_skip_button, this, true)
        button = findViewById(R.id.ayzaal_skip_button)
    }

    fun setText(text: String?) {
        button.text = text
    }

    fun setOnClickListener(listener: android.view.View.OnClickListener?) {
        button.setOnClickListener(listener)
    }

    fun setVisibility(visibility: Int) {
        button.visibility = visibility
    }
}