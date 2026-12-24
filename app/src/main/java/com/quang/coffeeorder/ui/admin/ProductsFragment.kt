package com.quang.coffeeorder.ui.admin

import android.content.DialogInterface
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.quang.coffeeorder.R
import com.quang.coffeeorder.data.Category
import com.quang.coffeeorder.data.Product
import com.quang.coffeeorder.databinding.DialogProductBinding
import com.quang.coffeeorder.databinding.FragmentManageListBinding
import com.quang.coffeeorder.databinding.ItemManageBinding
import com.quang.coffeeorder.ui.AdminViewModel
import com.quang.coffeeorder.ui.BindingAdapter
import com.quang.coffeeorder.ui.collectFlow
import com.quang.coffeeorder.ui.confirm
import com.quang.coffeeorder.ui.loadProduct
import com.quang.coffeeorder.ui.toast
import com.quang.coffeeorder.util.ImageStore
import com.quang.coffeeorder.util.vnd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Dòng hiển thị: món kèm tên danh mục. */
private data class ProductRow(val product: Product, val categoryName: String)

/** Quản lý món (quản trị viên): danh sách, thêm, sửa, xóa, chọn ảnh, bật/tắt còn món. */
class ProductsFragment : Fragment(R.layout.fragment_manage_list) {
    private val vm: AdminViewModel by viewModels()
    private var categories: List<Category> = emptyList()

    // Trạng thái của hộp thoại thêm/sửa món đang mở
    private var dialogBinding: DialogProductBinding? = null
    private var originalImage: String? = null
    private var pendingImage: String? = null

    /** Bộ chọn ảnh của hệ thống: sao chép ảnh vào bộ nhớ trong (luồng IO) rồi xem trước trong hộp thoại. */
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            lifecycleScope.launch {
                val path = withContext(Dispatchers.IO) { ImageStore.copyToInternal(requireContext(), uri) }
                if (path == null) {
                    toast("Không đọc được ảnh")
                } else {
                    discardPendingImage()
                    pendingImage = path
                    dialogBinding?.ivPreview?.loadProduct(path)
                }
            }
        }
    }

    /** Xóa ảnh vừa chọn trong hộp thoại nếu chưa lưu (không đụng tới ảnh gốc của món). */
    private fun discardPendingImage() {
        if (pendingImage != originalImage) ImageStore.delete(pendingImage)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentManageListBinding.bind(view)
        b.tvEmpty.text = "Chưa có món nào"

        val adapter = BindingAdapter<ProductRow, ItemManageBinding>(ItemManageBinding::inflate) { ib, row ->
            val p = row.product
            ib.tvTitle.text = p.name
            ib.tvSubtitle.text = "${row.categoryName} · ${p.price.vnd()}" + if (p.isAvailable) "" else " · Tạm hết"
            ib.btnEdit.setOnClickListener { showDialog(p) }
            ib.btnDelete.setOnClickListener {
                requireContext().confirm("Xóa món \"${p.name}\"?", "Xóa") {
                    viewLifecycleOwner.lifecycleScope.launch {
                        if (vm.deleteProduct(p)) {
                            ImageStore.delete(p.imageUri)
                        } else {
                            toast("Món đã có trong đơn hàng nên không xóa được. Hãy tắt \"Còn món\" thay vì xóa.")
                        }
                    }
                }
            }
        }
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter
        b.fabAdd.setOnClickListener { showDialog(null) }

        collectFlow(combine(vm.products, vm.categories) { products, cats -> products to cats }) { (products, cats) ->
            categories = cats
            adapter.submitList(products.map { p -> ProductRow(p, cats.find { it.id == p.categoryId }?.name.orEmpty()) })
            b.tvEmpty.isVisible = products.isEmpty()
        }
    }

    /** Hộp thoại thêm/sửa món; kiểm tra tên và giá trước khi lưu, dọn ảnh thừa nếu hủy. */
    private fun showDialog(existing: Product?) {
        if (categories.isEmpty()) {
            toast("Hãy tạo danh mục trước")
            return
        }
        val d = DialogProductBinding.inflate(layoutInflater)
        dialogBinding = d
        originalImage = existing?.imageUri
        pendingImage = existing?.imageUri
        d.ivPreview.loadProduct(pendingImage)

        d.spCategory.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, categories.map { it.name }
        )
        if (existing != null) {
            d.etName.setText(existing.name)
            d.etDesc.setText(existing.description.orEmpty())
            d.etPrice.setText(existing.price.toString())
            d.swAvailable.isChecked = existing.isAvailable
            d.spCategory.setSelection(categories.indexOfFirst { it.id == existing.categoryId }.coerceAtLeast(0))
        }
        d.btnPickImage.setOnClickListener { pickImage.launch("image/*") }
        d.btnRemoveImage.setOnClickListener {
            discardPendingImage()
            pendingImage = null
            d.ivPreview.loadProduct(null)
        }

        var saved = false
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Thêm món" else "Sửa món")
            .setView(d.root)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Lưu", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val name = d.etName.text.toString().trim()
                val price = d.etPrice.text.toString().trim().toLongOrNull()
                d.tilName.error = if (name.isEmpty()) "Bắt buộc" else null
                d.tilPrice.error = if (price == null || price < 0) "Giá không hợp lệ" else null
                if (name.isEmpty() || price == null || price < 0) return@setOnClickListener

                val product = Product(
                    id = existing?.id ?: 0,
                    categoryId = categories[d.spCategory.selectedItemPosition].id,
                    name = name,
                    description = d.etDesc.text.toString().trim().ifBlank { null },
                    price = price,
                    imageUri = pendingImage,
                    isAvailable = d.swAvailable.isChecked
                )
                val oldImage = originalImage
                val newImage = pendingImage
                saved = true
                lifecycleScope.launch {
                    if (vm.saveProduct(product)) {
                        if (oldImage != newImage) ImageStore.delete(oldImage)
                    } else {
                        toast("Không lưu được món")
                    }
                }
                dialog.dismiss()
            }
        }
        dialog.setOnDismissListener {
            if (!saved) discardPendingImage()
            dialogBinding = null
        }
        dialog.show()
    }
}
