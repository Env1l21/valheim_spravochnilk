package com.example.valheim_tutorial.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.widget.ImageView
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.EntryType

object UiUtils {
    private var assetImagesCache: List<String>? = null

    fun typeLabel(type: String): String = when (type) {
        EntryType.BIOME -> "Биом"
        EntryType.ITEM -> "Предмет"
        EntryType.CREATURE -> "Существо"
        EntryType.BOSS -> "Босс"
        EntryType.POI -> "Точка интереса"
        else -> type
    }

    fun categoryTitle(category: String): String = when (category) {
        EntryType.BIOME -> "Биомы"
        EntryType.ITEM -> "Предметы"
        EntryType.CREATURE -> "Существа"
        EntryType.BOSS -> "Боссы"
        EntryType.POI -> "Точки интереса"
        else -> "Записи"
    }

    fun loadImage(imageView: ImageView, imageKey: String) {
        val context = imageView.context
        val assetName = resolveAssetImage(context, imageKey)
        if (assetName != null) {
            try {
                context.assets.open("images/$assetName").use { input ->
                    val bitmap = BitmapFactory.decodeStream(input)
                    if (bitmap != null) {
                        imageView.setImageBitmap(bitmap)
                        return
                    }
                }
            } catch (_: Exception) {
            }
        }

        val resId = if (imageKey.isNotBlank()) {
            context.resources.getIdentifier(imageKey, "drawable", context.packageName)
        } else 0
        if (resId != 0) {
            imageView.setImageResource(resId)
        } else {
            imageView.setImageResource(R.drawable.ic_placeholder)
        }
    }

    private fun resolveAssetImage(context: Context, imageKey: String): String? {
        if (imageKey.isBlank()) return null
        val files = getAssetImages(context)
        val key = imageKey.trim()
        return files.firstOrNull { it.equals(key, ignoreCase = true) }
            ?: files.firstOrNull { nameWithoutExt(it).equals(key, ignoreCase = true) }
            ?: files.firstOrNull { normalize(nameWithoutExt(it)) == normalize(key) }
            ?: files.firstOrNull { normalize(nameWithoutExt(it)) == normalize(key).replace('_', ' ') }
    }

    private fun getAssetImages(context: Context): List<String> {
        assetImagesCache?.let { return it }
        val files = try {
            context.assets.list("images")?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        assetImagesCache = files
        return files
    }

    /** One column in portrait, two in landscape or on wide screens. */
    fun listLayoutManager(context: Context): androidx.recyclerview.widget.RecyclerView.LayoutManager {
        val wide = context.resources.configuration.screenWidthDp >= 600
        return if (wide) androidx.recyclerview.widget.GridLayoutManager(context, 2)
        else androidx.recyclerview.widget.LinearLayoutManager(context)
    }

    /** Spinner adapter with text in the app colors. */
    fun spinnerAdapter(context: Context, items: List<String>): android.widget.ArrayAdapter<String> =
        object : android.widget.ArrayAdapter<String>(context, android.R.layout.simple_spinner_item, items) {
            override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup) =
                super.getView(position, convertView, parent).also { tint(it) }

            override fun getDropDownView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup) =
                super.getDropDownView(position, convertView, parent).also {
                    tint(it)
                    it.setBackgroundColor(androidx.core.content.ContextCompat.getColor(context, R.color.valheim_card))
                }

            private fun tint(v: android.view.View) {
                (v as? android.widget.TextView)?.apply {
                    setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.valheim_text))
                    typeface = android.graphics.Typeface.SERIF
                    textSize = 13f
                }
            }
        }.apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

    /** Decodes a photo file scaled down to roughly [maxSize] px, so large camera shots do not use much memory. */
    fun decodeSampled(path: String, maxSize: Int): android.graphics.Bitmap? {
        if (!java.io.File(path).exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxSize && bounds.outHeight / (sample * 2) >= maxSize) sample *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun nameWithoutExt(name: String): String = name.substringBeforeLast('.')
    private fun normalize(s: String): String =
        s.lowercase().replace('ё', 'е').replace('_', ' ').replace('-', ' ').trim()
}
