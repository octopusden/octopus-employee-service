package org.octopusden.employee.client.common.dto

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import java.time.LocalDate

/** The absences touching [from]..[to] (both included) of each requested employee. */
@JsonIgnoreProperties(ignoreUnknown = true)
data class EmployeesAbsencesDTO(
    val from: LocalDate,
    val to: LocalDate,
    val employees: List<EmployeeAbsencesDTO>,
)
