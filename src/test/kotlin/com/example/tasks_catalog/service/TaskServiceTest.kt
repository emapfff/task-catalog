package com.example.tasks_catalog.service

import com.example.tasks_catalog.dto.CreateTaskRequest
import com.example.tasks_catalog.dto.UpdateStatusRequest
import com.example.tasks_catalog.exception.TaskNotFoundException
import com.example.tasks_catalog.model.Task
import com.example.tasks_catalog.model.TaskStatus
import com.example.tasks_catalog.repository.TaskRepository
import io.mockk.every
import io.mockk.junit5.MockKExtension
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import reactor.test.StepVerifier
import java.time.LocalDateTime

@ExtendWith(MockKExtension::class)
class TaskServiceTest {

    private val taskRepository: TaskRepository = mockk()
    private lateinit var taskService: TaskService

    @BeforeEach
    fun setUp() {
        taskService = TaskService(taskRepository)
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private fun aTask(
        id: Long = 1L,
        title: String = "Test task",
        description: String? = "Description",
        status: TaskStatus = TaskStatus.NEW,
    ) = Task(
        id = id,
        title = title,
        description = description,
        status = status,
        createdAt = LocalDateTime.now(),
        updatedAt = LocalDateTime.now(),
    )

    // ── createTask ────────────────────────────────────────────────────────────

    @Test
    fun `createTask - should persist task and return response with NEW status`() {
        val request = CreateTaskRequest(title = "Test task", description = "Description")
        val saved = aTask()
        every { taskRepository.save(request.title, request.description) } returns saved

        val result = taskService.createTask(request).block()!!

        assertThat(result.id).isEqualTo(saved.id)
        assertThat(result.title).isEqualTo(saved.title)
        assertThat(result.status).isEqualTo(TaskStatus.NEW)
        verify(exactly = 1) { taskRepository.save(request.title, request.description) }
    }

    // ── getTaskById ───────────────────────────────────────────────────────────

    @Test
    fun `getTaskById - should return response when task exists`() {
        val task = aTask()
        every { taskRepository.findById(1L) } returns task

        val result = taskService.getTaskById(1L).block()!!

        assertThat(result.id).isEqualTo(1L)
        assertThat(result.title).isEqualTo(task.title)
    }

    @Test
    fun `getTaskById - should emit TaskNotFoundException when task does not exist`() {
        every { taskRepository.findById(99L) } returns null

        StepVerifier.create(taskService.getTaskById(99L))
            .expectErrorMatches { it is TaskNotFoundException && it.message!!.contains("99") }
            .verify()
    }

    // ── getTasks ──────────────────────────────────────────────────────────────

    @Test
    fun `getTasks - should return correct page with status filter`() {
        val tasks = listOf(aTask(id = 1L), aTask(id = 2L))
        every { taskRepository.findAll(0, 10, TaskStatus.NEW) } returns tasks
        every { taskRepository.countAll(TaskStatus.NEW) } returns 2L

        val result = taskService.getTasks(0, 10, TaskStatus.NEW).block()!!

        assertThat(result.content).hasSize(2)
        assertThat(result.totalElements).isEqualTo(2L)
        assertThat(result.totalPages).isEqualTo(1)
        assertThat(result.page).isEqualTo(0)
        assertThat(result.size).isEqualTo(10)
    }

    @Test
    fun `getTasks - should return all tasks when no status filter applied`() {
        val tasks = listOf(aTask(id = 1L, status = TaskStatus.NEW), aTask(id = 2L, status = TaskStatus.DONE))
        every { taskRepository.findAll(0, 10, null) } returns tasks
        every { taskRepository.countAll(null) } returns 2L

        val result = taskService.getTasks(0, 10, null).block()!!

        assertThat(result.content).hasSize(2)
        assertThat(result.totalElements).isEqualTo(2L)
    }

    @Test
    fun `getTasks - should calculate totalPages correctly for multi-page result`() {
        every { taskRepository.findAll(0, 5, null) } returns List(5) { aTask(id = it.toLong() + 1) }
        every { taskRepository.countAll(null) } returns 13L

        val result = taskService.getTasks(0, 5, null).block()!!

        assertThat(result.totalPages).isEqualTo(3)
    }

    @Test
    fun `getTasks - should return zero totalPages when no tasks exist`() {
        every { taskRepository.findAll(0, 10, null) } returns emptyList()
        every { taskRepository.countAll(null) } returns 0L

        val result = taskService.getTasks(0, 10, null).block()!!

        assertThat(result.content).isEmpty()
        assertThat(result.totalPages).isEqualTo(0)
    }

    // ── updateStatus ──────────────────────────────────────────────────────────

    @Test
    fun `updateStatus - should return updated task with new status`() {
        val request = UpdateStatusRequest(status = TaskStatus.DONE)
        val updated = aTask(status = TaskStatus.DONE)
        every { taskRepository.updateStatus(1L, TaskStatus.DONE) } returns updated

        val result = taskService.updateStatus(1L, request).block()!!

        assertThat(result.status).isEqualTo(TaskStatus.DONE)
        verify(exactly = 1) { taskRepository.updateStatus(1L, TaskStatus.DONE) }
    }

    @Test
    fun `updateStatus - should emit TaskNotFoundException when task does not exist`() {
        val request = UpdateStatusRequest(status = TaskStatus.DONE)
        every { taskRepository.updateStatus(99L, TaskStatus.DONE) } returns null

        StepVerifier.create(taskService.updateStatus(99L, request))
            .expectErrorMatches { it is TaskNotFoundException && it.message!!.contains("99") }
            .verify()
    }

    // ── deleteTask ────────────────────────────────────────────────────────────

    @Test
    fun `deleteTask - should complete when task exists`() {
        every { taskRepository.deleteById(1L) } returns true

        StepVerifier.create(taskService.deleteTask(1L))
            .verifyComplete()

        verify(exactly = 1) { taskRepository.deleteById(1L) }
    }

    @Test
    fun `deleteTask - should emit TaskNotFoundException when task does not exist`() {
        every { taskRepository.deleteById(99L) } returns false

        StepVerifier.create(taskService.deleteTask(99L))
            .expectErrorMatches { it is TaskNotFoundException && it.message!!.contains("99") }
            .verify()
    }
}
