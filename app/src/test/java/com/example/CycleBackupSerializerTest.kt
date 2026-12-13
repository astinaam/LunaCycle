package com.example

import com.example.data.backup.BackupParseResult
import com.example.data.backup.CycleBackupSerializer
import com.example.data.local.PeriodLogEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleBackupSerializerTest {

    @Test
    fun `round trip preserves completed, ongoing periods, and escaped notes`() {
        val original = listOf(
            PeriodLogEntity(
                id = 1,
                startDate = LocalDate.of(2026, 9, 28),
                endDate = LocalDate.of(2026, 10, 2),
                notes = "Mild \"cramps\"\nDay 1 \\ heavy"
            ),
            PeriodLogEntity(
                id = 2,
                startDate = LocalDate.of(2026, 11, 21),
                endDate = null,
                notes = ""
            )
        )

        val json = CycleBackupSerializer.serialize(
            periods = original,
            exportedAt = LocalDate.of(2026, 11, 23)
        )

        val parsed = CycleBackupSerializer.deserialize(json)
        assertTrue(parsed is BackupParseResult.Success)
        val success = parsed as BackupParseResult.Success

        assertEquals("2026-11-23", success.exportedAt)
        assertEquals(2, success.periods.size)
        assertEquals(LocalDate.of(2026, 9, 28), success.periods[0].startDate)
        assertEquals(LocalDate.of(2026, 10, 2), success.periods[0].endDate)
        assertEquals("Mild \"cramps\"\nDay 1 \\ heavy", success.periods[0].notes)
        assertEquals(LocalDate.of(2026, 11, 21), success.periods[1].startDate)
        assertNull(success.periods[1].endDate)
    }

    @Test
    fun `malformed json returns error result cleanly`() {
        val result = CycleBackupSerializer.deserialize("{ not valid json")
        assertTrue(result is BackupParseResult.Error)
    }

    @Test
    fun `wrong app backup returns error result cleanly`() {
        val result = CycleBackupSerializer.deserialize(
            """{"app":"OtherApp","periods":[]}"""
        )
        assertTrue(result is BackupParseResult.Error)
    }

    @Test
    fun `empty periods array parses cleanly`() {
        val json = CycleBackupSerializer.serialize(emptyList(), LocalDate.of(2026, 11, 23))
        val parsed = CycleBackupSerializer.deserialize(json)
        assertTrue(parsed is BackupParseResult.Success)
        assertEquals(0, (parsed as BackupParseResult.Success).periods.size)
    }
}
