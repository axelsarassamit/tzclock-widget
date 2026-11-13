package dev.axels.tzclock

import androidx.test.platform.app.InstrumentationRegistry
import dev.axels.tzclock.data.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Optional private-link smoke test. Pass albumUrl privately; never embed account data. */
class SharedAlbumLiveTest {
    @Test fun sharedAlbumRefreshesAndCachesUsablePhoto() {
        val url = InstrumentationRegistry.getArguments().getString("albumUrl").orEmpty()
        assumeTrue("A private test album link was not supplied", url.isNotBlank())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = SharedAlbumRepository(context)
        val options = WidgetOptions(googleAlbumUrl=url, albumWifiOnly=false)
        repository.refresh(url, options, force=true)
        val snapshot = repository.snapshot(url)
        assertNotNull(repository.status(url), snapshot)
        assertTrue("Test album has no media", snapshot!!.photos.isNotEmpty())
        assertTrue("No usable photo was cached", snapshot.photos.any {
            SharedAlbumRepository.photoFile(context,it.url).isFile
        })
        val ids = snapshot.photos.map { it.id }
        repository.refresh(url, options, force=true)
        assertEquals(ids, repository.snapshot(url)!!.photos.map { it.id })
    }
}
