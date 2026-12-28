package com.mehfil.app.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(tableName = "cached_addas")
data class CachedAdda(
    @PrimaryKey val id: String,
    val addaId: String,
    val name: String,
    val payload: String,
)

@Dao
interface AddaDao {
    @Query("SELECT * FROM cached_addas")
    suspend fun all(): List<CachedAdda>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(items: List<CachedAdda>)
}

@Database(entities = [CachedAdda::class], version = 1, exportSchema = false)
abstract class MehfilDatabase : RoomDatabase() {
    abstract fun addaDao(): AddaDao
}
