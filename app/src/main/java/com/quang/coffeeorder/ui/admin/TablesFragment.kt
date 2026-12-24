package com.quang.coffeeorder.ui.admin

import android.os.Bundle
import android.text.InputType
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.quang.coffeeorder.R
import com.quang.coffeeorder.data.DiningTable
import com.quang.coffeeorder.data.TableStatus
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

/** Quản lý bàn (quản trị viên): thêm, sửa, xóa; không xóa được bàn đang có khách. */
class TablesFragment : Fragment(R.layout.fragment_manage_list) {
    private val vm: AdminViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentManageListBinding.bind(view)
        b.tvEmpty.text = "Chưa có bàn nào"

        val adapter = BindingAdapter<DiningTable, ItemManageBinding>(ItemManageBinding::inflate) { ib, t ->
            ib.tvTitle.text = "Bàn ${t.tableNumber}"
            val status = if (t.status == TableStatus.AVAILABLE) "Trống" else "Đang có khách"
            ib.tvSubtitle.text = "${t.capacity} chỗ · $status"
            ib.btnEdit.setOnClickListener { showEditor(t) }
            ib.btnDelete.setOnClickListener {
                requireContext().confirm("Xóa bàn ${t.tableNumber}?", "Xóa") {
                    viewLifecycleOwner.lifecycleScope.launch {
                        if (!vm.deleteTable(t)) toast("Không xóa được bàn đang có khách")
                    }
                }
            }
        }
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter
        b.fabAdd.setOnClickListener { showEditor(null) }

        collectFlow(vm.tables) {
            adapter.submitList(it)
            b.tvEmpty.isVisible = it.isEmpty()
        }
    }

    /** Hộp thoại thêm/sửa bàn (số bàn và sức chứa phải là số dương). */
    private fun showEditor(existing: DiningTable?) {
        requireContext().showForm(
            if (existing == null) "Thêm bàn" else "Sửa bàn",
            listOf(
                Field("Số bàn", existing?.tableNumber?.toString().orEmpty(), InputType.TYPE_CLASS_NUMBER),
                Field("Sức chứa (số chỗ)", existing?.capacity?.toString().orEmpty(), InputType.TYPE_CLASS_NUMBER)
            )
        ) { v ->
            val number = v[0].toIntOrNull()
            val capacity = v[1].toIntOrNull()
            if (number == null || number <= 0 || capacity == null || capacity <= 0) {
                toast("Số bàn và sức chứa phải là số lớn hơn 0")
                return@showForm
            }
            viewLifecycleOwner.lifecycleScope.launch {
                val table = DiningTable(
                    id = existing?.id ?: 0,
                    tableNumber = number,
                    capacity = capacity,
                    status = existing?.status ?: TableStatus.AVAILABLE
                )
                if (!vm.saveTable(table)) toast("Số bàn đã tồn tại")
            }
        }
    }
}
