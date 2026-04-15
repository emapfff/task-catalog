package com.example.tasks_catalog.exception

class TaskNotFoundException(id: Long) : RuntimeException("Task with id=$id not found")
