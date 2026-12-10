package com.artem.podhody.domain

import com.artem.podhody.domain.model.SetSegment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetSegmentCodecTest {

    @Test
    fun `encode and decode round-trip multi-stage drop set`() {
        val segments = listOf(
            SetSegment(weightKg = 45.0, reps = 4),
            SetSegment(weightKg = 37.5, reps = 6),
            SetSegment(weightKg = null, reps = 5)
        )
        val encoded = SetSegmentCodec.encode(segments)
        assertEquals("45:4;37.5:6;:5", encoded)

        val decoded = SetSegmentCodec.decode(encoded)
        assertEquals(3, decoded.size)
        assertEquals(45.0, decoded[0].weightKg!!, 0.001)
        assertEquals(4, decoded[0].reps)
        assertEquals(37.5, decoded[1].weightKg!!, 0.001)
        assertEquals(6, decoded[1].reps)
        assertNull(decoded[2].weightKg)
        assertEquals(5, decoded[2].reps)
    }

    @Test
    fun `decode empty and malformed strings safely`() {
        assertTrue(SetSegmentCodec.decode("").isEmpty())
        assertTrue(SetSegmentCodec.decode("   ").isEmpty())
        assertTrue(SetSegmentCodec.decode("bad;45:0;45:-3;abc").isEmpty())
        val partial = SetSegmentCodec.decode("bad;45:3;60:0")
        assertEquals(1, partial.size)
        assertEquals(45.0, partial[0].weightKg!!, 0.001)
        assertEquals(3, partial[0].reps)
    }
}
