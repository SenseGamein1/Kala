package com.kala.lunar

import com.kala.lunar.domain.ai.PiiSanitizer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PiiSanitizerTest {

    @Test
    fun stripsIdentifiersWhileKeepingPersonalization() {
        val raw = "Age 20, baseline 29 days, exam stress. My name is Priya Sharma, reach me at priya@example.com or +91 9876543210, pin 122001. Hostel B was noisy."
        val res = PiiSanitizer.sanitize(raw, customTermsCsv = "Hostel B")
        assertFalse(res.sanitizedText.contains("priya@example.com"))
        assertFalse(res.sanitizedText.contains("9876543210"))
        assertFalse(res.sanitizedText.contains("122001"))
        assertFalse(res.sanitizedText.contains("Priya Sharma"))
        assertFalse(res.sanitizedText.contains("Hostel B"))
        assertTrue(res.sanitizedText.contains("Age 20"))
        assertTrue(res.sanitizedText.contains("29 days"))
        assertTrue(res.sanitizedText.contains("exam stress"))
        assertTrue(res.redactions.size >= 4)
    }
}
