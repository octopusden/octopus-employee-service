package org.octopusden.employee.service

import org.octopusden.employee.client.common.dto.Employee
import org.octopusden.employee.client.common.dto.EmployeesAbsencesDTO
import org.octopusden.employee.client.common.dto.EmployeesAvailabilityDTO
import org.octopusden.employee.client.common.dto.ManagerDTO
import org.octopusden.employee.client.common.dto.RequiredTimeDTO
import org.octopusden.employee.client.common.dto.WorkingDaysDTO
import java.time.LocalDate

interface EmployeeService {
    fun getEmployee(username: String): Employee

    fun getRequiredTime(
        username: String,
        fromDate: LocalDate,
        toDate: LocalDate,
    ): RequiredTimeDTO

    fun isUserAvailable(username: String): Boolean

    fun getEmployeeAvailableEarlier(employees: Set<String>): Employee

    fun getWorkingDays(
        fromDate: LocalDate,
        toDate: LocalDate,
    ): WorkingDaysDTO

    fun getManager(username: String): ManagerDTO

    fun getAvailability(
        employees: Set<String>,
        fromDate: LocalDate?,
        toDate: LocalDate?,
    ): EmployeesAvailabilityDTO

    fun getAbsences(
        employees: Set<String>,
        fromDate: LocalDate?,
        toDate: LocalDate?,
    ): EmployeesAbsencesDTO
}
