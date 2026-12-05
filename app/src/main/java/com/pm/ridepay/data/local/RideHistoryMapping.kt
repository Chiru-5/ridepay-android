package com.pm.ridepay.data.local

import com.pm.ridepay.data.model.RideHistoryItem
import com.pm.ridepay.data.model.RideStatus
import java.math.BigDecimal

fun RideHistoryItem.toEntity() = RideHistoryEntity(
    rideId = rideId,
    targetAmount = targetAmount.toPlainString(),
    collectedAmount = collectedAmount.toPlainString(),
    status = status.name,
    startedAt = startedAt
)

fun RideHistoryEntity.toModel() = RideHistoryItem(
    rideId = rideId,
    targetAmount = BigDecimal(targetAmount),
    collectedAmount = BigDecimal(collectedAmount),
    status = RideStatus.valueOf(status),
    startedAt = startedAt
)