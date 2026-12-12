package com.example.data.repository

import android.util.Log
import com.example.data.model.Opportunity
import com.example.data.model.UserResumeDoc
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

class AiCvRepository {

    private fun createModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )

    private val primaryReviewModel by lazy {
        createModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemPrompt = "You are a senior career coach and ATS resume specialist. Provide clear, honest, actionable resume feedback and cover pitches. Never invent fake credentials or work history the candidate did not provide."
        )
    }

    private val fallbackReviewModel by lazy {
        createModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemPrompt = "You are a senior career coach and ATS resume specialist. Provide clear, honest, actionable resume feedback and cover pitches. Never invent fake credentials or work history the candidate did not provide."
        )
    }

    fun streamCvReview(resume: UserResumeDoc, isArabic: Boolean): Flow<String> = flow {
        val prompt = buildString {
            if (isArabic) {
                appendLine("قيّم السيرة الذاتية التالية باللغة العربية بأسلوب عملي ومباشر، وقدّم:")
                appendLine("1. درجة الجاهزية التقريبية لأنظمة ATS (من 100) مع السبب.")
                appendLine("2. أبرز نقاط القوة.")
                appendLine("3. أهم التحسينات والمهارات الناقصة.")
                appendLine("4. نسخة محسّنة من النبذة المهنية بناءً فقط على المعلومات المعطاة.")
            } else {
                appendLine("Review the following CV concisely in English and provide:")
                appendLine("1. Estimated ATS Readiness Score (out of 100) with reasoning.")
                appendLine("2. Key strengths.")
                appendLine("3. Top improvements & missing keywords.")
                appendLine("4. A rewritten, stronger professional summary using ONLY the candidate's real background.")
            }
            appendLine()
            appendLine("Name: ${resume.fullName}")
            appendLine("Headline: ${resume.headline}")
            appendLine("Location: ${resume.city}, ${resume.country}")
            appendLine("Summary: ${resume.summary}")
            appendLine("Skills: ${resume.skills.joinToString(", ")}")
            appendLine("Experience: ${resume.experience}")
            appendLine("Education: ${resume.education}")
            appendLine("Languages: ${resume.languages.joinToString(", ")}")
        }

        val accumulated = StringBuilder()
        runWithFallback(primaryReviewModel, fallbackReviewModel) { model ->
            accumulated.clear()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException(
                if (isArabic) "لم يتم استلام استجابة من خدمة التحسين الذكي." else "AI model returned an empty response."
            )
        }
    }

    fun streamApplicationPitch(
        opportunity: Opportunity,
        resume: UserResumeDoc?,
        isArabic: Boolean
    ): Flow<String> = flow {
        val prompt = buildString {
            if (isArabic) {
                appendLine("اكتب رسالة تقديم احترافية ومختصرة باللغة المناسبة للفرصة التالية بناءً على بيانات السيرة الذاتية دون اختلاق خبرات غير موجودة:")
            } else {
                appendLine("Write a concise, tailored application pitch for the opportunity below based strictly on the candidate's real profile:")
            }
            appendLine("Target Role: ${opportunity.title} at ${opportunity.organization}")
            appendLine("Category: ${opportunity.category.name} | Type: ${opportunity.type.name}")
            appendLine("Summary of Role: ${opportunity.description.take(800)}")
            appendLine()
            if (resume != null) {
                appendLine("Candidate Name: ${resume.fullName}")
                appendLine("Candidate Headline: ${resume.headline}")
                appendLine("Skills: ${resume.skills.joinToString(", ")}")
                appendLine("Experience: ${resume.experience.take(600)}")
                appendLine("Education: ${resume.education.take(400)}")
            } else {
                appendLine("Candidate has not completed their CV yet; draft a clean adaptable template with clear placeholders.")
            }
        }

        val accumulated = StringBuilder()
        runWithFallback(primaryReviewModel, fallbackReviewModel) { model ->
            accumulated.clear()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("AI model returned an empty response.")
        }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary AI model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    companion object {
        private const val TAG = "AiCvRepository"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable", "overloaded", "high demand",
            "resource exhausted", "resource_exhausted",
            "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }
}
