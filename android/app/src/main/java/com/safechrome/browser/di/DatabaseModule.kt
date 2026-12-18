package com.safechrome.browser.di

import android.content.Context
import androidx.room.Room
import com.safechrome.browser.data.local.BookmarkDao
import com.safechrome.browser.data.local.DownloadDao
import com.safechrome.browser.data.local.HistoryDao
import com.safechrome.browser.data.local.SafeBrowserDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SafeBrowserDatabase {
        return Room.databaseBuilder(
            context,
            SafeBrowserDatabase::class.java,
            "safechrome_database"
        ).build()
    }

    @Provides
    fun provideBookmarkDao(database: SafeBrowserDatabase): BookmarkDao {
        return database.bookmarkDao()
    }

    @Provides
    fun provideHistoryDao(database: SafeBrowserDatabase): HistoryDao {
        return database.historyDao()
    }

    @Provides
    fun provideDownloadDao(database: SafeBrowserDatabase): DownloadDao {
        return database.downloadDao()
    }
}
