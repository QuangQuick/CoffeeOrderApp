package com.quang.coffeeorder.data

import com.quang.coffeeorder.domain.CartItem
import com.quang.coffeeorder.util.sha256
import kotlinx.coroutines.flow.Flow

// ---------------------------------------------------------------- User
/** Hợp đồng truy cập dữ liệu người dùng. ViewModel chỉ phụ thuộc interface này, không biết đến Room. */
interface UserRepository {
    /** Kiểm tra tên đăng nhập và mật khẩu; trả về User nếu đúng, null nếu sai. */
    suspend fun login(username: String, password: String): User?
    /** @return false nếu tên đăng nhập đã tồn tại. */
    suspend fun register(fullName: String, phone: String, username: String, password: String, role: Role = Role.CUSTOMER): Boolean
    /** Luồng danh sách nhân viên, tự cập nhật khi dữ liệu thay đổi. */
    fun observeStaff(): Flow<List<User>>
    /** Xóa tài khoản. */
    suspend fun delete(user: User)
}

/** Cài đặt UserRepository bằng Room (UserDao). Mật khẩu được băm SHA-256 trước khi so sánh hoặc lưu. */
class UserRepositoryImpl(private val dao: UserDao) : UserRepository {
    /** Tìm theo tên đăng nhập rồi so khớp mã băm mật khẩu. */
    override suspend fun login(username: String, password: String): User? =
        dao.findByUsername(username.trim())?.takeIf { it.passwordHash == password.sha256() }

    /** Kiểm tra trùng tên đăng nhập rồi lưu tài khoản mới (mật khẩu đã băm). */
    override suspend fun register(fullName: String, phone: String, username: String, password: String, role: Role): Boolean {
        if (dao.findByUsername(username.trim()) != null) return false
        dao.insert(
            User(
                username = username.trim(),
                passwordHash = password.sha256(),
                fullName = fullName.trim(),
                phone = phone.trim(),
                role = role
            )
        )
        return true
    }

    override fun observeStaff(): Flow<List<User>> = dao.observeByRole(Role.STAFF)
    override suspend fun delete(user: User) = dao.delete(user)
}

// ---------------------------------------------------------------- Menu
/** Hợp đồng truy cập dữ liệu thực đơn: danh mục, món và bàn. */
interface MenuRepository {
    /** Luồng danh mục. */
    fun observeCategories(): Flow<List<Category>>
    /** Luồng danh sách món. */
    fun observeProducts(): Flow<List<Product>>
    /** Luồng danh sách bàn. */
    fun observeTables(): Flow<List<DiningTable>>
    /** Thêm mới (id = 0) hoặc cập nhật danh mục. Trả về false nếu vi phạm ràng buộc (trùng tên). */
    suspend fun saveCategory(category: Category): Boolean
    /** Xóa danh mục; trả về false nếu danh mục còn món. */
    suspend fun deleteCategory(category: Category): Boolean
    /** Thêm mới hoặc cập nhật món. */
    suspend fun saveProduct(product: Product): Boolean
    /** Xóa món; trả về false nếu món đã nằm trong đơn hàng. */
    suspend fun deleteProduct(product: Product): Boolean
    /** Thêm mới hoặc cập nhật bàn; trả về false nếu trùng số bàn. */
    suspend fun saveTable(table: DiningTable): Boolean
    /** Không cho xóa bàn đang có khách. */
    suspend fun deleteTable(table: DiningTable): Boolean
}

/** Cài đặt MenuRepository bằng Room (CategoryDao, ProductDao, TableDao). */
class MenuRepositoryImpl(
    private val categoryDao: CategoryDao,
    private val productDao: ProductDao,
    private val tableDao: TableDao
) : MenuRepository {
    override fun observeCategories() = categoryDao.observeAll()
    override fun observeProducts() = productDao.observeAll()
    override fun observeTables() = tableDao.observeAll()

    // runCatching: bắt lỗi ràng buộc (trùng tên, còn khóa ngoại tham chiếu) và trả về false.
    override suspend fun saveCategory(category: Category): Boolean = runCatching {
        if (category.id == 0L) categoryDao.insert(category) else categoryDao.update(category)
    }.isSuccess

    override suspend fun deleteCategory(category: Category): Boolean =
        runCatching { categoryDao.delete(category) }.isSuccess

    override suspend fun saveProduct(product: Product): Boolean = runCatching {
        if (product.id == 0L) productDao.insert(product) else productDao.update(product)
    }.isSuccess

    override suspend fun deleteProduct(product: Product): Boolean =
        runCatching { productDao.delete(product) }.isSuccess

    override suspend fun saveTable(table: DiningTable): Boolean = runCatching {
        if (table.id == 0L) tableDao.insert(table) else tableDao.update(table)
    }.isSuccess

    override suspend fun deleteTable(table: DiningTable): Boolean {
        if (table.status == TableStatus.OCCUPIED) return false
        return runCatching { tableDao.delete(table) }.isSuccess
    }
}

// ---------------------------------------------------------------- Order
/** Hợp đồng xử lý đơn hàng và thống kê doanh thu. */
interface OrderRepository {
    /**
     * Tạo đơn mới từ giỏ hàng: lưu Order + OrderItem trong một transaction,
     * đánh dấu bàn đang có khách nếu đơn ăn tại chỗ. Trả về id đơn.
     */
    suspend fun placeOrder(customer: User, items: List<CartItem>, type: OrderType, table: DiningTable?, note: String): Long
    /** Luồng đơn của một khách. */
    fun observeCustomerOrders(customerId: Long): Flow<List<OrderWithItems>>
    /** Luồng toàn bộ đơn (cho nhân viên). */
    fun observeAllOrders(): Flow<List<OrderWithItems>>
    /** Đổi trạng thái đơn nếu hợp lệ theo OrderStatus.canTransitionTo; trả về false nếu không hợp lệ. */
    suspend fun updateStatus(order: Order, newStatus: OrderStatus, staff: User): Boolean
    /** Tổng doanh thu (đơn đã thanh toán) trong khoảng thời gian. */
    suspend fun revenue(fromTime: Long, toTime: Long): Long
    /** Doanh thu theo từng ngày (byMonth = false) hoặc từng tháng (byMonth = true). */
    suspend fun revenueRows(byMonth: Boolean, fromTime: Long, toTime: Long): List<RevenueRow>
}

/** Cài đặt OrderRepository bằng Room (OrderDao, TableDao). */
class OrderRepositoryImpl(
    private val orderDao: OrderDao,
    private val tableDao: TableDao
) : OrderRepository {

    /**
     * Các bước: kiểm tra giỏ hàng/bàn → tính tổng tiền → tạo Order và OrderItem
     * (chụp lại đơn giá hiện tại) → lưu trong transaction → đánh dấu bàn OCCUPIED.
     */
    override suspend fun placeOrder(
        customer: User, items: List<CartItem>, type: OrderType, table: DiningTable?, note: String
    ): Long {
        require(items.isNotEmpty()) { "Giỏ hàng trống" }
        require(type == OrderType.TAKE_AWAY || table != null) { "Đơn ăn tại chỗ cần chọn bàn" }
        val now = System.currentTimeMillis()
        val order = Order(
            customerId = customer.id,
            tableId = if (type == OrderType.DINE_IN) table?.id else null,
            orderType = type,
            status = OrderStatus.PENDING,
            totalAmount = items.sumOf { it.getSubtotal() },
            note = note.ifBlank { null },
            createdAt = now,
            updatedAt = now
        )
        val orderItems = items.map {
            OrderItem(orderId = 0, productId = it.product.id, quantity = it.quantity, unitPrice = it.product.price)
        }
        val id = orderDao.placeOrder(order, orderItems)
        if (type == OrderType.DINE_IN) table?.let { tableDao.setStatus(it.id, TableStatus.OCCUPIED) }
        return id
    }

    override fun observeCustomerOrders(customerId: Long) = orderDao.observeByCustomer(customerId)
    override fun observeAllOrders() = orderDao.observeAll()

    /**
     * Đọc lại đơn từ CSDL (tránh dữ liệu cũ), kiểm tra chuyển trạng thái hợp lệ, cập nhật,
     * gán nhân viên xử lý lần đầu; khi đơn PAID/CANCELLED thì trả bàn về trạng thái trống.
     */
    override suspend fun updateStatus(order: Order, newStatus: OrderStatus, staff: User): Boolean {
        val current = orderDao.getById(order.id) ?: return false
        if (!current.status.canTransitionTo(newStatus)) return false
        orderDao.update(
            current.copy(
                status = newStatus,
                staffId = current.staffId ?: staff.id,
                updatedAt = System.currentTimeMillis()
            )
        )
        if (newStatus == OrderStatus.PAID || newStatus == OrderStatus.CANCELLED) {
            current.tableId?.let { tableDao.setStatus(it, TableStatus.AVAILABLE) }
        }
        return true
    }

    override suspend fun revenue(fromTime: Long, toTime: Long) = orderDao.revenue(fromTime, toTime)

    override suspend fun revenueRows(byMonth: Boolean, fromTime: Long, toTime: Long) =
        orderDao.revenueRows(if (byMonth) "%m/%Y" else "%d/%m/%Y", fromTime, toTime)
}
