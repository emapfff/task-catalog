package com.example.tasks_catalog.repository

import com.example.tasks_catalog.model.Task
import com.example.tasks_catalog.model.TaskStatus
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.time.LocalDateTime

@Repository
class TaskRepositoryImpl(private val jdbcClient: JdbcClient) : TaskRepository {

    override fun save(title: String, description: String?): Task {
        val now = LocalDateTime.now()
        val keyHolder = GeneratedKeyHolder()

        jdbcClient.sql(
            """
            INSERT INTO tasks (title, description, status, created_at, updated_at)
            VALUES (:title, :description, :status, :createdAt, :updatedAt)
            """
        )
            .param("title", title)
            .param("description", description)
            .param("status", TaskStatus.NEW.name)
            .param("createdAt", now)
            .param("updatedAt", now)
            .update(keyHolder, "id")

        val id = keyHolder.key!!.toLong()
        return findById(id)!!
    }

    override fun findById(id: Long): Task? =
        jdbcClient.sql("SELECT * FROM tasks WHERE id = :id")
            .param("id", id)
            .query(ROW_MAPPER)
            .optional()
            .orElse(null)

    override fun findAll(page: Int, size: Int, status: TaskStatus?): List<Task> =
        if (status != null) {
            jdbcClient.sql(
                "SELECT * FROM tasks WHERE status = :status ORDER BY created_at DESC LIMIT :size OFFSET :offset"
            )
                .param("status", status.name)
                .param("size", size)
                .param("offset", page * size)
        } else {
            jdbcClient.sql(
                "SELECT * FROM tasks ORDER BY created_at DESC LIMIT :size OFFSET :offset"
            )
                .param("size", size)
                .param("offset", page * size)
        }.query(ROW_MAPPER).list()

    override fun countAll(status: TaskStatus?): Long =
        if (status != null) {
            jdbcClient.sql("SELECT COUNT(*) FROM tasks WHERE status = :status")
                .param("status", status.name)
                .query(Long::class.java)
                .single()
        } else {
            jdbcClient.sql("SELECT COUNT(*) FROM tasks")
                .query(Long::class.java)
                .single()
        }

    override fun updateStatus(id: Long, status: TaskStatus): Task? {
        val updatedAt = LocalDateTime.now()
        val affected = jdbcClient.sql(
            "UPDATE tasks SET status = :status, updated_at = :updatedAt WHERE id = :id"
        )
            .param("status", status.name)
            .param("updatedAt", updatedAt)
            .param("id", id)
            .update()

        return if (affected > 0) findById(id) else null
    }

    override fun deleteById(id: Long): Boolean =
        jdbcClient.sql("DELETE FROM tasks WHERE id = :id")
            .param("id", id)
            .update() > 0

    companion object {
        private val ROW_MAPPER = RowMapper<Task> { rs: ResultSet, _ ->
            Task(
                id = rs.getLong("id"),
                title = rs.getString("title"),
                description = rs.getString("description"),
                status = TaskStatus.valueOf(rs.getString("status")),
                createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
                updatedAt = rs.getTimestamp("updated_at").toLocalDateTime(),
            )
        }
    }
}
