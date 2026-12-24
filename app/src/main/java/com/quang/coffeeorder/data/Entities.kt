package com.quang.coffeeorder.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Bảng users: tài khoản của khách hàng, nhân viên và quản trị viên (phân biệt bằng cột role).
 * Tên đăng nhập là duy nhất; mật khẩu chỉ lưu dạng băm SHA-256, không lưu bản rõ.
 */
@Entity(tableName = "users", indices = [Index(value = ["username"], unique = true)])
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    @ColumnInfo(name = "full_name") val fullName: String,
    val phone: String,
    val role: Role,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

/** Bảng categories: danh mục món (cà phê, trà, bánh...). Tên danh mục là duy nhất. */
@Entity(tableName = "categories", indices = [Index(value = ["name"], unique = true)])
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String? = null
)

/**
 * Bảng products: món trong thực đơn.
 * Khóa ngoại category_id → categories (RESTRICT: không xóa danh mục còn món).
 * imageUri lưu đường dẫn ảnh trong bộ nhớ trong của app; isAvailable = false nghĩa là tạm hết món.
 */
@Entity(
    tableName = "products",
    foreignKeys = [ForeignKey(
        entity = Category::class,
        parentColumns = ["id"],
        childColumns = ["category_id"],
        onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index("category_id")]
)
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    val name: String,
    val description: String? = null,
    val price: Long,
    @ColumnInfo(name = "image_uri") val imageUri: String? = null,
    @ColumnInfo(name = "is_available") val isAvailable: Boolean = true
)

/** Bảng dining_tables: bàn trong quán. Đặt tên DiningTable để không trùng từ khóa TABLE của SQL. */
@Entity(tableName = "dining_tables", indices = [Index(value = ["table_number"], unique = true)])
data class DiningTable(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "table_number") val tableNumber: Int,
    val capacity: Int,
    val status: TableStatus = TableStatus.AVAILABLE
)

/**
 * Bảng orders: đơn đặt món.
 * customer_id → users (RESTRICT, giữ lịch sử đơn của khách),
 * staff_id → users (SET NULL, null khi chưa có nhân viên nhận),
 * table_id → dining_tables (SET NULL, null nếu đơn mang đi).
 * totalAmount là tổng tiền được tính sẵn khi đặt để thống kê doanh thu nhanh.
 */
@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(User::class, ["id"], ["customer_id"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(User::class, ["id"], ["staff_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(DiningTable::class, ["id"], ["table_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("customer_id"), Index("staff_id"), Index("table_id")]
)
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "customer_id") val customerId: Long,
    @ColumnInfo(name = "staff_id") val staffId: Long? = null,
    @ColumnInfo(name = "table_id") val tableId: Long? = null,
    @ColumnInfo(name = "order_type") val orderType: OrderType,
    val status: OrderStatus = OrderStatus.PENDING,
    @ColumnInfo(name = "total_amount") val totalAmount: Long,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Bảng order_items: từng dòng món trong một đơn.
 * Xóa đơn thì xóa các dòng (CASCADE); món đã được đặt thì không xóa được (RESTRICT).
 * unitPrice là đơn giá tại thời điểm đặt, tránh sai lệch khi giá món thay đổi sau này.
 */
@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(Order::class, ["id"], ["order_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Product::class, ["id"], ["product_id"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("order_id"), Index("product_id")]
)
data class OrderItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "order_id") val orderId: Long,
    @ColumnInfo(name = "product_id") val productId: Long,
    val quantity: Int,
    @ColumnInfo(name = "unit_price") val unitPrice: Long,
    val note: String? = null
)
