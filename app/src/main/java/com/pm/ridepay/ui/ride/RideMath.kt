package com.pm.ridepay.ui.ride

import com.pm.ridepay.data.model.RideStatusResponse
import java.math.BigDecimal


// Money counted by hand(that is cash)--> The amount collected by cash - the payments received b UPI
fun RideStatusResponse.manualAmount(): BigDecimal = collectedAmount-payments.sumOf { it.amount }



fun RideStatusResponse.canRemoveCash(): Boolean{
    val fare = farePerPerson?: return false
    return manualAmount().compareTo(fare)>=0
}