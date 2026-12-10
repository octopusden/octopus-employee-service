package org.octopusden.employee.client.impl

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import feign.Feign
import feign.Logger
import feign.Request
import feign.httpclient.ApacheHttpClient
import feign.jackson.JacksonDecoder
import feign.jackson.JacksonEncoder
import feign.slf4j.Slf4jLogger
import org.apache.http.impl.client.HttpClientBuilder
import org.octopusden.employee.client.EmployeeServiceClient
import org.octopusden.employee.client.EmployeeServiceErrorDecoder
import org.octopusden.employee.client.EmployeeServiceRetry
import org.octopusden.employee.client.common.dto.CustomerDTO
import org.octopusden.employee.client.common.dto.Employee
import org.octopusden.employee.client.common.dto.EmployeesAbsencesDTO
import org.octopusden.employee.client.common.dto.EmployeesAvailabilityDTO
import org.octopusden.employee.client.common.dto.Health
import org.octopusden.employee.client.common.dto.ManagerDTO
import org.octopusden.employee.client.common.dto.RequiredTimeDTO
import org.octopusden.employee.client.common.dto.ServerInfo
import org.octopusden.employee.client.common.dto.WorkingDaysDTO
import java.nio.charset.Charset
import java.time.LocalDate
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * A custom [ObjectMapper] passed to the constructor must have `JavaTimeModule` registered, because responses
 * contain `LocalDate` fields. The default mapper already does.
 */
@Suppress("TooManyFunctions") // one function per EmployeeServiceClient endpoint
class ClassicEmployeeServiceClient(
    parametersProvider: EmployeeServiceClientParametersProvider,
    private val mapper: ObjectMapper,
) : EmployeeServiceClient {
    private var client =
        createClient(
            parametersProvider,
            mapper,
        )

    constructor(parametersProvider: EmployeeServiceClientParametersProvider) : this(
        parametersProvider,
        getMapper(),
    )

    override fun getServerInfo(): ServerInfo = client.getServerInfo()

    override fun getRequiredTime(
        employee: String,
        fromDate: LocalDate,
        toDate: LocalDate,
    ): RequiredTimeDTO = client.getRequiredTime(employee, fromDate, toDate)

    override fun isEmployeeAvailable(employee: String): Boolean = client.isEmployeeAvailable(employee)

    override fun getEmployee(employee: String): Employee = client.getEmployee(employee)

    override fun getEmployeeAvailableEarlier(employees: Set<String>): Employee = client.getEmployeeAvailableEarlier(employees)

    override fun getAvailability(
        employees: Set<String>,
        fromDate: LocalDate?,
        toDate: LocalDate?,
    ): EmployeesAvailabilityDTO = client.getAvailability(employees, fromDate, toDate)

    override fun getAbsences(
        employees: Set<String>,
        fromDate: LocalDate?,
        toDate: LocalDate?,
    ): EmployeesAbsencesDTO = client.getAbsences(employees, fromDate, toDate)

    override fun getCustomers(): Set<CustomerDTO> = client.getCustomers()

    override fun getWorkingDays(
        fromDate: LocalDate,
        toDate: LocalDate,
    ): WorkingDaysDTO = client.getWorkingDays(fromDate, toDate)

    fun updateApiParameters(apiParametersProvider: EmployeeServiceClientParametersProvider) {
        client = createClient(apiParametersProvider, mapper)
    }

    override fun getManager(employee: String): ManagerDTO = client.getManager(employee)

    override fun oneCHealth(): Health = client.oneCHealth()

    companion object {
        private val base64Encoder = Base64.getEncoder()

        private fun getMapper(): ObjectMapper {
            val objectMapper = jacksonObjectMapper()
            objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            objectMapper.registerModule(JavaTimeModule())
            return objectMapper
        }

        private fun createClient(
            parametersProvider: EmployeeServiceClientParametersProvider,
            objectMapper: ObjectMapper,
        ): EmployeeServiceClient =
            Feign
                .builder()
                .client(
                    ApacheHttpClient(
                        HttpClientBuilder
                            .create()
                            .apply {
                                if (parametersProvider.getConnectionTtlMillis() >= 0) {
                                    setConnectionTimeToLive(parametersProvider.getConnectionTtlMillis().toLong(), TimeUnit.MILLISECONDS)
                                }
                            }.build(),
                    ),
                ).options(
                    Request.Options(
                        parametersProvider.getConnectTimeoutMillis().toLong(),
                        TimeUnit.MILLISECONDS,
                        parametersProvider.getReadTimeoutMillis().toLong(),
                        TimeUnit.MILLISECONDS,
                        true,
                    ),
                ).encoder(JacksonEncoder(objectMapper))
                .decoder(JacksonDecoder(objectMapper))
                .errorDecoder(EmployeeServiceErrorDecoder(objectMapper))
                .retryer(EmployeeServiceRetry(parametersProvider.getTimeRetryInMillis()))
                .requestInterceptor { requestTemplate ->
                    val authHeader = parametersProvider
                        .getBearerToken()
                        ?.let { token ->
                            if (token.isNotBlank()) {
                                "Bearer $token"
                            } else {
                                null
                            }
                        }
                        ?: parametersProvider
                            .getBasicCredentials()
                            ?.let { basicCredentials ->
                                if (basicCredentials.replace(":", "").isNotBlank()) {
                                    "Basic ${
                                        base64Encoder.encodeToString(basicCredentials.toByteArray(Charset.forName(Charsets.UTF_8.name())))
                                    }"
                                } else {
                                    null
                                }
                            }
                        ?: throw IllegalArgumentException("Bearer token or basic credentials must be provided")
                    requestTemplate.header("Authorization", authHeader)
                }.logger(Slf4jLogger(EmployeeServiceClient::class.java))
                .logLevel(Logger.Level.FULL)
                .target(EmployeeServiceClient::class.java, parametersProvider.getApiUrl())
    }
}
