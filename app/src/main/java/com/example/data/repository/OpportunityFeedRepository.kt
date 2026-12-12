package com.example.data.repository

import android.util.Log
import androidx.core.text.HtmlCompat
import com.example.core.UserPreferencesManager
import com.example.data.local.CachedOpportunityEntity
import com.example.data.local.OpportunityDao
import com.example.data.model.Opportunity
import com.example.data.model.OpportunityCategory
import com.example.data.model.OpportunityStatus
import com.example.data.model.OpportunityType
import com.example.data.model.OriginSource
import com.example.data.remote.ArbeitnowApi
import com.example.data.remote.LiveOpportunityServiceFactory
import com.example.data.remote.RemotiveApi
import com.example.data.remote.TheMuseApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FeedSyncResult(
    val count: Int,
    val fromCacheOnly: Boolean,
    val errorMessage: String? = null
)

class OpportunityFeedRepository(
    private val dao: OpportunityDao,
    private val prefsManager: UserPreferencesManager,
    private val remotiveApi: RemotiveApi = LiveOpportunityServiceFactory.remotiveApi,
    private val arbeitnowApi: ArbeitnowApi = LiveOpportunityServiceFactory.arbeitnowApi,
    private val theMuseApi: TheMuseApi = LiveOpportunityServiceFactory.theMuseApi
) {
    fun observeCachedOpportunities(): Flow<List<Opportunity>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun refreshLiveFeeds(): FeedSyncResult = withContext(Dispatchers.IO) {
        val fetched = mutableListOf<Opportunity>()
        val errors = mutableListOf<String>()

        coroutineScope {
            val remotiveJob = async {
                try {
                    val response = remotiveApi.getRemoteJobs(limit = 30)
                    response.jobs.mapNotNull { dto ->
                        if (dto.url.isBlank() || dto.title.isBlank()) return@mapNotNull null
                        val type = if ("freelance" in dto.jobType.lowercase() || "contract" in dto.jobType.lowercase()) {
                            OpportunityType.FREELANCE
                        } else {
                            OpportunityType.REMOTE
                        }
                        val location = dto.location.ifBlank { "Worldwide" }
                        Opportunity(
                            id = "remotive_${dto.id}",
                            title = dto.title.trim(),
                            organization = dto.companyName.ifBlank { "Remotive Partner" }.trim(),
                            category = OpportunityCategory.fromRaw(dto.category),
                            type = type,
                            city = location,
                            country = location,
                            remote = true,
                            description = stripHtml(dto.description).take(2200),
                            sourceName = "Remotive",
                            sourceUrl = ensureHttps(dto.url),
                            publishedDateText = dto.publicationDate.take(10).ifBlank { "Recent" },
                            salaryOrFunding = dto.salary?.takeIf { it.isNotBlank() },
                            origin = OriginSource.REMOTIVE,
                            status = OpportunityStatus.APPROVED
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Remotive API fetch failed", e)
                    errors.add("Remotive: ${e.localizedMessage ?: "error"}")
                    emptyList()
                }
            }

            val arbeitnowJob = async {
                try {
                    val response = arbeitnowApi.getJobBoard()
                    response.data.take(30).mapNotNull { dto ->
                        if (dto.url.isBlank() || dto.title.isBlank()) return@mapNotNull null
                        val jobTypesLower = dto.jobTypes.joinToString(" ").lowercase()
                        val type = when {
                            "intern" in jobTypesLower || "werkstudent" in jobTypesLower -> OpportunityType.INTERNSHIP
                            "freelance" in jobTypesLower || "contract" in jobTypesLower -> OpportunityType.FREELANCE
                            dto.remote -> OpportunityType.REMOTE
                            else -> OpportunityType.JOB
                        }
                        val dateText = if (dto.createdAt > 0L) {
                            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(dto.createdAt * 1000L))
                        } else {
                            "Recent"
                        }
                        val catHint = (dto.tags + dto.title).joinToString(" ")
                        Opportunity(
                            id = "arbeitnow_${sanitizeId(dto.slug.ifBlank { dto.title.hashCode().toString() })}",
                            title = dto.title.trim(),
                            organization = dto.companyName.ifBlank { "Arbeitnow Employer" }.trim(),
                            category = OpportunityCategory.fromRaw(catHint),
                            type = type,
                            city = dto.location.ifBlank { if (dto.remote) "Remote" else "Europe" },
                            country = if (dto.remote) "Remote / Europe" else dto.location.ifBlank { "Europe" },
                            remote = dto.remote,
                            description = stripHtml(dto.description).take(2200),
                            sourceName = "Arbeitnow",
                            sourceUrl = ensureHttps(dto.url),
                            publishedDateText = dateText,
                            salaryOrFunding = dto.jobTypes.firstOrNull()?.takeIf { it.isNotBlank() },
                            origin = OriginSource.ARBEITNOW,
                            status = OpportunityStatus.APPROVED
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Arbeitnow API fetch failed", e)
                    errors.add("Arbeitnow: ${e.localizedMessage ?: "error"}")
                    emptyList()
                }
            }

            val museJobs = async {
                try {
                    val general = theMuseApi.getJobs(page = 1, level = null)
                    val internships = theMuseApi.getJobs(page = 1, level = "Internship")
                    val combined = (internships.results.take(15) + general.results.take(20)).distinctBy { it.id }
                    combined.mapNotNull { dto ->
                        val url = dto.refs?.landingPage.orEmpty()
                        if (url.isBlank() || dto.name.isBlank()) return@mapNotNull null
                        val loc = dto.locations.firstOrNull()?.name ?: "Flexible / Global"
                        val isRemote = "remote" in loc.lowercase() || "flexible" in loc.lowercase()
                        val isInternship = dto.levels.any { "intern" in it.name.lowercase() }
                        val type = when {
                            isInternship -> OpportunityType.INTERNSHIP
                            isRemote -> OpportunityType.REMOTE
                            else -> OpportunityType.JOB
                        }
                        val cat = dto.categories.firstOrNull()?.name ?: dto.name
                        Opportunity(
                            id = "themuse_${dto.id}",
                            title = dto.name.trim(),
                            organization = dto.company?.name?.ifBlank { "The Muse Partner" } ?: "The Muse Partner",
                            category = OpportunityCategory.fromRaw(cat),
                            type = type,
                            city = loc,
                            country = loc.substringAfterLast(",").trim().ifBlank { loc },
                            remote = isRemote,
                            description = stripHtml(dto.contents).take(2200),
                            sourceName = "The Muse",
                            sourceUrl = ensureHttps(url),
                            publishedDateText = dto.publicationDate.take(10).ifBlank { "Recent" },
                            salaryOrFunding = dto.levels.firstOrNull()?.name,
                            origin = OriginSource.THE_MUSE,
                            status = OpportunityStatus.APPROVED
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "The Muse API fetch failed", e)
                    errors.add("The Muse: ${e.localizedMessage ?: "error"}")
                    emptyList()
                }
            }

            fetched.addAll(remotiveJob.await())
            fetched.addAll(arbeitnowJob.await())
            fetched.addAll(museJobs.await())
        }

        if (fetched.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val entities = fetched.distinctBy { it.id }.map { CachedOpportunityEntity.fromDomain(it, now) }
            dao.clearAll()
            dao.upsertAll(entities)
            prefsManager.setLastSyncedTimestamp(now)
            FeedSyncResult(count = entities.size, fromCacheOnly = false)
        } else {
            val cached = dao.getAllOnce()
            FeedSyncResult(
                count = cached.size,
                fromCacheOnly = true,
                errorMessage = errors.joinToString(" | ").ifBlank { null }
            )
        }
    }

    private fun ensureHttps(url: String): String {
        val trimmed = url.trim()
        return when {
            trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
            else -> "https://$trimmed"
        }
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(90)

    private fun stripHtml(html: String): String {
        if (html.isBlank()) return ""
        return try {
            HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT)
                .toString()
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
        } catch (_: Exception) {
            html.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()
        }
    }

    companion object {
        private const val TAG = "OpportunityFeedRepo"
    }
}
