package dev.axels.tzclock

import dev.axels.tzclock.data.SharedAlbumParser
import org.junit.Assert.*
import org.junit.Test

class SharedAlbumParserTest {
    private fun page(items: String, token: String = "") = """<title>Test &amp; Photos - Google Photos</title><script>AF_initDataCallback({key: 'ds:1', hash: '2', data:[null,[$items],"$token",["album"]], sideChannel: {}});</script>"""
    private fun item(id: String) = """["$id",["https://lh3.googleusercontent.com/$id",1200,800]]"""
    @Test fun extractsOnlyAlbumPhotosAndDecodesTitle() {
        val snapshot = SharedAlbumParser.parse(page(item("one")+","+item("two")))
        assertEquals(listOf("one","two"), snapshot.photos.map { it.id })
        assertEquals("Test & Photos", snapshot.title)
    }
    @Test fun freshSnapshotsReflectAdditionsAndRemovals() {
        assertEquals(listOf("one"),SharedAlbumParser.parse(page(item("one"))).photos.map { it.id })
        assertEquals(listOf("two","three"),SharedAlbumParser.parse(page(item("two")+","+item("three"))).photos.map { it.id })
        assertTrue(SharedAlbumParser.parse(page("")).photos.isEmpty())
    }
    @Test(expected=IllegalArgumentException::class) fun refusesPartialPaginatedAlbums() {
        SharedAlbumParser.parse(page(item("one"),"next-page"))
    }
    @Test(expected=IllegalArgumentException::class) fun rejectsUnknownMarkupInsteadOfReplacingCachedAlbum() {
        SharedAlbumParser.parse("<html>Sign in</html>")
    }
    @Test fun onlyAcceptsGooglePhotosSharedAlbumUrls() {
        assertEquals("https://photos.app.goo.gl/example",SharedAlbumParser.validateUrl("https://photos.app.goo.gl/example"))
        for (url in listOf("http://photos.google.com/share/example","https://evil.example/album","https://photos.google.com.evil.example/share/x","https://user:pass@photos.google.com/share/x","file:///photos")) {
            assertTrue(runCatching { SharedAlbumParser.validateUrl(url) }.isFailure)
        }
    }
}
