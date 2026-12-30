package app.bookspeech.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import app.bookspeech.data.db.entity.ChapterEntity

@Dao
interface ChapterDao {
    @Query("SELECT * FROM chapters WHERE id = :id")
    suspend fun get(id: String): ChapterEntity?
}
