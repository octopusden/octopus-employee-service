package org.octopusden.employee.client.common.dto

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * [unavailable] lists the days of the requested period the employee is on leave. [absences] lists the
 * absences behind them, sorted by start; absences may overlap.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class EmployeeAvailabilityDTO
    @JsonCreator
    constructor(
        @JsonProperty("username") val username: String,
        @JsonProperty("unavailable") val unavailable: List<UnavailableDayDTO>,
        @JsonProperty("absences") val absences: List<AbsenceDTO> = emptyList(),
    ) {
        /** Keeps code compiled against the two-field DTO working. */
        constructor(username: String, unavailable: List<UnavailableDayDTO>) : this(username, unavailable, emptyList())
    }
