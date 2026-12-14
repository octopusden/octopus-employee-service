package org.octopusden.employee.service.jira.client.jira2

import feign.Param
import feign.RequestLine
import org.octopusden.employee.client.common.dto.CustomerDTO
import org.octopusden.employee.service.jira.client.common.BaseJiraClient
import org.octopusden.employee.service.jira.client.common.JiraIssuesDTO
import org.octopusden.employee.service.jira.client.jira2.AbsenceIssueFieldsDTO.Companion.AVAILABLE_FOR_FIELD_ID
import org.octopusden.employee.service.jira.client.jira2.AbsenceIssueFieldsDTO.Companion.EMPLOYEE_FIELD_ID
import org.octopusden.employee.service.jira.client.jira2.AbsenceIssueFieldsDTO.Companion.FROM_DATE_FIELD_ID
import org.octopusden.employee.service.jira.client.jira2.AbsenceIssueFieldsDTO.Companion.TO_DATE_FIELD_ID

private const val LIMIT = 100

interface Jira2Client : BaseJiraClient {
    @RequestLine(
        "GET /rest/api/2/search" +
            "?jql={jql}" +
            "&maxResults=$LIMIT" +
            "&startAt={startAt}" +
            "&fields=$EMPLOYEE_FIELD_ID,$FROM_DATE_FIELD_ID,$TO_DATE_FIELD_ID,$AVAILABLE_FOR_FIELD_ID",
    )
    fun getAbsentUserNowIssues(
        @Param("jql") jql: String,
        @Param("startAt") startAt: Int = 0,
    ): JiraIssuesDTO<AbsenceIssueFieldsDTO>

    @RequestLine("GET rest/scriptrunner/latest/custom/localInstancesDataForRnd")
    fun getCustomers(): Set<CustomerDTO>
}
