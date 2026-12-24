package com.quang.coffeeorder.ui.admin

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.quang.coffeeorder.R
import com.quang.coffeeorder.data.Category
import com.quang.coffeeorder.databinding.FragmentManageListBinding
import com.quang.coffeeorder.databinding.ItemManageBinding
import com.quang.coffeeorder.ui.AdminViewModel
import com.quang.coffeeorder.ui.BindingAdapter
import com.quang.coffeeorder.ui.Field
import com.quang.coffeeorder.ui.collectFlow
import com.quang.coffeeorder.ui.confirm
import com.quang.coffeeorder.ui.showForm
import com.quang.coffeeorder.ui.toast
import kotlinx.coroutines.launch

/** Quản lý danh mục (quản trị viên): thêm, sửa, xóa; báo lỗi khi trùng tên hoặc còn món. */
class CategoriesFragment : Fragment(R.layout.fragment_manage_list) {
    private val vm: AdminViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentManageListBinding.bind(view)
        b.tvEmpty.text = "Chưa có danh mục nào"

        val adapter = BindingAdapter<Category, ItemManageBinding>(ItemManageBinding::inflate) { ib, c ->
            ib.tvTitle.text = c.name
            ib.tvSubtitle.text = c.description.orEmpty()
            ib.tvSubtitle.isVisible = !c.description.isNullOrBlank()
            ib.btnEdit.setOnClickListener { showEditor(c) }
            ib.btnDelete.setOnClickListener {
                requireContext().confirm("Xóa danh mục \"${c.name}\"?", "Xóa") {
                    viewLifecycleOwner.lifecycleScope.launch {
                        if (!vm.deleteCategory(c)) toast("Danh mục còn món, hãy xóa hoặc chuyển món trước")
                    }
                }
            }
        }
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter
        b.fabAdd.setOnClickListener { showEditor(null) }

        collectFlow(vm.categories) {
            adapter.submitList(it)
            b.tvEmpty.isVisible = it.isEmpty()
        }
    }

    /** Hộp thoại thêm/sửa danh mục. */
    private fun showEditor(existing: Category?) {
        requireContext().showForm(
            if (existing == null) "Thêm danh mục" else "Sửa danh mục",
            listOf(
                Field("Tên danh mục", existing?.name.orEmpty()),
                Field("Mô tả", existing?.description.orEmpty(), required = false)
            )
        ) { v ->
            viewLifecycleOwner.lifecycleScope.launch {
                val saved = vm.saveCategory(
                    Category(id = existing?.id ?: 0, name = v[0], description = v[1].ifBlank { null })
                )
                if (!saved) toast("Tên danh mục đã tồn tại")
            }
        }
    }
}
