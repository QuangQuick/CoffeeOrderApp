package com.quang.coffeeorder.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Cơ sở dữ liệu Room (SQLite) của ứng dụng gồm 6 bảng, phiên bản 1.
 * Room sinh mã cài đặt các DAO ở thời điểm biên dịch (KSP).
 */
@Database(
    entities = [User::class, Category::class, Product::class, DiningTable::class, Order::class, OrderItem::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun tableDao(): TableDao
    abstract fun orderDao(): OrderDao

    companion object {
        /** Tạo (hoặc mở) tệp CSDL coffee.db trong bộ nhớ riêng của ứng dụng. */
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "coffee.db").build()
    }
}
