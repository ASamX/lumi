package com.lumi.domain.scheduling

import com.lumi.domain.model.CheckInTime

/** Keeps the phone's scheduled check-ins in step with the times she picked. */
interface CheckInScheduling {
    fun reschedule(slots: Set<CheckInTime>)
}
