package org.octopusden.employee.service.impl

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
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
import java.util.stream.Stream

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EmployeeServiceImplGetAvailabilityTest {
    private val jira1Client = Mockito.mock(Jira1Client::class.java)
    private val jira2Client = Mockito.mock(Jira2Client::class.java)
    private val employeeService = employeeService(jira1Client, jira2Client)

    private fun employeeService(
        jira1Client: Jira1Client,
        jira2Client: Jira2Client,
    ) = EmployeeServiceImpl(
        Mockito.mock(OneCService::class.java),
        jira1Client,
        jira2Client,
        EmployeeServiceProperties(
            8,
            EmployeeServiceProperties.UserAvailability("\"Leave from date\" <= startOfDay() AND \"Leave to date\" >= endOfDay()"),
        ),
        Mockito.mock(ObjectProvider::class.java) as ObjectProvider<AdService>,
    )

    @ParameterizedTest
    @MethodSource("invalidRequests")
    fun invalidRequestIsRejectedBeforeAnyJiraCall(
        employees: Set<String>,
        fromDate: String,
        toDate: String,
    ) {
        Assertions.assertThrows(BadRequestException::class.java) {
            employeeService.getAvailability(employees, LocalDate.parse(fromDate), LocalDate.parse(toDate))
        }
        Mockito.verifyNoInteractions(jira1Client, jira2Client)
    }

    @Test
    fun absencesAreReturnedAsRegisteredWithAvailableFor() {
        // own mocks: the shared ones must stay untouched for invalidRequestIsRejectedBeforeAnyJiraCall
        val jira1Client = Mockito.mock(Jira1Client::class.java)
        val jira2Client = Mockito.mock(Jira2Client::class.java)
        val employeeService = employeeService(jira1Client, jira2Client)
        Mockito.`when`(jira1Client.getUser(EMPLOYEE)).thenReturn(user(EMPLOYEE))
        Mockito.`when`(jira1Client.getUser(OTHER)).thenReturn(user(OTHER))
        val absences = listOf(
            // overlaps the trip below, listed first to check the sorting
            absence(EMPLOYEE, "2021-12-10", "2021-12-20", null),
            absence(EMPLOYEE, "2021-11-25", "2021-12-03", listOf("SME", "Support")),
            absence(OTHER, "2021-12-30", "2022-01-05", emptyList()),
        )
        Mockito
            .`when`(jira2Client.getAbsentUserNowIssues(Mockito.anyString(), Mockito.anyInt()))
            .thenReturn(JiraIssuesDTO(absences, absences.size))

        val availability = employeeService
            .getAvailability(setOf(EMPLOYEE, OTHER), LocalDate.parse("2021-12-01"), LocalDate.parse("2021-12-31"))
            .employees
            .associateBy { employee -> employee.username }

        Assertions.assertEquals(
            listOf(
                AbsenceDTO(LocalDate.parse("2021-11-25"), LocalDate.parse("2021-12-03"), listOf("SME", "Support")),
                AbsenceDTO(LocalDate.parse("2021-12-10"), LocalDate.parse("2021-12-20"), emptyList()),
            ),
            availability.getValue(EMPLOYEE).absences,
        )
        Assertions.assertEquals(
            listOf(AbsenceDTO(LocalDate.parse("2021-12-30"), LocalDate.parse("2022-01-05"), emptyList())),
            availability.getValue(OTHER).absences,
        )
        // Days stay clipped to the period: 1..3 and 10..20 December
        Assertions.assertEquals(14, availability.getValue(EMPLOYEE).unavailable.size)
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

    @Suppress("UnusedPrivateMember") // used by @MethodSource
    private fun invalidRequests(): Stream<Arguments> =
        Stream.of(
            Arguments.of(emptySet<String>(), "2021-12-01", "2021-12-31"),
            Arguments.of(setOf(""), "2021-12-01", "2021-12-31"),
            Arguments.of(setOf("employee", " "), "2021-12-01", "2021-12-31"),
            Arguments.of((1..16).map { "employee$it" }.toSet(), "2021-12-01", "2021-12-31"),
            Arguments.of(setOf("employee"), "2021-12-31", "2021-12-01"),
            Arguments.of(setOf("employee"), "2021-01-01", "2021-04-01"),
        )

    companion object {
        private const val EMPLOYEE = "employee"
        private const val OTHER = "other"
    }
}
