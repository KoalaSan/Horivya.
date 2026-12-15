package com.riyadmondol2006.taskfern.domain

import com.horivya.app.data.db.TaskEntity
import com.horivya.app.domain.PlanningTask
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskDurationTest {
    @Test fun explicitTaskDurationWinsOverDefaultAndNoteFallback() {
        val task = TaskEntity(id = 1, title = "Deep work", estimatedMinutes = 303, notes = "duration: 30", createdAt = 1, updatedAt = 1)
        assertEquals(303, PlanningTask.from(task).durationMinutes)
    }
}
