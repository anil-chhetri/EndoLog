package com.endolog.core.data.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.endolog.core.data.security.KeyManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

interface DatabaseOpenHelperFactoryProvider {
  val isSqlCipherEnabled: Boolean

  fun createFactory(): SupportSQLiteOpenHelper.Factory
}

class SqlCipherOpenHelperFactoryProvider @Inject constructor(
  private val keyManager: KeyManager,
) : DatabaseOpenHelperFactoryProvider {

  override val isSqlCipherEnabled: Boolean = true

  override fun createFactory(): SupportSQLiteOpenHelper.Factory {
    System.loadLibrary("sqlcipher")
    val passphrase = keyManager.getOrCreateDatabasePassphrase()
    return SupportOpenHelperFactory(passphrase)
  }
}

/**
 * Manages the encrypted Room + SQLCipher instance, allowing clean close/reopen/delete
 * for restore (T05) and permanent delete (T05) without leaking stale connections or
 * recreating deleted files while wiped.
 */
@Singleton
class EndoLogDatabaseProvider @Inject constructor(
  @ApplicationContext private val context: Context,
  private val factoryProvider: DatabaseOpenHelperFactoryProvider,
) {
  private val lock = Any()
  private val databaseGeneration = MutableStateFlow(0)
  private val isWipedState = MutableStateFlow(false)

  @Volatile
  private var instance: EndoLogDatabase? = null

  val isSqlCipherEnabled: Boolean
    get() = factoryProvider.isSqlCipherEnabled

  fun getDatabase(): EndoLogDatabase {
    synchronized(lock) {
      isWipedState.value = false
      val existing = instance
      if (existing != null) return existing
      val created = buildDatabase()
      instance = created
      databaseGeneration.value = databaseGeneration.value + 1
      return created
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  fun <T> observeWhenAvailable(
    emptyValue: T,
    flowProvider: (EndoLogDatabase) -> Flow<T>,
  ): Flow<T> =
    combine(isWipedState, databaseGeneration) { wiped, generation ->
      wiped to generation
    }.flatMapLatest { (wiped, _) ->
      if (wiped) {
        flowOf(emptyValue)
      } else {
        flowProvider(getDatabase())
      }
    }

  fun closeAndDeleteDatabaseFiles() {
    synchronized(lock) {
      isWipedState.value = true
      instance?.close()
      instance = null
      val dbFile = context.getDatabasePath(EndoLogDatabase.DATABASE_NAME)
      listOf(
        dbFile,
        File("${dbFile.path}-wal"),
        File("${dbFile.path}-shm"),
        File("${dbFile.path}-journal"),
      ).forEach { file ->
        if (file.exists()) {
          file.delete()
        }
      }
    }
  }

  private fun buildDatabase(): EndoLogDatabase =
    Room.databaseBuilder(
      context.applicationContext,
      EndoLogDatabase::class.java,
      EndoLogDatabase.DATABASE_NAME,
    )
      .openHelperFactory(factoryProvider.createFactory())
      .addMigrations(*EndoLogMigrations.ALL_MIGRATIONS)
      .build()
}
