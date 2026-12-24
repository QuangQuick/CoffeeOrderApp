package com.quang.coffeeorder.data

/** Vai trò của người dùng: dùng để phân quyền và chọn màn hình chính sau khi đăng nhập. */
enum class Role { CUSTOMER, STAFF, ADMIN }

/** Hình thức nhận món của một đơn hàng (ăn tại chỗ hoặc mang đi). */
enum class OrderType(val label: String) {
    DINE_IN("Ăn tại chỗ"),
    TAKE_AWAY("Mang đi")
}

/** Trạng thái của bàn: trống hoặc đang có khách. */
enum class TableStatus { AVAILABLE, OCCUPIED }

/**
 * Vòng đời của đơn hàng: PENDING → CONFIRMED → PREPARING → COMPLETED → PAID,
 * và có thể chuyển sang CANCELLED khi đơn chưa hoàn thành.
 * Mọi quy tắc chuyển trạng thái được gom tại đây để các lớp khác không phải kiểm tra rời rạc.
 */
enum class OrderStatus(val label: String) {
    PENDING("Chờ xác nhận"),
    CONFIRMED("Đã xác nhận"),
    PREPARING("Đang chế biến"),
    COMPLETED("Hoàn thành"),
    PAID("Đã thanh toán"),
    CANCELLED("Đã hủy");

    /** Trạng thái kế tiếp trong luồng xử lý bình thường. */
    fun next(): OrderStatus? = when (this) {
        PENDING -> CONFIRMED
        CONFIRMED -> PREPARING
        PREPARING -> COMPLETED
        COMPLETED -> PAID
        else -> null
    }

    /** Tên nút hành động để chuyển sang trạng thái kế tiếp. */
    fun nextActionLabel(): String? = when (this) {
        PENDING -> "Xác nhận đơn"
        CONFIRMED -> "Bắt đầu chế biến"
        PREPARING -> "Hoàn thành"
        COMPLETED -> "Thanh toán"
        else -> null
    }

    /** Đơn chỉ được hủy khi chưa hoàn thành (chờ xác nhận, đã xác nhận, đang chế biến). */
    fun canCancel(): Boolean = this == PENDING || this == CONFIRMED || this == PREPARING

    /**
     * Kiểm tra việc chuyển sang trạng thái [target] có hợp lệ không:
     * chỉ cho đi tới trạng thái kế tiếp hoặc hủy đơn.
     */
    fun canTransitionTo(target: OrderStatus): Boolean =
        (target == CANCELLED && canCancel()) || target == next()

    /** Đơn còn đang được xử lý (chưa thanh toán và chưa bị hủy). */
    fun isActive(): Boolean = this != PAID && this != CANCELLED
}
