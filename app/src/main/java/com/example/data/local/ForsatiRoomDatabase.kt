package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.Opportunity
import com.example.data.model.OpportunityCategory
import com.example.data.model.OpportunityStatus
import com.example.data.model.OpportunityType
import com.example.data.model.OriginSource
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_opportunities")
data class CachedOpportunityEntity(
    @PrimaryKey val id: String,
    val title: String,
    val organization: String,
    val category: String,
    val opportunityType: String,
    val city: String,
    val country: String,
    val remote: Boolean,
    val description: String,
    val sourceName: String,
    val sourceUrl: String,
    val publishedDateText: String,
    val salaryOrFunding: String?,
    val origin: String,
    val fetchedAtMillis: Long
) {
    fun toDomain(): Opportunity = Opportunity(
        id = id,
        title = title,
        organization = organization,
        category = OpportunityCategory.fromRaw(category),
        type = OpportunityType.fromRaw(opportunityType),
        city = city,
        country = country,
        remote = remote,
        description = description,
        sourceName = sourceName,
        sourceUrl = sourceUrl,
        publishedDateText = publishedDateText,
        salaryOrFunding = salaryOrFunding,
        sponsored = false,
        status = OpportunityStatus.APPROVED,
        origin = OriginSource.entries.firstOrNull { it.name == origin } ?: OriginSource.REMOTIVE
    )

    companion object {
        fun fromDomain(opp: Opportunity, fetchedAt: Long): CachedOpportunityEntity =
            CachedOpportunityEntity(
                id = opp.id,
                title = opp.title,
                organization = opp.organization,
                category = opp.category.name,
                opportunityType = opp.type.name,
                city = opp.city,
                country = opp.country,
                remote = opp.remote,
                description = opp.description,
                sourceName = opp.sourceName,
                sourceUrl = opp.sourceUrl,
                publishedDateText = opp.publishedDateText,
                salaryOrFunding = opp.salaryOrFunding,
                origin = opp.origin.name,
                fetchedAtMillis = fetchedAt
            )
    }
}

@Dao
interface OpportunityDao {
    @Query("SELECT * FROM cached_opportunities ORDER BY fetchedAtMillis DESC")
    fun observeAll(): Flow<List<CachedOpportunityEntity>>

    @Query("SELECT * FROM cached_opportunities ORDER BY fetchedAtMillis DESC")
    suspend fun getAllOnce(): List<CachedOpportunityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedOpportunityEntity>)

    @Query("DELETE FROM cached_opportunities")
    suspend fun clearAll()
}

@Database(entities = [CachedOpportunityEntity::class], version = 1, exportSchema = false)
abstract class ForsatiRoomDatabase : RoomDatabase() {
    abstract fun opportunityDao(): OpportunityDao

    companion object {
        @Volatile
        private var INSTANCE: ForsatiRoomDatabase? = null

        fun getInstance(context: Context): ForsatiRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ForsatiRoomDatabase::class.java,
                    "forsati_cache.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
