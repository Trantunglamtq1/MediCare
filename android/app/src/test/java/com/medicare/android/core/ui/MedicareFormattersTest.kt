package com.medicare.android.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MedicareFormattersTest {

    @Test
    fun sexLabelTranslatesAllBackendEnumValues() {
        assertEquals("Nam", MedicareFormatters.sexLabel("male"))
        assertEquals("Nữ", MedicareFormatters.sexLabel("female"))
        assertEquals("Khác", MedicareFormatters.sexLabel("other"))
        assertEquals("Chưa xác định", MedicareFormatters.sexLabel("unknown"))
        assertEquals("Chưa cập nhật", MedicareFormatters.sexLabel(null))
    }

    @Test
    fun statusLabelAndDepositStatusLabelHandleAllDomainStatuses() {
        assertEquals("Đang chờ gửi", MedicareFormatters.statusLabel("enqueued"))
        assertEquals("Đang chờ", MedicareFormatters.statusLabel("pending"))
        assertEquals("Chờ thanh toán", MedicareFormatters.depositStatusLabel("pending"))
        assertEquals("Đã thanh toán", MedicareFormatters.depositStatusLabel("paid"))
        assertEquals("Đã hoàn cọc", MedicareFormatters.depositStatusLabel("refunded"))
        assertTrue(MedicareFormatters.isPositiveStatus("paid"))
        assertTrue(MedicareFormatters.isNegativeStatus("expired"))
        assertFalse(MedicareFormatters.isPositiveStatus("pending"))
    }

    @Test
    fun weekdaysLabelFormatsMaskCorrectly() {
        assertEquals("Mỗi ngày", MedicareFormatters.weekdaysLabel(127))
        assertEquals("T2, T4, T6", MedicareFormatters.weekdaysLabel(1 or 4 or 16))
    }
}
