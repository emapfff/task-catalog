package com.example.tasks_catalog.repository

import com.example.tasks_catalog.PostgresContainer
import com.example.tasks_catalog.model.TaskStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TaskRepositoryIntegrationTest {

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun datasource(registry: DynamicPropertyRegistry) {
            val pg = PostgresContainer.instance
            registry.add("spring.datasource.url", pg::getJdbcUrl)
            registry.add("spring.datasource.username", pg::getUsername)
            registry.add("spring.datasource.password", pg::getPassword)
            registry.add("spring.datasource.driver-class-name") { "org.postgresql.Driver" }
        }
    }

    @Autowired
    private lateinit var jdbcClient: JdbcClient

    private val repository by lazy { TaskRepositoryImpl(jdbcClient) }

    // ── save ──────────────────────────────────────────────────────────────────

    @Test
    fun `save - should persist task and return entity with generated id`() {
        val task = repository.save("Write report", "Monthly report")

        assertThat(task.id).isPositive()
        assertThat(task.title).isEqualTo("Write report")
        assertThat(task.description).isEqualTo("Monthly report")
        assertThat(task.status).isEqualTo(TaskStatus.NEW)
        assertThat(task.createdAt).isNotNull()
        assertThat(task.updatedAt).isNotNull()
    }

    @Test
    fun `save - should persist task with null description`() {
        val task = repository.save("No description task", null)

        assertThat(task.description).isNull()
    }

    // ── findById ──────────────────────────────────────────────────────────────

    @Test
    fun `findById - should return task when it exists`() {
        val saved = repository.save("Find me", null)

        val found = repository.findById(saved.id)

        assertThat(found).isNotNull
        assertThat(found!!.id).isEqualTo(saved.id)
        assertThat(found.title).isEqualTo("Find me")
    }

    @Test
    fun `findById - should return null when task does not exist`() {
        val found = repository.findById(Long.MAX_VALUE)

        assertThat(found).isNull()
    }

    // ── findAll ───────────────────────────────────────────────────────────────

    @Test
    fun `findAll - should return tasks sorted by createdAt descending`() {
        repository.save("First task", null)
        Thread.sleep(10) // гарантируем разные timestamps
        repository.save("Second task", null)

        val result = repository.findAll(page = 0, size = 10, status = null)

        assertThat(result).hasSizeGreaterThanOrEqualTo(2)
        // Последняя сохранённая идёт первой
        assertThat(result.first().title).isEqualTo("Second task")
    }

    @Test
    fun `findAll - should filter by status`() {
        val t1 = repository.save("New task", null)
        val t2 = repository.save("Another task", null)
        repository.updateStatus(t2.id, TaskStatus.DONE)

        val newTasks = repository.findAll(page = 0, size = 10, status = TaskStatus.NEW)
        val doneTasks = repository.findAll(page = 0, size = 10, status = TaskStatus.DONE)

        assertThat(newTasks.map { it.id }).contains(t1.id)
        assertThat(doneTasks.map { it.id }).contains(t2.id)
    }

    @Test
    fun `findAll - should apply pagination correctly`() {
        repeat(5) { i -> repository.save("Paged task $i", null) }

        val firstPage = repository.findAll(page = 0, size = 3, status = null)
        val secondPage = repository.findAll(page = 1, size = 3, status = null)

        assertThat(firstPage).hasSize(3)
        assertThat(secondPage.size).isGreaterThanOrEqualTo(2)
    }

    // ── countAll ──────────────────────────────────────────────────────────────

    @Test
    fun `countAll - should return total count without filter`() {
        val before = repository.countAll(null)
        repository.save("Task A", null)
        repository.save("Task B", null)

        assertThat(repository.countAll(null)).isEqualTo(before + 2)
    }

    @Test
    fun `countAll - should return count filtered by status`() {
        val t = repository.save("Count task A", null)
        repository.save("Count task B", null)
        repository.updateStatus(t.id, TaskStatus.IN_PROGRESS)

        val newCount = repository.countAll(TaskStatus.NEW)
        val inProgressCount = repository.countAll(TaskStatus.IN_PROGRESS)

        assertThat(newCount).isGreaterThanOrEqualTo(1)
        assertThat(inProgressCount).isGreaterThanOrEqualTo(1)
    }

    // ── updateStatus ──────────────────────────────────────────────────────────

    @Test
    fun `updateStatus - should update status and updatedAt`() {
        val saved = repository.save("Task to update", null)

        Thread.sleep(10)
        val updated = repository.updateStatus(saved.id, TaskStatus.DONE)

        assertThat(updated).isNotNull
        assertThat(updated!!.status).isEqualTo(TaskStatus.DONE)
        assertThat(updated.updatedAt).isAfterOrEqualTo(saved.updatedAt)
    }

    @Test
    fun `updateStatus - should return null when task does not exist`() {
        val result = repository.updateStatus(Long.MAX_VALUE, TaskStatus.DONE)

        assertThat(result).isNull()
    }

    // ── deleteById ────────────────────────────────────────────────────────────

    @Test
    fun `deleteById - should delete task and return true`() {
        val saved = repository.save("Delete me", null)

        val deleted = repository.deleteById(saved.id)

        assertThat(deleted).isTrue()
        assertThat(repository.findById(saved.id)).isNull()
    }

    @Test
    fun `deleteById - should return false when task does not exist`() {
        val deleted = repository.deleteById(Long.MAX_VALUE)

        assertThat(deleted).isFalse()
    }
}
