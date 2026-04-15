package com.example.tasks_catalog.controller

import com.example.tasks_catalog.dto.PageResponse
import com.example.tasks_catalog.dto.TaskResponse
import com.example.tasks_catalog.exception.GlobalExceptionHandler
import com.example.tasks_catalog.exception.TaskNotFoundException
import com.example.tasks_catalog.model.TaskStatus
import com.example.tasks_catalog.service.TaskService
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import reactor.core.publisher.Mono
import java.time.LocalDateTime

@WebFluxTest(controllers = [TaskController::class])
@Import(GlobalExceptionHandler::class)
class TaskControllerTest {

    @Autowired
    private lateinit var webTestClient: WebTestClient

    @MockitoBean
    private lateinit var taskService: TaskService

    // ── helpers ───────────────────────────────────────────────────────────────

    private fun aTaskResponse(
        id: Long = 1L,
        title: String = "Test task",
        status: TaskStatus = TaskStatus.NEW,
    ) = TaskResponse(
        id = id,
        title = title,
        description = "Monthly financial report",
        status = status,
        createdAt = LocalDateTime.of(2026, 3, 26, 12, 0),
        updatedAt = LocalDateTime.of(2026, 3, 26, 12, 0),
    )

    // ── POST /api/tasks ───────────────────────────────────────────────────────

    @Test
    fun `POST api-tasks - should return 201 and task on valid request`() {
        given(taskService.createTask(any())).willReturn(Mono.just(aTaskResponse()))

        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title": "Test task", "description": "Monthly financial report"}""")
            .exchange()
            .expectStatus().isCreated
            .expectBody()
            .jsonPath("$.id").isEqualTo(1)
            .jsonPath("$.status").isEqualTo("NEW")
            .jsonPath("$.title").isEqualTo("Test task")
    }

    @Test
    fun `POST api-tasks - should return 400 when title is blank`() {
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title": "", "description": "desc"}""")
            .exchange()
            .expectStatus().isBadRequest
    }

    @Test
    fun `POST api-tasks - should return 400 when title is too short`() {
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title": "AB", "description": "desc"}""")
            .exchange()
            .expectStatus().isBadRequest
    }

    @Test
    fun `POST api-tasks - should return 400 when title exceeds 100 characters`() {
        val longTitle = "A".repeat(101)
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title": "$longTitle"}""")
            .exchange()
            .expectStatus().isBadRequest
    }

    // ── GET /api/tasks ────────────────────────────────────────────────────────

    @Test
    fun `GET api-tasks - should return 200 with paged response`() {
        val page = PageResponse(
            content = listOf(aTaskResponse()),
            page = 0,
            size = 10,
            totalElements = 1L,
            totalPages = 1,
        )
        given(taskService.getTasks(0, 10, null)).willReturn(Mono.just(page))

        webTestClient.get()
            .uri("/api/tasks?page=0&size=10")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.totalElements").isEqualTo(1)
            .jsonPath("$.content[0].id").isEqualTo(1)
            .jsonPath("$.page").isEqualTo(0)
            .jsonPath("$.size").isEqualTo(10)
    }

    @Test
    fun `GET api-tasks - should pass status filter to service`() {
        val page = PageResponse(
            content = listOf(aTaskResponse(status = TaskStatus.DONE)),
            page = 0,
            size = 10,
            totalElements = 1L,
            totalPages = 1,
        )
        given(taskService.getTasks(0, 10, TaskStatus.DONE)).willReturn(Mono.just(page))

        webTestClient.get()
            .uri("/api/tasks?page=0&size=10&status=DONE")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.content[0].status").isEqualTo("DONE")
    }

    // ── GET /api/tasks/{id} ───────────────────────────────────────────────────

    @Test
    fun `GET api-tasks-id - should return 200 and task when found`() {
        given(taskService.getTaskById(1L)).willReturn(Mono.just(aTaskResponse()))

        webTestClient.get()
            .uri("/api/tasks/1")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.id").isEqualTo(1)
    }

    @Test
    fun `GET api-tasks-id - should return 404 when task not found`() {
        given(taskService.getTaskById(99L)).willReturn(Mono.error(TaskNotFoundException(99L)))

        webTestClient.get()
            .uri("/api/tasks/99")
            .exchange()
            .expectStatus().isNotFound
            .expectBody()
            .jsonPath("$.message").value<String> { msg -> assert(msg.contains("99")) }
    }

    // ── PATCH /api/tasks/{id}/status ──────────────────────────────────────────

    @Test
    fun `PATCH api-tasks-id-status - should return 200 with updated status`() {
        val updated = aTaskResponse(status = TaskStatus.DONE)
        given(taskService.updateStatus(eq(1L), any())).willReturn(Mono.just(updated))

        webTestClient.patch()
            .uri("/api/tasks/1/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"status": "DONE"}""")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.status").isEqualTo("DONE")
    }

    @Test
    fun `PATCH api-tasks-id-status - should return 404 when task not found`() {
        given(taskService.updateStatus(eq(99L), any())).willReturn(Mono.error(TaskNotFoundException(99L)))

        webTestClient.patch()
            .uri("/api/tasks/99/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"status": "DONE"}""")
            .exchange()
            .expectStatus().isNotFound
    }

    @Test
    fun `PATCH api-tasks-id-status - should return 400 when status is null`() {
        webTestClient.patch()
            .uri("/api/tasks/1/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{}""")
            .exchange()
            .expectStatus().isBadRequest
    }

    // ── DELETE /api/tasks/{id} ────────────────────────────────────────────────

    @Test
    fun `DELETE api-tasks-id - should return 204 when task deleted`() {
        given(taskService.deleteTask(1L)).willReturn(Mono.empty())

        webTestClient.delete()
            .uri("/api/tasks/1")
            .exchange()
            .expectStatus().isNoContent
    }

    @Test
    fun `DELETE api-tasks-id - should return 404 when task not found`() {
        given(taskService.deleteTask(99L)).willReturn(Mono.error(TaskNotFoundException(99L)))

        webTestClient.delete()
            .uri("/api/tasks/99")
            .exchange()
            .expectStatus().isNotFound
    }

    // ── Mockito helpers ───────────────────────────────────────────────────────

    private fun <T> any(): T = org.mockito.ArgumentMatchers.any()
    private fun <T> eq(value: T): T = org.mockito.ArgumentMatchers.eq(value)
}
