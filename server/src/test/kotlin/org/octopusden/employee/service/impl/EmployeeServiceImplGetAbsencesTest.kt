package org.octopusden.employee.service.impl

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.octopusden.employee.client.common.dto.AbsenceDTO
import org.octopusden.employee.client.common.exception.BadRequestException
import org.octopusden.employee.config.EmployeeServiceProperties
import org.octopusden.employee.service.AdService
import org.octopusden.employee.service.OneCService
import org.octopusden.employee.service.jira.client.common.GetJiraIssueDTO
import org.octopusden.employee.service.jira.client.common.JiraIssuesDTO
import org.octopusden.employee.service.jira.client.common.JiraUser
import org.octopusden.employee.service.jira.client.jira1.Jira1Client
import org.octopusden.employee.service.jira.client.jira2.AbsenceIssueFieldsDTO
import org.octopusden.employee.service.jira.client.jira2.Jira2Client
import org.springframework.beans.factory.ObjectProvider
import java.time.LocalDate

class EmployeeServiceImplGetAbsencesTest {
    private val jira1Client = Mockito.mock(Jira1Client::class.java)
    private val jira2Client = Mockito.mock(Jira2Client::class.java)
    private val employeeService = EmployeeServiceImpl(
        Mockito.mock(OneCService::class.java),
        jira1Client,
        jira2Client,
        EmployeeServiceProperties(
            8,
            EmployeeServiceProperties.UserAvailability("\"Leave from date\" <= startOfDay() AND \"Leave to date\" >= endOfDay()"),
        ),
        Mockito.mock(ObjectProvider::class.java) as ObjectProvider<AdService>,
    )

    @Test
    fun absencesAreReturnedAsRegisteredWithAvailableFor() {
        Mockito.`when`(jira1Client.getUser(EMPLOYEE)).thenReturn(user(EMPLOYEE))
        Mockito.`when`(jira1Client.getUser(OTHER)).thenReturn(user(OTHER))
        Mockito.`when`(jira1Client.getUser(NOT_ABSENT)).thenReturn(user(NOT_ABSENT))
        val absences = listOf(
            // overlaps the trip below; listed first to check the sorting
            absence(EMPLOYEE, "2021-12-01", "2021-12-20", null),
            absence(EMPLOYEE, "2021-11-25", "2021-12-03", listOf("SME", "Support")),
            absence(OTHER, "2021-12-30", "2022-01-05", emptyList()),
            // ends before the period
            absence(OTHER, "2021-11-01", "2021-11-05", listOf("SME")),
        )
        Mockito
            .`when`(jira2Client.getAbsentUserNowIssues(Mockito.anyString(), Mockito.anyInt()))
            .thenReturn(JiraIssuesDTO(absences, absences.size))

        val result = employeeService.getAbsences(setOf(EMPLOYEE, OTHER, NOT_ABSENT), DECEMBER_1, DECEMBER_31)

        Assertions.assertEquals(DECEMBER_1, result.from)
        Assertions.assertEquals(DECEMBER_31, result.to)
        val byEmployee = result.employees.associate { employee -> employee.username to employee.absences }
        Assertions.assertEquals(
            listOf(
                AbsenceDTO(LocalDate.parse("2021-11-25"), LocalDate.parse("2021-12-03"), listOf("SME", "Support")),
                AbsenceDTO(LocalDate.parse("2021-12-01"), LocalDate.parse("2021-12-20"), emptyList()),
            ),
            byEmployee.getValue(EMPLOYEE),
        )
        Assertions.assertEquals(
            listOf(AbsenceDTO(LocalDate.parse("2021-12-30"), LocalDate.parse("2022-01-05"), emptyList())),
            byEmployee.getValue(OTHER),
        )
        Assertions.assertEquals(emptyList<AbsenceDTO>(), byEmployee.getValue(NOT_ABSENT))
    }

    @Test
    fun invalidRequestIsRejectedBeforeAnyJiraCall() {
        Assertions.assertThrows(BadRequestException::class.java) {
            employeeService.getAbsences(setOf(EMPLOYEE), DECEMBER_31, DECEMBER_1)
        }
        Mockito.verifyNoInteractions(jira1Client, jira2Client)
    }

    private fun user(username: String) = JiraUser(username, "$username@domain.corp", username, true)

    private fun absence(
        username: String,
        from: String,
        to: String,
        availableFor: List<String>?,
    ) = GetJiraIssueDTO(
        "$username-$from",
        "CLDR-$from",
        AbsenceIssueFieldsDTO(
            user(username),
            LocalDate.parse(from),
            LocalDate.parse(to),
            availableFor?.map { value -> AbsenceIssueFieldsDTO.SelectOption(value) },
        ),
    )

    companion object {
        private const val EMPLOYEE = "employee"
        private const val OTHER = "other"
        private const val NOT_ABSENT = "not-absent"
        private val DECEMBER_1 = LocalDate.parse("2021-12-01")
        private val DECEMBER_31 = LocalDate.parse("2021-12-31")
    }
}
