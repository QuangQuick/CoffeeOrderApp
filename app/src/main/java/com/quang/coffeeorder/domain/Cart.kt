package com.quang.coffeeorder.domain

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.quang.coffeeorder.data.Product

/** Một dòng trong giỏ hàng: món và số lượng. */
data class CartItem(val product: Product, val quantity: Int) {
    /** Thành tiền của dòng = đơn giá × số lượng. */
    fun getSubtotal(): Long = product.price * quantity
}

/** Giỏ hàng tạm trong bộ nhớ, không lưu xuống CSDL. */
class Cart {
    private val _items = MutableLiveData<List<CartItem>>(emptyList())
    /** Danh sách mục trong giỏ dạng LiveData để giao diện tự cập nhật. */
    val items: LiveData<List<CartItem>> = _items

    /** Danh sách hiện tại (không null). */
    private fun current(): List<CartItem> = _items.value.orEmpty()

    /** Thêm món vào giỏ; nếu món đã có thì cộng dồn số lượng. */
    fun addItem(product: Product, qty: Int = 1) {
        val list = current()
        _items.value = if (list.any { it.product.id == product.id }) {
            list.map { if (it.product.id == product.id) it.copy(quantity = it.quantity + qty) else it }
        } else {
            list + CartItem(product, qty)
        }
    }

    /** Xóa hẳn một món khỏi giỏ. */
    fun removeItem(productId: Long) {
        _items.value = current().filter { it.product.id != productId }
    }

    /** Đặt số lượng mới cho món; số lượng ≤ 0 thì xóa món khỏi giỏ. */
    fun updateQuantity(productId: Long, qty: Int) {
        if (qty <= 0) {
            removeItem(productId)
        } else {
            _items.value = current().map { if (it.product.id == productId) it.copy(quantity = qty) else it }
        }
    }

    /** Tổng tiền của cả giỏ hàng. */
    fun getTotal(): Long = current().sumOf { it.getSubtotal() }

    /** Làm trống giỏ hàng (sau khi đặt món hoặc đăng xuất). */
    fun clear() {
        _items.value = emptyList()
    }
}
