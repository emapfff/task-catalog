package com.example.tasks_catalog.repository

import com.example.tasks_catalog.model.Task
import com.example.tasks_catalog.model.TaskStatus

interface TaskRepository {
    fun save(title: String, description: String?): Task
    fun findById(id: Long): Task?
    fun findAll(page: Int, size: Int, status: TaskStatus?): List<Task>
    fun countAll(status: TaskStatus?): Long
    fun updateStatus(id: Long, status: TaskStatus): Task?
    fun deleteById(id: Long): Boolean
}
