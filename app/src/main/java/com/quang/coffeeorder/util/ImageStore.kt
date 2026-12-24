package com.quang.coffeeorder.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

/** Sao chép ảnh người dùng chọn vào bộ nhớ trong của app để không phụ thuộc quyền truy cập thư viện ảnh. */
object ImageStore {
    /**
     * Sao chép ảnh từ Uri (thư viện ảnh) vào thư mục images/ của app.
     * Trả về đường dẫn tệp mới, hoặc null nếu đọc/ghi lỗi.
     */
    fun copyToInternal(context: Context, uri: Uri): String? = runCatching {
        val dir = File(context.filesDir, "images").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.img")
        context.contentResolver.openInputStream(uri)!!.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        file.absolutePath
    }.getOrNull()

    /** Xóa tệp ảnh (bỏ qua nếu đường dẫn rỗng hoặc xóa lỗi). */
    fun delete(path: String?) {
        if (!path.isNullOrBlank()) runCatching { File(path).delete() }
    }
}
