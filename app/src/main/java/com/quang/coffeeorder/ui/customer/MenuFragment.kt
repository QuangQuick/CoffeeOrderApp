package com.quang.coffeeorder.ui.customer

import android.os.Bundle
import android.view.View
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.quang.coffeeorder.R
import com.quang.coffeeorder.data.Category
import com.quang.coffeeorder.data.Product
import com.quang.coffeeorder.databinding.DialogProductDetailBinding
import com.quang.coffeeorder.databinding.FragmentMenuBinding
import com.quang.coffeeorder.databinding.ItemProductBinding
import com.quang.coffeeorder.ui.BindingAdapter
import com.quang.coffeeorder.ui.MenuViewModel
import com.quang.coffeeorder.ui.SessionViewModel
import com.quang.coffeeorder.ui.collectFlow
import com.quang.coffeeorder.ui.loadProduct
import com.quang.coffeeorder.ui.toast
import com.quang.coffeeorder.util.vnd

/** Màn hình Thực đơn của khách: tìm món, lọc theo danh mục (chip), bấm xem chi tiết, thêm vào giỏ. */
class MenuFragment : Fragment(R.layout.fragment_menu) {
    private val vm: MenuViewModel by viewModels()
    private val session: SessionViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentMenuBinding.bind(view)

        val adapter = BindingAdapter<Product, ItemProductBinding>(ItemProductBinding::inflate) { ib, p ->
            ib.ivImage.loadProduct(p.imageUri)
            ib.root.setOnClickListener { showDetail(p) }
            ib.tvName.text = p.name
            ib.tvDesc.text = p.description.orEmpty()
            ib.tvPrice.text = p.price.vnd()
            ib.btnAdd.isEnabled = p.isAvailable
            ib.btnAdd.text = if (p.isAvailable) "Thêm" else "Hết món"
            ib.btnAdd.setOnClickListener {
                session.cart.addItem(p)
                toast("Đã thêm ${p.name} vào giỏ")
            }
        }
        b.rvProducts.layoutManager = LinearLayoutManager(requireContext())
        b.rvProducts.adapter = adapter

        b.etSearch.setText(vm.query.value)
        b.etSearch.doAfterTextChanged { vm.query.value = it?.toString().orEmpty() }

        collectFlow(vm.categories) { buildChips(b, it) }
        collectFlow(vm.products) {
            adapter.submitList(it)
            b.tvEmpty.visibility = if (it.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    /** Hiện bảng chi tiết món (ảnh, mô tả, giá, chọn số lượng) dạng BottomSheet. */
    private fun showDetail(p: Product) {
        val d = DialogProductDetailBinding.inflate(layoutInflater)
        var qty = 1
        d.ivImage.loadProduct(p.imageUri)
        d.tvName.text = p.name
        d.tvPrice.text = p.price.vnd()
        d.tvDesc.text = p.description?.takeIf { it.isNotBlank() } ?: "Chưa có mô tả"

        fun refresh() {
            d.tvQty.text = qty.toString()
            d.btnAdd.text = if (p.isAvailable) "Thêm vào giỏ · ${(p.price * qty).vnd()}" else "Hết món"
        }
        refresh()
        d.btnAdd.isEnabled = p.isAvailable

        val sheet = BottomSheetDialog(requireContext())
        d.btnMinus.setOnClickListener { if (qty > 1) { qty--; refresh() } }
        d.btnPlus.setOnClickListener { if (qty < 99) { qty++; refresh() } }
        d.btnAdd.setOnClickListener {
            session.cart.addItem(p, qty)
            toast("Đã thêm $qty × ${p.name} vào giỏ")
            sheet.dismiss()
        }
        sheet.setContentView(d.root)
        sheet.show()
    }

    /** Dựng lại các chip danh mục mỗi khi danh sách danh mục thay đổi. */
    private fun buildChips(b: FragmentMenuBinding, categories: List<Category>) {
        b.chipGroup.removeAllViews()
        val entries = listOf<Pair<String, Long?>>("Tất cả" to null) + categories.map { it.name to it.id }
        entries.forEach { (label, id) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = vm.selectedCategory.value == id
                setOnClickListener { vm.selectedCategory.value = id }
            }
            b.chipGroup.addView(chip)
        }
    }
}
