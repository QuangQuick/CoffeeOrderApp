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
import com.quang.coffeeorder.data.User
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

/** Quản lý tài khoản nhân viên (quản trị viên): xem danh sách, tạo mới, xóa. */
class StaffFragment : Fragment(R.layout.fragment_manage_list) {
    private val vm: AdminViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentManageListBinding.bind(view)
        b.tvEmpty.text = "Chưa có nhân viên nào"

        val adapter = BindingAdapter<User, ItemManageBinding>(ItemManageBinding::inflate) { ib, u ->
            ib.tvTitle.text = u.fullName
            ib.tvSubtitle.text = "@${u.username} · ${u.phone}"
            ib.btnEdit.isVisible = false
            ib.btnDelete.setOnClickListener {
                requireContext().confirm("Xóa tài khoản nhân viên \"${u.fullName}\"?", "Xóa") {
                    viewLifecycleOwner.lifecycleScope.launch { vm.deleteStaff(u) }
                }
            }
        }
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter
        b.fabAdd.setOnClickListener { showAddDialog() }

        collectFlow(vm.staff) {
            adapter.submitList(it)
            b.tvEmpty.isVisible = it.isEmpty()
        }
    }

    /** Hộp thoại tạo nhân viên; mật khẩu tối thiểu 6 ký tự, tên đăng nhập không trùng. */
    private fun showAddDialog() {
        requireContext().showForm(
            "Thêm nhân viên",
            listOf(
                Field("Họ tên"),
                Field("Số điện thoại", inputType = InputType.TYPE_CLASS_PHONE),
                Field("Tên đăng nhập"),
                Field("Mật khẩu", inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
            ),
            "Tạo"
        ) { v ->
            viewLifecycleOwner.lifecycleScope.launch {
                if (v[3].length < 6) {
                    toast("Mật khẩu tối thiểu 6 ký tự")
                } else if (!vm.addStaff(v[0], v[1], v[2], v[3])) {
                    toast("Tên đăng nhập đã tồn tại")
                }
            }
        }
    }
}
