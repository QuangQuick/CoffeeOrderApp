package com.quang.coffeeorder

import android.app.Application
import com.quang.coffeeorder.data.AppDatabase
import com.quang.coffeeorder.data.MenuRepository
import com.quang.coffeeorder.data.MenuRepositoryImpl
import com.quang.coffeeorder.data.OrderRepository
import com.quang.coffeeorder.data.OrderRepositoryImpl
import com.quang.coffeeorder.data.UserRepository
import com.quang.coffeeorder.data.UserRepositoryImpl
import com.quang.coffeeorder.data.seedIfEmpty
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Lớp Application: khởi tạo cơ sở dữ liệu và các Repository (dạng service locator đơn giản)
 * và nạp dữ liệu mẫu ở lần chạy đầu tiên.
 */
class CoffeeApp : Application() {
    /** Cơ sở dữ liệu Room, khởi tạo lười (lazy) ở lần dùng đầu tiên. */
    val db: AppDatabase by lazy { AppDatabase.build(this) }
    val userRepo: UserRepository by lazy { UserRepositoryImpl(db.userDao()) }
    val menuRepo: MenuRepository by lazy { MenuRepositoryImpl(db.categoryDao(), db.productDao(), db.tableDao()) }
    val orderRepo: OrderRepository by lazy { OrderRepositoryImpl(db.orderDao(), db.tableDao()) }

    /** Nạp dữ liệu mẫu ở luồng IO để không chặn giao diện khi khởi động. */
    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { seedIfEmpty(db) }
    }
}
