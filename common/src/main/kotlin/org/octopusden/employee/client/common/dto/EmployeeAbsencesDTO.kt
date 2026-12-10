package org.octopusden.employee.client.common.dto

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

/** The absences of one employee, sorted by start; they may overlap. */
@JsonIgnoreProperties(ignoreUnknown = true)
data class EmployeeAbsencesDTO(
    val username: String,
    val absences: List<AbsenceDTO>,
)
