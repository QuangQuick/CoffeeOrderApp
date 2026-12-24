package com.quang.coffeeorder.ui.customer

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.quang.coffeeorder.R
import com.quang.coffeeorder.data.DiningTable
import com.quang.coffeeorder.data.OrderType
import com.quang.coffeeorder.data.TableStatus
import com.quang.coffeeorder.databinding.FragmentCartBinding
import com.quang.coffeeorder.databinding.ItemCartBinding
import com.quang.coffeeorder.domain.CartItem
import com.quang.coffeeorder.ui.BindingAdapter
import com.quang.coffeeorder.ui.OrderViewModel
import com.quang.coffeeorder.ui.SessionViewModel
import com.quang.coffeeorder.ui.collectFlow
import com.quang.coffeeorder.ui.loadProduct
import com.quang.coffeeorder.ui.toast
import com.quang.coffeeorder.util.vnd
import kotlinx.coroutines.launch

/** Màn hình Giỏ hàng: chỉnh số lượng, chọn ăn tại chỗ (chọn bàn trống) hoặc mang đi, ghi chú và đặt món. */
class CartFragment : Fragment(R.layout.fragment_cart) {
    private val session: SessionViewModel by activityViewModels()
    private val vm: OrderViewModel by viewModels()
    /** Các bàn đang trống, dùng cho Spinner chọn bàn. */
    private var freeTables: List<DiningTable> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentCartBinding.bind(view)
        val cart = session.cart

        val adapter = BindingAdapter<CartItem, ItemCartBinding>(ItemCartBinding::inflate) { ib, ci ->
            ib.ivImage.loadProduct(ci.product.imageUri)
            ib.tvName.text = ci.product.name
            ib.tvPrice.text = "${ci.product.price.vnd()} × ${ci.quantity} = ${ci.getSubtotal().vnd()}"
            ib.tvQty.text = ci.quantity.toString()
            ib.btnMinus.setOnClickListener { cart.updateQuantity(ci.product.id, ci.quantity - 1) }
            ib.btnPlus.setOnClickListener { cart.updateQuantity(ci.product.id, ci.quantity + 1) }
            ib.btnRemove.setOnClickListener { cart.removeItem(ci.product.id) }
        }
        b.rvCart.layoutManager = LinearLayoutManager(requireContext())
        b.rvCart.adapter = adapter

        cart.items.observe(viewLifecycleOwner) { items ->
            adapter.submitList(items)
            b.tvEmpty.isVisible = items.isEmpty()
            b.tvTotal.text = "Tổng: ${cart.getTotal().vnd()}"
            b.btnOrder.isEnabled = items.isNotEmpty()
        }

        collectFlow(vm.tables) { all ->
            freeTables = all.filter { it.status == TableStatus.AVAILABLE }
            b.spTable.adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                freeTables.map { "Bàn ${it.tableNumber} (${it.capacity} chỗ)" }
            )
        }

        b.rgType.setOnCheckedChangeListener { _, checkedId ->
            b.spTable.isVisible = checkedId == R.id.rbDineIn
        }

        b.btnOrder.setOnClickListener {
            val user = session.user ?: return@setOnClickListener
            val dineIn = b.rgType.checkedRadioButtonId == R.id.rbDineIn
            val table = if (dineIn) freeTables.getOrNull(b.spTable.selectedItemPosition) else null
            if (dineIn && table == null) {
                toast("Hiện không còn bàn trống, hãy chọn Mang đi")
                return@setOnClickListener
            }
            val items = cart.items.value.orEmpty()
            val note = b.etNote.text.toString()
            viewLifecycleOwner.lifecycleScope.launch {
                vm.placeOrder(user, items, if (dineIn) OrderType.DINE_IN else OrderType.TAKE_AWAY, table, note)
                cart.clear()
                b.etNote.text?.clear()
                toast("Đặt món thành công! Xem tại mục Đơn của tôi")
            }
        }
    }
}
