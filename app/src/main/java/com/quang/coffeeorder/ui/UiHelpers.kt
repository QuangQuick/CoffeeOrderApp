package com.quang.coffeeorder.ui

import android.content.Context
import android.text.InputType
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.dispose
import coil.load
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.quang.coffeeorder.R
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.File

/** Thu thập Flow theo vòng đời của view, tự dừng khi Fragment ẩn. */
fun <T> Fragment.collectFlow(flow: Flow<T>, block: (T) -> Unit) {
    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            flow.collect { block(it) }
        }
    }
}

/** Hiện thông báo ngắn (Toast). */
fun Fragment.toast(message: String) = Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()

/** Đặt tiêu đề thanh công cụ của Activity. */
fun Fragment.setTitle(title: String) {
    (activity as? AppCompatActivity)?.supportActionBar?.title = title
}

/** Đổi dp sang pixel theo mật độ màn hình. */
fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

/** Mô tả một ô nhập trong hộp thoại showForm (gợi ý, giá trị ban đầu, kiểu nhập, có bắt buộc không). */
data class Field(
    val hint: String,
    val value: String = "",
    val inputType: Int = InputType.TYPE_CLASS_TEXT,
    val required: Boolean = true
)

/** Hộp thoại nhập liệu nhanh gồm nhiều ô văn bản, có kiểm tra bắt buộc. */
fun Context.showForm(title: String, fields: List<Field>, positive: String = "Lưu", onSubmit: (List<String>) -> Unit) {
    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24), dp(8), dp(24), 0)
    }
    val inputs = fields.map { f ->
        val layout = TextInputLayout(this).apply { hint = f.hint }
        val edit = TextInputEditText(layout.context).apply {
            inputType = f.inputType
            setText(f.value)
        }
        layout.addView(edit)
        container.addView(
            layout,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        layout to edit
    }
    val dialog = MaterialAlertDialogBuilder(this)
        .setTitle(title)
        .setView(container)
        .setNegativeButton("Hủy", null)
        .setPositiveButton(positive, null)
        .create()
    dialog.setOnShowListener {
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            var valid = true
            inputs.forEachIndexed { index, pair ->
                val (layout, edit) = pair
                if (fields[index].required && edit.text.isNullOrBlank()) {
                    layout.error = "Bắt buộc"
                    valid = false
                } else {
                    layout.error = null
                }
            }
            if (valid) {
                onSubmit(inputs.map { it.second.text.toString().trim() })
                dialog.dismiss()
            }
        }
    }
    dialog.show()
}

/** Hộp thoại xác nhận Hủy / Đồng ý; gọi onYes khi người dùng đồng ý. */
fun Context.confirm(message: String, positive: String = "Đồng ý", onYes: () -> Unit) {
    MaterialAlertDialogBuilder(this)
        .setMessage(message)
        .setNegativeButton("Hủy", null)
        .setPositiveButton(positive) { _, _ -> onYes() }
        .show()
}

/** Hiển thị ảnh món từ đường dẫn file nội bộ; không có ảnh thì dùng hình ly cà phê mặc định. */
fun ImageView.loadProduct(path: String?) {
    if (path.isNullOrBlank() || !File(path).exists()) {
        dispose()
        setImageResource(R.drawable.ic_cup)
    } else {
        load(File(path)) {
            crossfade(true)
            placeholder(R.drawable.ic_cup)
            error(R.drawable.ic_cup)
        }
    }
}
