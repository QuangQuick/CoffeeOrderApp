package com.quang.coffeeorder.data

import androidx.room.Embedded
import androidx.room.Relation

/** Một dòng chi tiết đơn kèm thông tin món (kết quả truy vấn quan hệ của Room). */
data class OrderItemWithProduct(
    @Embedded val item: OrderItem,
    @Relation(parentColumn = "product_id", entityColumn = "id")
    val product: Product
)

/**
 * Đơn hàng đầy đủ: đơn + các dòng chi tiết (kèm món) + bàn + khách đặt.
 * Room tự nạp các quan hệ nhờ @Relation nên không phải viết câu JOIN thủ công.
 */
data class OrderWithItems(
    @Embedded val order: Order,
    @Relation(parentColumn = "id", entityColumn = "order_id", entity = OrderItem::class)
    val items: List<OrderItemWithProduct>,
    @Relation(parentColumn = "table_id", entityColumn = "id")
    val table: DiningTable?,
    @Relation(parentColumn = "customer_id", entityColumn = "id")
    val customer: User?
)

/** Một dòng thống kê doanh thu: nhãn thời gian (ngày hoặc tháng), tổng tiền và số đơn đã thanh toán. */
data class RevenueRow(
    val label: String,
    val total: Long,
    val cnt: Int
)
