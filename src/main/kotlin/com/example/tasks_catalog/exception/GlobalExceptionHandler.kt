package com.example.tasks_catalog.exception

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.bind.support.WebExchangeBindException
import org.springframework.web.server.ServerWebInputException

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(TaskNotFoundException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun handleTaskNotFound(ex: TaskNotFoundException): ErrorResponse =
        ErrorResponse(message = ex.message!!)

    @ExceptionHandler(WebExchangeBindException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun handleValidation(ex: WebExchangeBindException): ErrorResponse {
        val message = ex.bindingResult.fieldErrors
            .mapNotNull { it.defaultMessage }
            .joinToString("; ")
            .ifEmpty { "Validation failed" }
        return ErrorResponse(message = message)
    }

    /**
     * Handles malformed request bodies — e.g. missing required fields that can't be deserialized.
     * Spring WebFlux throws ServerWebInputException (400) in these cases, but the catch-all
     * Exception handler would otherwise override the status to 500.
     */
    @ExceptionHandler(ServerWebInputException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun handleServerWebInput(ex: ServerWebInputException): ErrorResponse =
        ErrorResponse(message = ex.reason ?: "Invalid request body")

    @ExceptionHandler(Exception::class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    fun handleUnexpected(ex: Exception): ErrorResponse =
        ErrorResponse(message = "Internal server error")
}
