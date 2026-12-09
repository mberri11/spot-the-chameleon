package com.simobr.spotthechameleon.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.room.Room
import com.simobr.spotthechameleon.core.data.db.ChameleonDatabase
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.settings.Settings
import com.simobr.spotthechameleon.core.data.store.JsonFileSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    @IoDispatcher
    fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    @ApplicationScope
    fun applicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): ChameleonDatabase =
        Room.databaseBuilder(context, ChameleonDatabase::class.java, ChameleonDatabase.NAME).build()

    @Provides
    @Singleton
    fun progressStore(
        @ApplicationContext context: Context,
        @IoDispatcher io: CoroutineDispatcher,
    ): DataStore<Progress> = jsonStore(io, JsonFileSerializer(Progress.serializer(), Progress())) { context.dataStoreFile(Progress.FILE) }

    @Provides
    @Singleton
    fun settingsStore(
        @ApplicationContext context: Context,
        @IoDispatcher io: CoroutineDispatcher,
    ): DataStore<Settings> = jsonStore(io, JsonFileSerializer(Settings.serializer(), Settings())) { context.dataStoreFile(Settings.FILE) }

    /** A typed JSON DataStore (files/datastore/<name> in the app). A corrupt file is replaced with defaults. */
    fun <T> jsonStore(io: CoroutineDispatcher, serializer: JsonFileSerializer<T>, file: () -> File): DataStore<T> =
        DataStoreFactory.create(
            serializer = serializer,
            corruptionHandler = ReplaceFileCorruptionHandler { serializer.defaultValue },
            scope = CoroutineScope(io + SupervisorJob()),
            produceFile = file,
        )
}
