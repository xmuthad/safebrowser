package com.safechrome.browser.di

import com.safechrome.browser.data.repository.BookmarkRepositoryImpl
import com.safechrome.browser.data.repository.DownloadRepositoryImpl
import com.safechrome.browser.data.repository.HistoryRepositoryImpl
import com.safechrome.browser.domain.repository.BookmarkRepository
import com.safechrome.browser.domain.repository.DownloadRepository
import com.safechrome.browser.domain.repository.HistoryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindBookmarkRepository(impl: BookmarkRepositoryImpl): BookmarkRepository

    @Binds
    @Singleton
    abstract fun bindHistoryRepository(impl: HistoryRepositoryImpl): HistoryRepository

    @Binds
    @Singleton
    abstract fun bindDownloadRepository(impl: DownloadRepositoryImpl): DownloadRepository
}
