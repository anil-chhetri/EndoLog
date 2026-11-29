package com.endolog.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.endolog.core.data.log.AndroidAppLogger
import com.endolog.core.data.preferences.DataStoreAppPreferencesRepository
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.repository.AppPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindingsModule {

  @Binds
  @Singleton
  abstract fun bindAppLogger(impl: AndroidAppLogger): AppLogger

  @Binds
  @Singleton
  abstract fun bindAppPreferencesRepository(
    impl: DataStoreAppPreferencesRepository,
  ): AppPreferencesRepository
}

@Module
@InstallIn(SingletonComponent::class)
object DataProvidesModule {

  private const val PREFERENCES_FILE_NAME = "endolog_non_clinical_prefs"

  @Provides
  @Singleton
  fun providePreferencesDataStore(
    @ApplicationContext context: Context,
  ): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
      produceFile = { context.preferencesDataStoreFile(PREFERENCES_FILE_NAME) },
    )
}
