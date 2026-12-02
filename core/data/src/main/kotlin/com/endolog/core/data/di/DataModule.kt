package com.endolog.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.endolog.core.data.backup.SafBackupAndExportRepository
import com.endolog.core.data.export.AndroidClinicianExportRepository
import com.endolog.core.data.db.DatabaseOpenHelperFactoryProvider
import com.endolog.core.data.db.SqlCipherOpenHelperFactoryProvider
import com.endolog.core.data.log.AndroidAppLogger
import com.endolog.core.data.preferences.DataStoreAppPreferencesRepository
import com.endolog.core.data.repository.RoomClinicalDataRepository
import com.endolog.core.data.repository.RoomLongitudinalRepository
import com.endolog.core.data.repository.RoomProfileRepository
import com.endolog.core.data.repository.RoomTier2Repository
import com.endolog.core.data.repository.RoomTrackerRepository
import com.endolog.core.data.security.AndroidKeyStoreMasterCipher
import com.endolog.core.data.security.MasterKeyCipher
import com.endolog.core.domain.export.ClinicianExportRepository
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.repository.BackupAndDataControlRepository
import com.endolog.core.domain.repository.ClinicalDataRepository
import com.endolog.core.domain.repository.LongitudinalRepository
import com.endolog.core.domain.repository.ProfileRepository
import com.endolog.core.domain.repository.Tier2Repository
import com.endolog.core.domain.repository.TrackerRepository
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

  @Binds
  @Singleton
  abstract fun bindProfileRepository(
    impl: RoomProfileRepository,
  ): ProfileRepository

  @Binds
  @Singleton
  abstract fun bindClinicalDataRepository(
    impl: RoomClinicalDataRepository,
  ): ClinicalDataRepository

  @Binds
  @Singleton
  abstract fun bindTier2Repository(
    impl: RoomTier2Repository,
  ): Tier2Repository

  @Binds
  @Singleton
  abstract fun bindLongitudinalRepository(
    impl: RoomLongitudinalRepository,
  ): LongitudinalRepository

  @Binds
  @Singleton
  abstract fun bindBackupAndDataControlRepository(
    impl: SafBackupAndExportRepository,
  ): BackupAndDataControlRepository

  @Binds
  @Singleton
  abstract fun bindClinicianExportRepository(
    impl: AndroidClinicianExportRepository,
  ): ClinicianExportRepository

  @Binds
  @Singleton
  abstract fun bindTrackerRepository(
    impl: RoomTrackerRepository,
  ): TrackerRepository
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityDataBindingsModule {

  @Binds
  @Singleton
  abstract fun bindMasterKeyCipher(
    impl: AndroidKeyStoreMasterCipher,
  ): MasterKeyCipher

  @Binds
  @Singleton
  abstract fun bindDatabaseOpenHelperFactoryProvider(
    impl: SqlCipherOpenHelperFactoryProvider,
  ): DatabaseOpenHelperFactoryProvider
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
