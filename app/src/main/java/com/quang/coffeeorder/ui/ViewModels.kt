package com.quang.coffeeorder.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.quang.coffeeorder.CoffeeApp
import com.quang.coffeeorder.data.Category
import com.quang.coffeeorder.data.DiningTable
import com.quang.coffeeorder.data.Order
import com.quang.coffeeorder.data.OrderStatus
import com.quang.coffeeorder.data.OrderType
import com.quang.coffeeorder.data.OrderWithItems
import com.quang.coffeeorder.data.Product
import com.quang.coffeeorder.data.Role
import com.quang.coffeeorder.data.RevenueRow
import com.quang.coffeeorder.data.User
import com.quang.coffeeorder.domain.CartItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Lấy đối tượng CoffeeApp để truy cập các Repository. */
private fun AndroidViewModel.coffeeApp(): CoffeeApp = getApplication<CoffeeApp>()

/** ViewModel cho màn hình đăng nhập và đăng ký. */
class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = coffeeApp().userRepo

    /** Đăng nhập; trả về User hoặc null nếu sai thông tin. */
    suspend fun login(username: String, password: String): User? = repo.login(username, password)

    /** Đăng ký tài khoản khách hàng; trả về false nếu tên đăng nhập đã tồn tại. */
    suspend fun register(fullName: String, phone: String, username: String, password: String): Boolean =
        repo.register(fullName, phone, username, password, Role.CUSTOMER)
}

/**
 * ViewModel màn hình Thực đơn: giữ trạng thái lọc theo danh mục và từ khóa tìm kiếm.
 * Trạng thái lọc tách khỏi giao diện và tồn tại cùng Fragment đang hiển thị.
 */
class MenuViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = coffeeApp().menuRepo

    /** Danh mục dạng StateFlow để Fragment dựng các chip lọc. */
    val categories: StateFlow<List<Category>> =
        repo.observeCategories().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Danh mục đang chọn (null = tất cả). */
    val selectedCategory = MutableStateFlow<Long?>(null)
    /** Từ khóa tìm kiếm theo tên món. */
    val query = MutableStateFlow("")

    /** Danh sách món sau khi lọc: kết hợp dữ liệu CSDL, danh mục đang chọn và từ khóa. */
    val products: Flow<List<Product>> = combine(repo.observeProducts(), selectedCategory, query) { list, cat, q ->
        list.filter { p ->
            (cat == null || p.categoryId == cat) &&
                (q.isBlank() || p.name.contains(q.trim(), ignoreCase = true))
        }
    }
}

/** ViewModel cho đặt món, xem đơn và xử lý đơn. */
class OrderViewModel(application: Application) : AndroidViewModel(application) {
    private val orderRepo = coffeeApp().orderRepo
    private val menuRepo = coffeeApp().menuRepo

    /** Tất cả đơn hàng (nhân viên xem). */
    val allOrders: Flow<List<OrderWithItems>> = orderRepo.observeAllOrders()
    /** Danh sách bàn để khách chọn khi ăn tại chỗ. */
    val tables: Flow<List<DiningTable>> = menuRepo.observeTables()

    /** Đơn của một khách. */
    fun customerOrders(customerId: Long): Flow<List<OrderWithItems>> = orderRepo.observeCustomerOrders(customerId)

    /** Đặt món từ giỏ hàng. */
    suspend fun placeOrder(user: User, items: List<CartItem>, type: OrderType, table: DiningTable?, note: String): Long =
        orderRepo.placeOrder(user, items, type, table, note)

    /** Nhân viên đổi trạng thái đơn; trả về false nếu không hợp lệ. */
    suspend fun changeStatus(order: Order, newStatus: OrderStatus, staff: User): Boolean =
        orderRepo.updateStatus(order, newStatus, staff)
}

/** ViewModel cho các màn hình quản trị: món, danh mục, bàn, nhân viên, doanh thu. */
class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val menuRepo = coffeeApp().menuRepo
    private val userRepo = coffeeApp().userRepo
    private val orderRepo = coffeeApp().orderRepo

    val categories: Flow<List<Category>> = menuRepo.observeCategories()
    val products: Flow<List<Product>> = menuRepo.observeProducts()
    val staff: Flow<List<User>> = userRepo.observeStaff()
    val tables: Flow<List<DiningTable>> = menuRepo.observeTables()

    /**
     * Các thao tác thêm/sửa/xóa danh mục, món, bàn ủy quyền cho MenuRepository;
     * trả về false nếu vi phạm ràng buộc để giao diện báo lỗi thân thiện.
     */
    suspend fun saveCategory(c: Category) = menuRepo.saveCategory(c)
    suspend fun deleteCategory(c: Category) = menuRepo.deleteCategory(c)
    suspend fun saveProduct(p: Product) = menuRepo.saveProduct(p)
    suspend fun deleteProduct(p: Product) = menuRepo.deleteProduct(p)
    suspend fun saveTable(t: DiningTable) = menuRepo.saveTable(t)
    suspend fun deleteTable(t: DiningTable) = menuRepo.deleteTable(t)

    /** Tạo tài khoản nhân viên (vai trò STAFF). */
    suspend fun addStaff(fullName: String, phone: String, username: String, password: String): Boolean =
        userRepo.register(fullName, phone, username, password, Role.STAFF)

    /** Xóa tài khoản nhân viên. */
    suspend fun deleteStaff(user: User) = userRepo.delete(user)

    /** Doanh thu 30 ngày gần nhất (theo ngày) hoặc 12 tháng gần nhất (theo tháng). */
    suspend fun revenue(byMonth: Boolean): Pair<Long, List<RevenueRow>> {
        val now = System.currentTimeMillis()
        val from = now - (if (byMonth) 365L else 30L) * 24 * 3600 * 1000
        return orderRepo.revenue(from, now) to orderRepo.revenueRows(byMonth, from, now)
    }
}
