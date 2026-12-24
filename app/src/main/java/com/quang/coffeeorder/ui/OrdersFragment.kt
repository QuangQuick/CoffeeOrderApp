package com.quang.coffeeorder.ui

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.quang.coffeeorder.R
import com.quang.coffeeorder.data.OrderStatus
import com.quang.coffeeorder.data.OrderWithItems
import com.quang.coffeeorder.databinding.FragmentOrdersBinding
import com.quang.coffeeorder.databinding.ItemOrderBinding
import com.quang.coffeeorder.util.toDateTime
import com.quang.coffeeorder.util.vnd
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/**
 * Danh sách đơn hàng dùng chung:
 *  - staffMode = false: khách xem lịch sử và trạng thái đơn của mình
 *  - staffMode = true : nhân viên xem tất cả đơn, xác nhận / cập nhật trạng thái / hủy
 */
class OrdersFragment : Fragment(R.layout.fragment_orders) {
    private val vm: OrderViewModel by viewModels()
    private val session: SessionViewModel by activityViewModels()
    private val filter = MutableStateFlow(0)

    companion object {
        private const val ARG_STAFF = "staff"
        fun newInstance(staffMode: Boolean) = OrdersFragment().apply {
            arguments = bundleOf(ARG_STAFF to staffMode)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentOrdersBinding.bind(view)
        val user = session.user ?: return
        val staffMode = requireArguments().getBoolean(ARG_STAFF)

        val adapter = BindingAdapter<OrderWithItems, ItemOrderBinding>(ItemOrderBinding::inflate) { ib, w ->
            val o = w.order
            ib.tvTitle.text = "Đơn #${o.id} · ${o.status.label}"
            ib.tvInfo.text = buildString {
                append(o.createdAt.toDateTime())
                append(" · ").append(o.orderType.label)
                w.table?.let { append(" · Bàn ${it.tableNumber}") }
                if (staffMode) w.customer?.let { append("\nKhách: ${it.fullName} (${it.phone})") }
            }
            ib.tvItems.text = w.items.joinToString("\n") {
                "${it.item.quantity} × ${it.product.name} — ${(it.item.unitPrice * it.item.quantity).vnd()}"
            }
            ib.tvNote.isVisible = !o.note.isNullOrBlank()
            ib.tvNote.text = "Ghi chú: ${o.note}"
            ib.tvTotal.text = "Tổng: ${o.totalAmount.vnd()}"

            val next = o.status.next()
            ib.actions.isVisible = staffMode && o.status.isActive()
            ib.btnNext.isVisible = next != null
            ib.btnNext.text = o.status.nextActionLabel()
            ib.btnCancel.isVisible = o.status.canCancel()
            ib.btnNext.setOnClickListener {
                if (next != null) update(w, next, user)
            }
            ib.btnCancel.setOnClickListener {
                requireContext().confirm("Hủy đơn #${o.id}?", "Hủy đơn") {
                    update(w, OrderStatus.CANCELLED, user)
                }
            }
        }
        b.rvOrders.layoutManager = LinearLayoutManager(requireContext())
        b.rvOrders.adapter = adapter

        b.chipGroup.isVisible = staffMode
        b.chipGroup.setOnCheckedStateChangeListener { _, ids ->
            filter.value = when (ids.firstOrNull()) {
                R.id.chipNew -> 1
                R.id.chipActive -> 2
                R.id.chipDone -> 3
                else -> 0
            }
        }

        val source = if (staffMode) vm.allOrders else vm.customerOrders(user.id)
        collectFlow(combine(source, filter) { list, f ->
            list.filter {
                when (f) {
                    1 -> it.order.status == OrderStatus.PENDING
                    2 -> it.order.status == OrderStatus.CONFIRMED || it.order.status == OrderStatus.PREPARING
                    3 -> !it.order.status.isActive() || it.order.status == OrderStatus.COMPLETED
                    else -> true
                }
            }
        }) {
            adapter.submitList(it)
            b.tvEmpty.isVisible = it.isEmpty()
        }
    }

    /** Đổi trạng thái đơn trong coroutine và báo lỗi nếu chuyển không hợp lệ. */
    private fun update(w: OrderWithItems, status: OrderStatus, staff: com.quang.coffeeorder.data.User) {
        viewLifecycleOwner.lifecycleScope.launch {
            if (!vm.changeStatus(w.order, status, staff)) toast("Không thể chuyển trạng thái đơn này")
        }
    }
}
