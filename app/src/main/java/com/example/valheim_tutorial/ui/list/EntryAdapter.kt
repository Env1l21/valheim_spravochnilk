package com.example.valheim_tutorial.ui.list

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.valheim_tutorial.data.Entry
import com.example.valheim_tutorial.databinding.ItemEntryBinding
import com.example.valheim_tutorial.ui.UiUtils

class EntryAdapter(
    private var items: List<Entry>,
    private val onClick: (Entry) -> Unit
) : RecyclerView.Adapter<EntryAdapter.EntryViewHolder>() {

    fun submitList(newItems: List<Entry>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EntryViewHolder {
        val binding = ItemEntryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return EntryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: EntryViewHolder, position: Int) = holder.bind(items[position])

    override fun getItemCount(): Int = items.size

    inner class EntryViewHolder(private val binding: ItemEntryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(entry: Entry) {
            binding.entryName.text = entry.name
            binding.entryType.text = UiUtils.typeLabel(entry.type)
            binding.entrySummary.text = entry.summary
            UiUtils.loadImage(binding.entryImage, entry.imageKey)
            binding.root.setOnClickListener { onClick(entry) }
        }
    }
}
