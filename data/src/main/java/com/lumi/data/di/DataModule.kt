package com.lumi.data.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.lumi.data.local.db.ChatDao
import com.lumi.data.local.db.CheckInDao
import com.lumi.data.local.db.CycleDao
import com.lumi.data.local.db.JournalDao
import com.lumi.data.local.db.MemoryDao
import com.lumi.data.local.db.LumiDatabase
import com.lumi.data.repository.CheckInRepositoryImpl
import com.lumi.data.repository.CycleRepositoryImpl
import com.lumi.data.repository.JournalRepositoryImpl
import com.lumi.data.repository.MemoryRepositoryImpl
import com.lumi.data.repository.NourishRepositoryImpl
import com.lumi.data.repository.PreferencesRepositoryImpl
import com.lumi.domain.repository.CheckInRepository
import com.lumi.domain.repository.CycleRepository
import com.lumi.data.ai.LumiAiClient
import com.lumi.domain.ai.AiReplyProvider
import com.lumi.domain.repository.ConversationRepository
import com.lumi.data.repository.ConversationRepositoryImpl
import com.lumi.domain.memory.MemoryStore
import com.lumi.domain.repository.JournalRepository
import com.lumi.domain.repository.NourishRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindCycleRepository(impl: CycleRepositoryImpl): CycleRepository

    @Binds
    abstract fun bindCheckInRepository(impl: CheckInRepositoryImpl): CheckInRepository

    @Binds
    abstract fun bindJournalRepository(impl: JournalRepositoryImpl): JournalRepository

    @Binds
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindAiReplyProvider(impl: LumiAiClient): AiReplyProvider

    @Binds
    abstract fun bindConversationRepository(impl: ConversationRepositoryImpl): ConversationRepository

    @Binds
    abstract fun bindMemoryStore(impl: MemoryRepositoryImpl): MemoryStore

    @Binds
    abstract fun bindNourishRepository(impl: NourishRepositoryImpl): NourishRepository

    @Binds
    abstract fun bindEducationRepository(
        impl: com.lumi.data.education.EducationRepositoryImpl
    ): com.lumi.domain.education.EducationRepository

    @Binds
    abstract fun bindSearchRepository(
        impl: com.lumi.data.search.SearchRepositoryImpl
    ): com.lumi.domain.search.SearchRepository

    @Binds
    abstract fun bindDataControl(impl: com.lumi.data.repository.DataControlImpl): com.lumi.domain.privacy.DataControl

    @Binds
    abstract fun bindShoppingListRepository(
        impl: com.lumi.data.repository.ShoppingListRepositoryImpl
    ): com.lumi.domain.repository.ShoppingListRepository

    companion object {

        @Provides
        @Singleton
        fun provideDatabase(@ApplicationContext context: Context): LumiDatabase =
            Room.databaseBuilder(context, LumiDatabase::class.java, "lumi.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .build()

        @Provides
        fun provideCycleDao(database: LumiDatabase): CycleDao = database.cycleDao()

        @Provides
        fun provideCheckInDao(database: LumiDatabase): CheckInDao = database.checkInDao()

        @Provides
        fun provideJournalDao(database: LumiDatabase): JournalDao = database.journalDao()

        @Provides
        fun provideChatDao(database: LumiDatabase): ChatDao = database.chatDao()

        @Provides
        fun provideMemoryDao(database: LumiDatabase): MemoryDao = database.memoryDao()

        /**
         * Adds what a check-in and a period can now carry: symptoms, energy, sleep, an end
         * date, flow, spotting and her note. Existing rows keep their values and read back as
         * "not answered", which is exactly what they are.
         */
        /**
         * Lumi can now keep what she remembers of her own words. Nothing of hers moves, and the
         * table starts empty: memory only ever grows from something she says after this update.
         */
        /**
         * The journal can carry how she felt, her own tags, and a note only she reads. Entries
         * she already wrote keep their words and read back with none of the three, which is
         * exactly what they are.
         */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `journal_entries` ADD COLUMN `mood` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `journal_entries` ADD COLUMN `tagsCipher` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `journal_entries` ADD COLUMN `noteCipher` TEXT")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `lumi_memory` (" +
                        "`id` TEXT NOT NULL, `type` TEXT NOT NULL, `labelCipher` TEXT NOT NULL, " +
                        "`source` TEXT NOT NULL, `sensitivity` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, `lastConfirmedAt` INTEGER NOT NULL, " +
                        "`expiresAt` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `lumi_memory_tombstone` (" +
                        "`id` TEXT NOT NULL, `at` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `check_ins` ADD COLUMN `symptoms` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `check_ins` ADD COLUMN `energy` INTEGER")
                db.execSQL("ALTER TABLE `check_ins` ADD COLUMN `sleep` INTEGER")
                db.execSQL("ALTER TABLE `cycle_entries` ADD COLUMN `endEpochDay` INTEGER")
                db.execSQL("ALTER TABLE `cycle_entries` ADD COLUMN `flow` TEXT")
                db.execSQL("ALTER TABLE `cycle_entries` ADD COLUMN `spotting` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `cycle_entries` ADD COLUMN `notesCipher` TEXT")
            }
        }

        /**
         * The conversation is encrypted from now on, so the plain-text column goes. The table
         * only ever existed in development builds, so there is nothing of hers to carry over.
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `chat_messages`")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `chat_messages` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`fromLumi` INTEGER NOT NULL, " +
                        "`textCipher` TEXT NOT NULL, " +
                        "`atMillis` INTEGER NOT NULL, " +
                        "`state` TEXT NOT NULL)"
                )
            }
        }

        /** Adds the conversation table without touching her existing records. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `chat_messages` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`fromLumi` INTEGER NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`atMillis` INTEGER NOT NULL, " +
                        "`state` TEXT NOT NULL)"
                )
            }
        }
    }
}
