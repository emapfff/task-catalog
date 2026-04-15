package com.example.tasks_catalog.dto

import com.example.tasks_catalog.model.TaskStatus
import jakarta.validation.constraints.NotNull

data class UpdateStatusRequest(
    @field:NotNull(message = "Status must not be null")
    val status: TaskStatus,
)
