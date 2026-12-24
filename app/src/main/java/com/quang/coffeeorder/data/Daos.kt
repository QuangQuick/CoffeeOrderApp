package com.quang.coffeeorder.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** DAO cho bảng users. */
@Dao
interface UserDao {
    /** Thêm tài khoản, trả về id vừa tạo. */
    @Insert suspend fun insert(user: User): Long
    /** Xóa tài khoản. */
    @Delete suspend fun delete(user: User)
    /** Tìm tài khoản theo tên đăng nhập (dùng cho đăng nhập và kiểm tra trùng). */
    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun findByUsername(username: String): User?
    /** Luồng danh sách người dùng theo vai trò; tự phát lại khi dữ liệu đổi. */
    @Query("SELECT * FROM users WHERE role = :role ORDER BY full_name")
    fun observeByRole(role: Role): Flow<List<User>>
    /** Đếm số tài khoản (dùng để biết CSDL đã có dữ liệu mẫu chưa). */
    @Query("SELECT COUNT(*) FROM users") suspend fun count(): Int
}

/** DAO cho bảng categories. */
@Dao
interface CategoryDao {
    /** Thêm danh mục. */
    @Insert suspend fun insert(category: Category): Long
    /** Cập nhật danh mục. */
    @Update suspend fun update(category: Category)
    /** Xóa danh mục (lỗi ràng buộc nếu còn món thuộc danh mục). */
    @Delete suspend fun delete(category: Category)
    /** Luồng tất cả danh mục, sắp xếp theo tên. */
    @Query("SELECT * FROM categories ORDER BY name") fun observeAll(): Flow<List<Category>>
}

/** DAO cho bảng products. */
@Dao
interface ProductDao {
    /** Thêm món. */
    @Insert suspend fun insert(product: Product): Long
    /** Cập nhật món. */
    @Update suspend fun update(product: Product)
    /** Xóa món (lỗi ràng buộc nếu món đã nằm trong đơn hàng). */
    @Delete suspend fun delete(product: Product)
    /** Luồng tất cả món, sắp xếp theo tên. */
    @Query("SELECT * FROM products ORDER BY name") fun observeAll(): Flow<List<Product>>
}

/** DAO cho bảng dining_tables. */
@Dao
interface TableDao {
    /** Thêm bàn. */
    @Insert suspend fun insert(table: DiningTable): Long
    /** Cập nhật bàn. */
    @Update suspend fun update(table: DiningTable)
    /** Xóa bàn. */
    @Delete suspend fun delete(table: DiningTable)
    /** Luồng tất cả bàn, sắp xếp theo số bàn. */
    @Query("SELECT * FROM dining_tables ORDER BY table_number")
    fun observeAll(): Flow<List<DiningTable>>
    /** Đổi trạng thái bàn (trống / đang có khách). */
    @Query("UPDATE dining_tables SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: TableStatus)
}

/** DAO cho bảng orders và order_items. Là abstract class vì có hàm @Transaction cần phần thân. */
@Dao
abstract class OrderDao {
    /** Thêm đơn hàng, trả về id đơn. */
    @Insert abstract suspend fun insertOrder(order: Order): Long
    /** Thêm nhiều dòng chi tiết đơn. */
    @Insert abstract suspend fun insertItems(items: List<OrderItem>)
    /** Cập nhật đơn (đổi trạng thái, gán nhân viên). */
    @Update abstract suspend fun update(order: Order)

    /** Lấy một đơn theo id. */
    @Query("SELECT * FROM orders WHERE id = :id")
    abstract suspend fun getById(id: Long): Order?

    /**
     * Lưu đơn và các dòng chi tiết trong cùng một transaction:
     * nếu một bước lỗi thì toàn bộ được hoàn tác, không để lại đơn dở dang.
     */
    @Transaction
    open suspend fun placeOrder(order: Order, items: List<OrderItem>): Long {
        val id = insertOrder(order)
        insertItems(items.map { it.copy(orderId = id) })
        return id
    }

    /** Luồng đơn của một khách (mới nhất trước), kèm chi tiết. */
    @Transaction
    @Query("SELECT * FROM orders WHERE customer_id = :customerId ORDER BY created_at DESC")
    abstract fun observeByCustomer(customerId: Long): Flow<List<OrderWithItems>>

    /** Luồng toàn bộ đơn (dành cho nhân viên), mới nhất trước. */
    @Transaction
    @Query("SELECT * FROM orders ORDER BY created_at DESC")
    abstract fun observeAll(): Flow<List<OrderWithItems>>

    /** Tổng doanh thu của các đơn đã thanh toán (PAID) trong khoảng thời gian. */
    @Query("SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE status = 'PAID' AND created_at BETWEEN :fromTime AND :toTime")
    abstract suspend fun revenue(fromTime: Long, toTime: Long): Long

    /** Doanh thu gom nhóm theo ngày hoặc tháng (định dạng ngày truyền qua tham số fmt của strftime). */
    @Query(
        "SELECT strftime(:fmt, created_at / 1000, 'unixepoch', 'localtime') AS label, " +
            "SUM(total_amount) AS total, COUNT(*) AS cnt FROM orders " +
            "WHERE status = 'PAID' AND created_at BETWEEN :fromTime AND :toTime " +
            "GROUP BY label ORDER BY MIN(created_at) DESC"
    )
    abstract suspend fun revenueRows(fmt: String, fromTime: Long, toTime: Long): List<RevenueRow>
}
