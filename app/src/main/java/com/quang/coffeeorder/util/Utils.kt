package com.quang.coffeeorder.util

import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val VN = Locale("vi", "VN")

/** Băm chuỗi bằng SHA-256 và trả về dạng hex (dùng để lưu mật khẩu). */
fun String.sha256(): String =
    MessageDigest.getInstance("SHA-256").digest(toByteArray()).joinToString("") { "%02x".format(it) }

/** Định dạng số tiền theo kiểu Việt Nam, ví dụ 45000 → "45.000đ". */
fun Long.vnd(): String = NumberFormat.getInstance(VN).format(this) + "đ"

/** Đổi mốc thời gian (epoch ms) sang chuỗi "HH:mm dd/MM/yyyy". */
fun Long.toDateTime(): String = SimpleDateFormat("HH:mm dd/MM/yyyy", VN).format(Date(this))
