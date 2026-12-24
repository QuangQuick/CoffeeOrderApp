package com.quang.coffeeorder.domain

import com.quang.coffeeorder.R
import com.quang.coffeeorder.data.Role
import com.quang.coffeeorder.data.User
import com.quang.coffeeorder.ui.Navigator
import com.quang.coffeeorder.ui.OrdersFragment
import com.quang.coffeeorder.ui.admin.CategoriesFragment
import com.quang.coffeeorder.ui.admin.ProductsFragment
import com.quang.coffeeorder.ui.admin.RevenueFragment
import com.quang.coffeeorder.ui.admin.StaffFragment
import com.quang.coffeeorder.ui.admin.TablesFragment
import com.quang.coffeeorder.ui.customer.CartFragment
import com.quang.coffeeorder.ui.customer.MenuFragment

/**
 * Lớp trừu tượng đại diện cho người dùng đã đăng nhập.
 * Mỗi vai trò kế thừa và cài đặt openHome() theo cách riêng (đa hình).
 */
abstract class Account(val user: User) {
    /** Tên vai trò hiển thị trên thanh tiêu đề. */
    abstract val roleTitle: String
    /** Mở màn hình chính theo vai trò: dựng thanh điều hướng và các Fragment tương ứng (đa hình). */
    abstract fun openHome(nav: Navigator)

    companion object {
        /** Factory: tạo đối tượng Account phù hợp với vai trò của user. */
        fun from(user: User): Account = when (user.role) {
            Role.CUSTOMER -> Customer(user)
            Role.STAFF -> Staff(user)
            Role.ADMIN -> Admin(user)
        }
    }
}

/** Khách hàng: các tab Thực đơn, Giỏ hàng, Đơn của tôi. */
class Customer(user: User) : Account(user) {
    override val roleTitle = "Khách hàng"
    override fun openHome(nav: Navigator) = nav.setupRoleNav(R.menu.menu_customer, R.id.nav_menu) { id ->
        when (id) {
            R.id.nav_menu -> MenuFragment()
            R.id.nav_cart -> CartFragment()
            R.id.nav_my_orders -> OrdersFragment.newInstance(staffMode = false)
            else -> null
        }
    }
}

/** Nhân viên: tab Đơn hàng (xử lý đơn). */
class Staff(user: User) : Account(user) {
    override val roleTitle = "Nhân viên"
    override fun openHome(nav: Navigator) = nav.setupRoleNav(R.menu.menu_staff, R.id.nav_staff_orders) { id ->
        when (id) {
            R.id.nav_staff_orders -> OrdersFragment.newInstance(staffMode = true)
            else -> null
        }
    }
}

/** Quản trị viên: các tab Món, Danh mục, Bàn, Nhân viên, Doanh thu. */
class Admin(user: User) : Account(user) {
    override val roleTitle = "Quản trị viên"
    override fun openHome(nav: Navigator) = nav.setupRoleNav(R.menu.menu_admin, R.id.nav_products) { id ->
        when (id) {
            R.id.nav_products -> ProductsFragment()
            R.id.nav_categories -> CategoriesFragment()
            R.id.nav_tables -> TablesFragment()
            R.id.nav_staff -> StaffFragment()
            R.id.nav_revenue -> RevenueFragment()
            else -> null
        }
    }
}
