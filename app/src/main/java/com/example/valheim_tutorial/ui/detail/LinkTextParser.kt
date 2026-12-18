package com.example.valheim_tutorial.ui.detail

import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.domain.LinkText

/** Shows article text in a TextView with [[id|label]] links made clickable. */
object LinkTextParser {

    fun setLinkedText(textView: TextView, raw: String, onClick: (String) -> Unit) {
        if (raw.isBlank()) {
            textView.text = "—"
            return
        }
        val parsed = LinkText.parse(raw)
        val spannable = SpannableString(parsed.text)
        for (link in parsed.links) {
            spannable.setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) = onClick(link.id)

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.color = ContextCompat.getColor(textView.context, R.color.valheim_accent_light)
                    ds.isUnderlineText = true
                }
            }, link.start, link.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        textView.text = spannable
        textView.movementMethod = LinkMovementMethod.getInstance()
        textView.highlightColor = android.graphics.Color.TRANSPARENT
    }
}
