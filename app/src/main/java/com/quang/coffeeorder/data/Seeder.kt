package com.quang.coffeeorder.data

import com.quang.coffeeorder.util.sha256

/** Tạo dữ liệu mẫu ở lần chạy đầu tiên để có thể demo ngay. */
suspend fun seedIfEmpty(db: AppDatabase) {
    if (db.userDao().count() > 0) return

    val users = db.userDao()
    users.insert(User(username = "admin", passwordHash = "admin123".sha256(), fullName = "Quản trị viên", phone = "0900000001", role = Role.ADMIN))
    users.insert(User(username = "nhanvien", passwordHash = "nhanvien123".sha256(), fullName = "Nhân viên Lan", phone = "0900000002", role = Role.STAFF))
    users.insert(User(username = "khach", passwordHash = "khach123".sha256(), fullName = "Khách Minh", phone = "0900000003", role = Role.CUSTOMER))

    val cat = db.categoryDao()
    val coffee = cat.insert(Category(name = "Cà phê", description = "Cà phê pha phin và pha máy"))
    val tea = cat.insert(Category(name = "Trà", description = "Trà trái cây, trà sữa"))
    val smoothie = cat.insert(Category(name = "Sinh tố & Nước ép"))
    val cake = cat.insert(Category(name = "Bánh ngọt"))

    val p = db.productDao()
    p.insert(Product(categoryId = coffee, name = "Cà phê đen", description = "Cà phê phin truyền thống", price = 25000))
    p.insert(Product(categoryId = coffee, name = "Cà phê sữa", description = "Đậm vị, béo ngậy", price = 29000))
    p.insert(Product(categoryId = coffee, name = "Bạc xỉu", description = "Nhiều sữa, ít cà phê", price = 32000))
    p.insert(Product(categoryId = coffee, name = "Cappuccino", description = "Espresso và bọt sữa", price = 45000))
    p.insert(Product(categoryId = tea, name = "Trà đào cam sả", description = "Thanh mát, giải nhiệt", price = 42000))
    p.insert(Product(categoryId = tea, name = "Trà sữa trân châu", description = "Trân châu đen dẻo", price = 38000))
    p.insert(Product(categoryId = tea, name = "Trà vải", price = 40000, isAvailable = false))
    p.insert(Product(categoryId = smoothie, name = "Sinh tố bơ", description = "Bơ sáp xay sữa", price = 45000))
    p.insert(Product(categoryId = smoothie, name = "Nước ép cam", description = "Cam tươi vắt", price = 35000))
    p.insert(Product(categoryId = cake, name = "Bánh tiramisu", description = "Vị cà phê, phô mai", price = 49000))
    p.insert(Product(categoryId = cake, name = "Bánh croissant", description = "Nướng giòn mỗi sáng", price = 30000))

    val t = db.tableDao()
    for (i in 1..8) t.insert(DiningTable(tableNumber = i, capacity = if (i <= 4) 2 else 4))
}
