package com.example.valheim_tutorial.ui.detail

import android.graphics.Typeface
import android.util.TypedValue
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.CraftItem

/** Builds the article cards ("плашки"): a titled block per section. */
object SectionCards {

    /** Stat keys used only for sorting/logic, never shown to the user. */
    private val hiddenStats = setOf("Порядок")

    fun add(
        container: LinearLayout,
        title: String,
        text: String,
        bodySize: Float,
        linkable: Boolean = true,
        onLink: (String) -> Unit = {}
    ) {
        if (text.isBlank()) return
        val context = container.context
        val dp = { v: Int ->
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), context.resources.displayMetrics).toInt()
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_valheim_card)
            setPadding(dp(12), dp(10), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }

        val titleView = TextView(context).apply {
            this.text = title
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.valheim_accent))
            textSize = bodySize + 3f
        }

        val bodyView = TextView(context).apply {
            typeface = Typeface.SERIF
            setTextColor(ContextCompat.getColor(context, R.color.valheim_text))
            textSize = bodySize
            setLineSpacing(dp(3).toFloat(), 1f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        }
        if (linkable) LinkTextParser.setLinkedText(bodyView, text, onLink) else bodyView.text = text

        card.addView(titleView)
        card.addView(bodyView)
        container.addView(card)
    }

    fun formatStats(stats: Map<String, String>): String =
        stats.filterKeys { it !in hiddenStats }
            .entries.joinToString("\n") { "• ${it.key}: ${it.value}" }

    fun formatItems(items: List<CraftItem>): String =
        items.joinToString("\n") { item ->
            val label = if (item.id.isNotBlank()) "[[${item.id}|${item.name}]]" else item.name
            val amount = if (item.amount.isNotBlank()) " × ${item.amount}" else ""
            "• $label$amount"
        }
}
