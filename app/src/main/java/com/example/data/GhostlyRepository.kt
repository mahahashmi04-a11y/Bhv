package com.example.data

import com.example.data.db.AgentDao
import com.example.data.db.AgentStepEntity
import com.example.data.db.AgentTaskEntity
import com.example.data.db.ChatDao
import com.example.data.db.ChatMessageEntity
import kotlinx.coroutines.flow.Flow

class GhostlyRepository(
    private val chatDao: ChatDao,
    private val agentDao: AgentDao
) {
    val messages: Flow<List<ChatMessageEntity>> = chatDao.observeMessages()
    val tasks: Flow<List<AgentTaskEntity>> = agentDao.observeTasks()
    val recentSteps: Flow<List<AgentStepEntity>> = agentDao.observeRecentSteps()

    fun stepsForTask(taskId: Long): Flow<List<AgentStepEntity>> = agentDao.observeStepsForTask(taskId)

    suspend fun addMessage(
        role: String,
        content: String,
        provider: String,
        hasImage: Boolean = false
    ): Long {
        return chatDao.insert(
            ChatMessageEntity(
                role = role,
                content = content,
                provider = provider,
                hasImage = hasImage
            )
        )
    }

    suspend fun clearMessages() = chatDao.clearAll()

    suspend fun createTask(goal: String, provider: String): Long {
        return agentDao.insertTask(
            AgentTaskEntity(
                goal = goal,
                status = "RUNNING",
                provider = provider
            )
        )
    }

    suspend fun updateTask(
        taskId: Long,
        status: String,
        summary: String,
        stepCount: Int,
        provider: String
    ) {
        agentDao.updateTask(
            taskId = taskId,
            status = status,
            summary = summary,
            stepCount = stepCount,
            provider = provider
        )
    }

    suspend fun addStep(
        taskId: Long,
        stepIndex: Int,
        actionType: String,
        actionDetail: String,
        thought: String,
        status: String
    ): Long {
        return agentDao.insertStep(
            AgentStepEntity(
                taskId = taskId,
                stepIndex = stepIndex,
                actionType = actionType,
                actionDetail = actionDetail,
                thought = thought,
                status = status
            )
        )
    }

    suspend fun deleteTask(taskId: Long) = agentDao.deleteTask(taskId)

    suspend fun clearTasks() = agentDao.clearAllTasks()
}
