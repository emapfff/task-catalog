package com.example.tasks_catalog

import org.testcontainers.containers.PostgreSQLContainer

object PostgresContainer {
    val instance: PostgreSQLContainer<*> by lazy {
        PostgreSQLContainer("postgres:17-alpine").also { it.start() }
    }
}
