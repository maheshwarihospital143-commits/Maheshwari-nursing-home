package com.example

import com.example.model.PatientRecord
import com.example.util.DateTimeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun uhid_autoGeneration_formatsPrefixAndSequence() {
        val uhid = DateTimeHelper.generateUhid("mnh", existingPatientsCountToday = 4, epochMs = 1_797_441_000_000L)
        assertTrue(uhid.startsWith("MNH-"))
        assertTrue(uhid.contains("-005"))
    }

    @Test
    fun patientRecord_calculatesNetBillAndBalanceDue() {
        val patient = PatientRecord(
            uhid = "MNH-261216-00100",
            name = "Test Patient",
            age = "35Y",
            totalBilled = 2500.0,
            discountAmount = 300.0,
            paidAmount = 1200.0,
        )
        assertEquals(2200.0, patient.netBill, 0.001)
        assertEquals(1000.0, patient.balanceDue, 0.001)
    }

    @Test
    fun dateKey_shiftsAccurately() {
        assertEquals("2026-12-15", DateTimeHelper.shiftDateKey("2026-12-16", -1))
        assertEquals("2026-12-17", DateTimeHelper.shiftDateKey("2026-12-16", 1))
    }
}
