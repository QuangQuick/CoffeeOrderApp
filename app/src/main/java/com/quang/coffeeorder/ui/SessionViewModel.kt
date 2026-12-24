package com.quang.coffeeorder.ui

import androidx.lifecycle.ViewModel
import com.quang.coffeeorder.data.User
import com.quang.coffeeorder.domain.Cart

/** Giữ người dùng đang đăng nhập và giỏ hàng, dùng chung cho toàn Activity. */
class SessionViewModel : ViewModel() {
    /** Người dùng đang đăng nhập (null nếu chưa đăng nhập). */
    var user: User? = null
    /** Giỏ hàng của phiên hiện tại. */
    val cart = Cart()

    /** Xóa phiên đăng nhập và làm trống giỏ hàng. */
    fun logout() {
        user = null
        cart.clear()
    }
}
