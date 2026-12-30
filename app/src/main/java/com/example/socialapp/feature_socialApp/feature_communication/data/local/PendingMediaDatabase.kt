package com.example.socialapp.feature_socialApp.feature_communication.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// DATABASE + HILT


@Database(
    entities = [PendingMessageEntity::class, PendingAttachmentEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PendingMediaDatabase : RoomDatabase() {
    abstract fun pendingMediaDao(): PendingMediaDao
}

@Module
@InstallIn(SingletonComponent::class)
object PendingMediaDatabaseModule {

    @Provides
    @Singleton
    fun providePendingMediaDatabase(@ApplicationContext context: Context): PendingMediaDatabase =
        Room.databaseBuilder(context, PendingMediaDatabase::class.java, "pending_media.db").build()

    @Provides
    fun providePendingMediaDao(database: PendingMediaDatabase): PendingMediaDao =
        database.pendingMediaDao()
}