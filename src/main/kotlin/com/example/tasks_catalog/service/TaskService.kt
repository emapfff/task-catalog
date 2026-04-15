package com.example.tasks_catalog.service

import com.example.tasks_catalog.dto.CreateTaskRequest
import com.example.tasks_catalog.dto.PageResponse
import com.example.tasks_catalog.dto.TaskResponse
import com.example.tasks_catalog.dto.UpdateStatusRequest
import com.example.tasks_catalog.dto.toResponse
import com.example.tasks_catalog.exception.TaskNotFoundException
import com.example.tasks_catalog.model.TaskStatus
import com.example.tasks_catalog.repository.TaskRepository
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers

@Service
class TaskService(private val taskRepository: TaskRepository) {

    fun createTask(request: CreateTaskRequest): Mono<TaskResponse> =
        Mono.fromCallable { taskRepository.save(request.title, request.description) }
            .subscribeOn(Schedulers.boundedElastic())
            .map { it.toResponse() }

    fun getTaskById(id: Long): Mono<TaskResponse> =
        Mono.fromCallable { taskRepository.findById(id) ?: throw TaskNotFoundException(id) }
            .subscribeOn(Schedulers.boundedElastic())
            .map { it.toResponse() }

    fun getTasks(page: Int, size: Int, status: TaskStatus?): Mono<PageResponse<TaskResponse>> =
        Mono.fromCallable {
            val tasks = taskRepository.findAll(page, size, status)
            val total = taskRepository.countAll(status)
            PageResponse(
                content = tasks.map { it.toResponse() },
                page = page,
                size = size,
                totalElements = total,
                totalPages = calculateTotalPages(total, size),
            )
        }.subscribeOn(Schedulers.boundedElastic())

    fun updateStatus(id: Long, request: UpdateStatusRequest): Mono<TaskResponse> =
        Mono.fromCallable {
            taskRepository.updateStatus(id, request.status) ?: throw TaskNotFoundException(id)
        }
            .subscribeOn(Schedulers.boundedElastic())
            .map { it.toResponse() }

    fun deleteTask(id: Long): Mono<Void> =
        Mono.fromCallable {
            if (!taskRepository.deleteById(id)) throw TaskNotFoundException(id)
        }
            .subscribeOn(Schedulers.boundedElastic())
            .then()

    private fun calculateTotalPages(total: Long, size: Int): Int =
        if (total == 0L) 0 else ((total + size - 1) / size).toInt()
}
