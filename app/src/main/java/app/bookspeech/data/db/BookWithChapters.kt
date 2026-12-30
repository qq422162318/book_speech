package app.bookspeech.data.db

import androidx.room.Embedded
import androidx.room.Relation
import app.bookspeech.data.db.entity.BookEntity
import app.bookspeech.data.db.entity.ChapterEntity
import app.bookspeech.data.db.entity.toDomain
import app.bookspeech.domain.model.Book

data class BookWithChapters(
    @Embedded val book: BookEntity,
    @Relation(parentColumn = "id", entityColumn = "bookId")
    val chapters: List<ChapterEntity>,
)

fun BookWithChapters.toDomain(): Book = book.toDomain(chapters)
