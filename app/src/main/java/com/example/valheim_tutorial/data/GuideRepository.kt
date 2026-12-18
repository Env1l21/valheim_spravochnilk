package com.example.valheim_tutorial.data

import android.content.Context
import com.google.gson.Gson
import java.io.InputStreamReader

object GuideRepository {
    @Volatile
    private var cached: List<Entry>? = null

    fun getAll(context: Context): List<Entry> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val input = context.assets.open("data/valheim.json")
            val data = InputStreamReader(input).use { reader ->
                Gson().fromJson(reader, GuideData::class.java)
            }
            val entries = data?.entries ?: emptyList()
            cached = entries
            return entries
        }
    }

    fun getById(context: Context, id: String): Entry? = getAll(context).find { it.id == id }

    fun getByType(context: Context, type: String): List<Entry> =
        getAll(context).filter { it.type == type }

    fun getByTypeAndBiome(context: Context, type: String, biomeId: String): List<Entry> =
        getAll(context).filter { it.type == type && biomeId in it.biomeIds }

    fun search(context: Context, query: String): List<Entry> =
        com.example.valheim_tutorial.domain.EntryFilter.search(getAll(context), query)

    fun getBiomes(context: Context): List<Entry> =
        getByType(context, EntryType.BIOME).sortedBy { it.stats["Порядок"]?.toIntOrNull() ?: 999 }

    fun getRandom(context: Context): Entry? = getAll(context).randomOrNull()

    fun getFavorites(context: Context, ids: Set<String>): List<Entry> {
        val order = ids.toList()
        val map = getAll(context).associateBy { it.id }
        return order.mapNotNull { map[it] }
    }
}
