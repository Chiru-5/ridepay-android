package com.pm.ridepay.ui.ride

import com.pm.ridepay.data.model.PaymentDto
import com.pm.ridepay.data.model.RideStatusResponse
import com.pm.ridepay.rideResponse
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertTrue
import org.junit.Test
import java.math.BigDecimal

class RideMathTest {

    private fun payment(id: Long, amount: String)= PaymentDto(
        id=id,
        amount= BigDecimal(amount),
        payerUpiId = null,
        receivedAt = "2026-11-10T09:00:00"
    )

    private fun ride(collected: String, fare: String?, payments: List<PaymentDto>): RideStatusResponse=
        rideResponse(1L).copy(
            collectedAmount = BigDecimal(collected),
            farePerPerson = fare?.let { BigDecimal(it) },
            payments = payments
        )


    @Test
    fun `no hand-added money when the payments explain the total`() {
        val ride = ride("40", "20", listOf(payment(1, "20"), payment(2, "20")))

        assertEquals(0, BigDecimal.ZERO.compareTo(ride.manualAmount()))
    }


    @Test
    fun `hand-added cash is the part of the total the payments do not explain`(){
        val ride=ride("60", "20", listOf(payment(1, "20"), payment(2, "20")))
        assertEquals(0, BigDecimal("20").compareTo(ride.manualAmount()))
    }



    @Test
    fun `cash can be removed only while at least one fare of it exists`(){
        assertTrue(ride("60", "20", listOf(payment(1, "20"), payment(2, "20"))).canRemoveCash())
        assertFalse(ride("40", "20", listOf(payment(1, "20"), payment(2, "20"))).canRemoveCash())
        assertFalse(ride("30", "20", listOf(payment(1, "20"))).canRemoveCash()) // only 10 by hand
    }

    @Test
    fun `cash cannot be removed when the fare is unknown`() {
        assertFalse(ride("60", null, listOf(payment(1, "20"))).canRemoveCash())
    }
}