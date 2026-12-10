package org.octopusden.employee.service.jira.client.jira2

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import org.octopusden.employee.service.jira.client.common.BaseIssueFieldsDTO
import org.octopusden.employee.service.jira.client.common.JiraUser
import java.time.LocalDate

data class AbsenceIssueFieldsDTO(
    @JsonProperty(EMPLOYEE_FIELD_ID) val employee: JiraUser,
    @JsonProperty(FROM_DATE_FIELD_ID) val from: LocalDate,
    @JsonProperty(TO_DATE_FIELD_ID) val to: LocalDate,
    // A multi-select field: Jira sends null when nothing is selected
    @JsonProperty(AVAILABLE_FOR_FIELD_ID) val availableFor: List<SelectOption>? = null,
) : BaseIssueFieldsDTO() {
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class SelectOption(
        val value: String,
    )

    companion object {
        const val EMPLOYEE_FIELD_ID = "customfield_16402"
        const val FROM_DATE_FIELD_ID = "customfield_10800"
        const val TO_DATE_FIELD_ID = "customfield_10801"
        const val AVAILABLE_FOR_FIELD_ID = "customfield_11314"
    }
}
