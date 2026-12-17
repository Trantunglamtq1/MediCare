package com.medicare.android.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MedicareErrorMessageTest {

    @Test
    fun specific409CodesAreNotShadowedByGenericConflictMessage() {
        val genericConflict = vietnameseErrorMessage(409, "CONFLICT")

        assertEquals(
            "Khung giờ khám này không còn trống.",
            vietnameseErrorMessage(409, "SHIFT_UNAVAILABLE"),
        )
        assertEquals(
            "Yêu cầu này đã được xử lý trước đó.",
            vietnameseErrorMessage(409, "IDEMPOTENCY_CONFLICT"),
        )
        assertEquals(
            "Lịch hẹn này đã được đặt cọc thành công trước đó.",
            vietnameseErrorMessage(409, "ALREADY_PAID"),
        )
        assertEquals(
            "Mã QR đặt cọc đã hết hạn. Vui lòng tạo mã QR mới.",
            vietnameseErrorMessage(409, "DEPOSIT_EXPIRED"),
        )
        assertNotEquals(genericConflict, vietnameseErrorMessage(409, "INVALID_STATE"))
    }

    @Test
    fun genericStatusFallbacksReturnVietnameseMessages() {
        assertEquals("Email này đã được đăng ký.", vietnameseErrorMessage(409, "EMAIL_CONFLICT"))
        assertEquals("Bạn không có quyền thực hiện thao tác này.", vietnameseErrorMessage(403, null))
        assertEquals("Không tìm thấy dữ liệu yêu cầu.", vietnameseErrorMessage(404, null))
        assertEquals("Hệ thống đang gặp sự cố. Vui lòng thử lại sau.", vietnameseErrorMessage(500, null))
    }
}
