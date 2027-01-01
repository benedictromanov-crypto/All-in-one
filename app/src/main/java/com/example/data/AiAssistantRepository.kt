package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class GeneratedTaskDraft(
    val title: String,
    val description: String,
    val priority: String,
    val category: String
)

enum class AiMode(val label: String, val systemHint: String) {
    ASSISTANT("Assistente", "Você é a IA integrada do aplicativo Central. Responda em português de forma clara, prática e objetiva."),
    SUMMARIZER("Resumir", "Resuma o texto fornecido em tópicos objetivos em português, destacando ações e decisões."),
    IDEAS("Ideias", "Gere ideias criativas, estruturadas e acionáveis em português para o tema solicitado."),
    TRANSLATOR("Tradutor", "Traduza fielmente mantendo tom e contexto natural conforme o idioma pedido."),
    EXPLAINER("Explicar", "Explique o conceito em português de forma didática, com exemplos práticos e analogias."),
    RECIPE("Receita", "Crie uma receita prática em português com ingredientes, quantidades, rendimento e passo a passo."),
    STUDY_CODE("Estudos & Código", "Ajude com estudos, exercícios, lógica ou código explicando passo a passo em português."),
    NOTE_ORGANIZER("Organizar Nota", "Reorganize o texto em título, categorias, etiquetas sugeridas e lista de próximos passos."),
    SCHEDULE("Montar Cronograma", "Monte um cronograma prático com horários, blocos de foco e pausas em português.")
}

class AiAssistantRepository {
    private val tag = "AiAssistantRepo"
    private val primaryTimeoutMs = 25_000L
    private val fallbackTimeoutMs = 35_000L

    private val transientHttpRegex = Regex("\\b(?:429|503|504)\\b")
    private val nonTransientHttpRegex = Regex("\\b(?:400|401|403)\\b")
    private val transientPhrases = listOf(
        "unavailable", "overloaded", "high demand",
        "resource exhausted", "resource_exhausted",
        "quota", "rate limit", "too many requests", "deadline exceeded"
    )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val tasksSchema = Schema.obj(
        properties = mapOf(
            "tasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Título curto e claro da tarefa"),
                        "description" to Schema.string(description = "Detalhe prático para execução"),
                        "priority" to Schema.enumeration(listOf("LOW", "MEDIUM", "HIGH", "URGENT")),
                        "category" to Schema.string(description = "Categoria sugerida")
                    )
                ),
                description = "Lista de tarefas extraídas do texto"
            )
        )
    )

    private fun tasksConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = tasksSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTasksModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = tasksConfig(ThinkingLevel.LOW))
    }

    private val fallbackTasksModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = tasksConfig(ThinkingLevel.MINIMAL))
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || nonTransientHttpRegex.containsMatchIn(msg)) return false
            return transientHttpRegex.containsMatchIn(msg) || transientPhrases.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryTextModel,
        fallback: GenerativeModel = fallbackTextModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(tag, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(tag, "Primary model transient error; falling back", e)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback) }
    }

    fun streamPrompt(mode: AiMode, userInput: String, attachedBitmap: Bitmap? = null): Flow<String> = flow {
        val fullPromptText = "${mode.systemHint}\n\nSolicitação do usuário:\n$userInput"
        val resultText = runWithFallback { model ->
            val buffer = StringBuilder()
            val flowInput = if (attachedBitmap != null) {
                val inputContent = content {
                    image(attachedBitmap)
                    text(fullPromptText)
                }
                model.generateContentStream(inputContent)
            } else {
                model.generateContentStream(fullPromptText)
            }
            flowInput.collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (resultText.isBlank()) {
            throw IllegalStateException("O modelo retornou uma resposta vazia.")
        }
    }

    suspend fun generateTasksFromText(sourceText: String): Result<List<GeneratedTaskDraft>> {
        return try {
            val jsonString = runWithFallback(primaryTasksModel, fallbackTasksModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(
                    "Extraia tarefas acionáveis em português a partir deste texto:\n$sourceText"
                ).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Resposta JSON vazia da IA."))
            }
            val root = JSONObject(jsonString)
            val arr = root.getJSONArray("tasks")
            val drafts = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        GeneratedTaskDraft(
                            title = obj.optString("title", "Tarefa").take(180),
                            description = obj.optString("description", "").take(4000),
                            priority = obj.optString("priority", "MEDIUM")
                                .takeIf { it in setOf("LOW", "MEDIUM", "HIGH", "URGENT") } ?: "MEDIUM",
                            category = obj.optString("category", "IA").take(64)
                        )
                    )
                }
            }
            Result.success(drafts)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "Structured tasks generation failed", e)
            Result.failure(e)
        }
    }
}
