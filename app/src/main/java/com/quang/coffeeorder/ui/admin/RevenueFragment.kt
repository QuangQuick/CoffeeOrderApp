package com.quang.coffeeorder.ui.admin

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.quang.coffeeorder.R
import com.quang.coffeeorder.data.RevenueRow
import com.quang.coffeeorder.databinding.FragmentRevenueBinding
import com.quang.coffeeorder.databinding.ItemRowBinding
import com.quang.coffeeorder.ui.AdminViewModel
import com.quang.coffeeorder.ui.BindingAdapter
import com.quang.coffeeorder.util.vnd
import kotlinx.coroutines.launch

/** Thống kê doanh thu: theo ngày (30 ngày gần nhất) hoặc theo tháng (12 tháng gần nhất). */
class RevenueFragment : Fragment(R.layout.fragment_revenue) {
    private val vm: AdminViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentRevenueBinding.bind(view)

        val adapter = BindingAdapter<RevenueRow, ItemRowBinding>(ItemRowBinding::inflate) { ib, r ->
            ib.tvLabel.text = "${r.label}  (${r.cnt} đơn)"
            ib.tvValue.text = r.total.vnd()
        }
        b.rvRows.layoutManager = LinearLayoutManager(requireContext())
        b.rvRows.adapter = adapter

        fun load(byMonth: Boolean) {
            viewLifecycleOwner.lifecycleScope.launch {
                val (total, rows) = vm.revenue(byMonth)
                val range = if (byMonth) "12 tháng gần nhất" else "30 ngày gần nhất"
                b.tvTotal.text = "Doanh thu $range\n${total.vnd()}"
                adapter.submitList(rows)
                b.tvEmpty.isVisible = rows.isEmpty()
            }
        }

        b.chipGroup.setOnCheckedStateChangeListener { _, ids ->
            load(ids.firstOrNull() == R.id.chipMonth)
        }
        load(false)
    }
}
