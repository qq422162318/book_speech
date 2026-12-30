package app.bookspeech.di

import android.content.Context
import androidx.room.Room
import app.bookspeech.data.db.AppDatabase
import app.bookspeech.data.db.MIGRATIONS
import app.bookspeech.data.db.dao.BookDao
import app.bookspeech.data.db.dao.ChapterDao
import app.bookspeech.data.db.dao.ReadingProgressDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    /**
     * Destructive only from 1.x. Any later schema change without a written Migration
     * fails loudly instead of quietly emptying someone's library.
     */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "bookspeech.db")
            .addMigrations(*MIGRATIONS)
            .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1)
            .build()

    @Provides
    fun provideBookDao(db: AppDatabase): BookDao = db.bookDao()

    @Provides
    fun provideChapterDao(db: AppDatabase): ChapterDao = db.chapterDao()

    @Provides
    fun provideReadingProgressDao(db: AppDatabase): ReadingProgressDao = db.readingProgressDao()
}
