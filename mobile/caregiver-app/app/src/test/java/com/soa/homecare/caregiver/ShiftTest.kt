package com.soa.homecare.caregiver

import com.soa.homecare.caregiver.data.remote.CaregiverAssignment
import com.soa.homecare.caregiver.feature.shifts.isActiveShift
import com.soa.homecare.caregiver.feature.shifts.isInvitation
import org.junit.Assert.*
import org.junit.Test

class ShiftTest {
    private val active = CaregiverAssignment(1, "ACCEPTED", "IN_PROGRESS", null, "", "", null)

    @Test fun onlyAcceptedInProgressBookingsAreActive() {
        assertTrue(active.isActiveShift())
        for (status in listOf("ACCEPTED", "CONFIRMED", "CANCELLED", "COMPLETED")) {
            assertFalse(active.copy(bookingStatus = status).isActiveShift())
        }
        assertFalse(active.copy(assignmentStatus = "REJECTED").isActiveShift())
    }

    @Test fun invitationsAreSeparate() {
        val invite = active.copy(assignmentStatus = "ASSIGNED", bookingStatus = "PENDING")
        assertTrue(invite.isInvitation())
        assertFalse(invite.isActiveShift())
        assertFalse(active.isInvitation())
    }
}
