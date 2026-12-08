package com.barrioahorro.api.core.exception

import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.web.ErrorResponse
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.server.ResponseStatusException
import java.time.OffsetDateTime
import com.barrioahorro.api.modules.location.NominatimUnavailableException

data class ApiErrorResponse(
    val status: Int,
    val error: String,
    val timestamp: OffsetDateTime = OffsetDateTime.now(),
)

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(EmailAlreadyExistsException::class)
    fun handleEmailAlreadyExists(ex: EmailAlreadyExistsException): ResponseEntity<ApiErrorResponse> =
        buildResponse(HttpStatus.CONFLICT, ex.message.orEmpty())

    @ExceptionHandler(PasswordMismatchException::class)
    fun handlePasswordMismatch(ex: PasswordMismatchException): ResponseEntity<ApiErrorResponse> =
        buildResponse(HttpStatus.BAD_REQUEST, ex.message.orEmpty())

    @ExceptionHandler(InvalidCredentialsException::class)
    fun handleInvalidCredentials(ex: InvalidCredentialsException): ResponseEntity<ApiErrorResponse> =
        buildResponse(HttpStatus.UNAUTHORIZED, ex.message.orEmpty())

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidationError(ex: MethodArgumentNotValidException): ResponseEntity<ApiErrorResponse> {
        val message = ex.bindingResult.fieldErrors
            .joinToString(separator = ". ") { it.defaultMessage ?: "Dato inválido" }
        return buildResponse(HttpStatus.BAD_REQUEST, message)
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadableBody(ex: HttpMessageNotReadableException): ResponseEntity<ApiErrorResponse> =
        buildResponse(
            HttpStatus.BAD_REQUEST,
            "El pedido es inválido o le faltan campos obligatorios",
        )

    @ExceptionHandler(ResponseStatusException::class)
    fun handleResponseStatus(ex: ResponseStatusException): ResponseEntity<ApiErrorResponse> =
        buildResponse(
            HttpStatus.valueOf(ex.statusCode.value()),
            ex.reason ?: "Error al procesar el pedido",
        )

    @ExceptionHandler(NominatimUnavailableException::class)
    fun handleGeocoderUnavailable(ex: NominatimUnavailableException): ResponseEntity<ApiErrorResponse> =
        buildResponse(
            HttpStatus.SERVICE_UNAVAILABLE,
            "No pudimos validar la dirección en este momento. Intentá de nuevo más tarde.",
        )

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleDataIntegrity(ex: DataIntegrityViolationException): ResponseEntity<ApiErrorResponse> {
        log.warn("Violación de integridad de datos", ex)
        return buildResponse(
            HttpStatus.CONFLICT,
            "Esos datos ya existen o entran en conflicto con otros. Revisalos e intentá de nuevo.",
        )
    }

    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDenied(ex: AccessDeniedException): ResponseEntity<ApiErrorResponse> =
        buildResponse(HttpStatus.FORBIDDEN, "No tenés permiso para hacer esto.")

    @ExceptionHandler(MaxUploadSizeExceededException::class)
    fun handleUploadTooLarge(ex: MaxUploadSizeExceededException): ResponseEntity<ApiErrorResponse> =
        buildResponse(HttpStatus.PAYLOAD_TOO_LARGE, "La foto es demasiado pesada. Probá con una más liviana.")

    /**
     * Última red de seguridad: ninguna falla imprevista llega al usuario como error técnico.
     * Las excepciones propias de Spring (404, 405, 415...) conservan su código HTTP.
     */
    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ResponseEntity<ApiErrorResponse> {
        if (ex is ErrorResponse) {
            return buildResponse(
                HttpStatus.valueOf(ex.statusCode.value()),
                "No pudimos procesar el pedido.",
            )
        }
        log.error("Error no controlado", ex)
        return buildResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Tuvimos un problema de nuestro lado. Intentá de nuevo en unos minutos.",
        )
    }

    private fun buildResponse(status: HttpStatus, message: String): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(status).body(ApiErrorResponse(status.value(), message))
}