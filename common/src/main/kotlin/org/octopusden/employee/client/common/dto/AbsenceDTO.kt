package org.octopusden.employee.client.common.dto

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import java.time.LocalDate

/**
 * One absence as registered in the Calendar, from [from] to [to] (both included, not clipped to the
 * requested period). [availableFor] holds the values of the absence's "Available for" field: what the
 * person stays available for while absent; empty when nothing is selected.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class AbsenceDTO(
    val from: LocalDate,
    val to: LocalDate,
    val availableFor: List<String> = emptyList(),
)
