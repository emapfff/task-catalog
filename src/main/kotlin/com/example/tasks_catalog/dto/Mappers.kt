package com.example.tasks_catalog.dto

import com.example.tasks_catalog.model.Task

fun Task.toResponse() = TaskResponse(
    id = id,
    title = title,
    description = description,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
