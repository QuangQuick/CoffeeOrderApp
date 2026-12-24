package com.quang.coffeeorder.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding

/** ViewHolder chỉ giữ một ViewBinding. */
class BindingHolder<VB : ViewBinding>(val binding: VB) : RecyclerView.ViewHolder(binding.root)

/** Adapter dùng chung cho mọi danh sách: chỉ cần truyền hàm inflate và hàm bind. */
class BindingAdapter<T : Any, VB : ViewBinding>(
    private val inflate: (LayoutInflater, ViewGroup, Boolean) -> VB,
    private val onBind: (VB, T) -> Unit
) : ListAdapter<T, BindingHolder<VB>>(object : DiffUtil.ItemCallback<T>() {
    override fun areItemsTheSame(oldItem: T, newItem: T) = oldItem == newItem
    override fun areContentsTheSame(oldItem: T, newItem: T) = oldItem == newItem
}) {
    /** Tạo ViewHolder bằng hàm inflate của ViewBinding được truyền vào. */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BindingHolder<VB> =
        BindingHolder(inflate(LayoutInflater.from(parent.context), parent, false))

    /** Gọi hàm bind do Fragment cung cấp cho từng phần tử. */
    override fun onBindViewHolder(holder: BindingHolder<VB>, position: Int) =
        onBind(holder.binding, getItem(position))
}
