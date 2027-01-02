package com.lumi.app.perf

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.lumi.data.crypto.CryptoManager
import com.lumi.data.local.prefs.PreferencesDataSource
import com.lumi.data.repository.PreferencesRepositoryImpl
import com.lumi.domain.sync.NoOpCloudSync
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Her preferences are one object in the process, not one per screen.
 *
 * The slowness report could not be pinned on a guess, but this was a real, measurable cost: every
 * screen that read her preferences turned the stored values into its own copy, and each of those
 * copies ran on the main dispatcher. Five screens open meant five conversions for one change. The
 * copy is shared now, and these checks hold that it stays that way.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SharedPreferencesCopyTest {

    private fun repository(context: Context) = PreferencesRepositoryImpl(
        dataSource = PreferencesDataSource(context),
        cloudSync = NoOpCloudSync,
        crypto = CryptoManager()
    )

    @Test
    fun everyScreenReadsTheSameCopy() = runBlocking {
        val repo = repository(ApplicationProvider.getApplicationContext())
        val first = withTimeout(10_000) { repo.observe().first() }
        val second = withTimeout(10_000) { repo.observe().first() }
        assertSame("two screens were handed two different copies", first, second)
    }

    @Test
    fun oneChangeIsConvertedOnceNoMatterHowManyScreensRead() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataSource = PreferencesDataSource(context)
        val repo = PreferencesRepositoryImpl(dataSource, NoOpCloudSync, CryptoManager())
        // The eager copy is made when the repository is built; everything after this is per change.
        withTimeout(10_000) { repo.observe().first() }
        // Let the first copy settle before counting, so the count is the change and nothing else.
        kotlinx.coroutines.delay(400)
        val before = repo.conversions

        val readers = (1..5).map { async { repo.observe().first { it.lastTab == "cycle" } } }
        dataSource.edit { prefs ->
            prefs[PreferencesDataSource.LAST_TAB] = "cycle"
        }
        withTimeout(10_000) { readers.awaitAll() }

        val conversions = repo.conversions - before
        assertEquals(
            "one change was converted $conversions times for five readers",
            1,
            conversions
        )
        assertTrue("the copy was never converted at all", repo.conversions > 0)
    }
}
