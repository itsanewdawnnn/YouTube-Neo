package com.youtubeneo.app.mobile.update;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The update download file name must stay a plain .apk name inside Downloads. */
public class ApkDownloaderNameTest {
    private static final String FALLBACK = "YouTubeNeo-update.apk";

    @Test
    public void keepsNormalApkName() {
        assertEquals("YouTubeNeo-1.0.1-arm64-v8a.apk",
                ApkDownloader.fileNameFor("https://github.com/x/y/releases/download/1.0.1/YouTubeNeo-1.0.1-arm64-v8a.apk"));
    }

    @Test
    public void ignoresQueryAndFragment() {
        assertEquals("YouTubeNeo-1.0.1-universal.apk",
                ApkDownloader.fileNameFor("https://example.com/a/YouTubeNeo-1.0.1-universal.apk?token=abc#frag"));
    }

    @Test
    public void blocksTraversalAndEncodedSeparators() {
        assertEquals(FALLBACK, ApkDownloader.fileNameFor("https://example.com/..%2f..%2fevil.apk"));
        assertEquals(FALLBACK, ApkDownloader.fileNameFor("https://example.com/.."));
        // Percent-encoded dots stay plain characters after sanitizing, never a parent path.
        String encoded = ApkDownloader.fileNameFor("https://example.com/%2e%2e%2fevil.apk");
        assertTrue(encoded.endsWith(".apk"));
        assertFalse(encoded.contains("/"));
        assertFalse(encoded.contains("\\"));
        assertFalse(encoded.startsWith("."));
    }

    @Test
    public void replacesOddCharacters() {
        assertEquals("bad_name_.apk", ApkDownloader.safeFileName("bad name!.apk"));
        assertEquals("a__b.apk", ApkDownloader.safeFileName("a  b.apk"));
    }

    @Test
    public void fallsBackWhenMissingOrNotApk() {
        assertEquals(FALLBACK, ApkDownloader.fileNameFor(null));
        assertEquals(FALLBACK, ApkDownloader.fileNameFor("not a url"));
        assertEquals(FALLBACK, ApkDownloader.safeFileName(null));
        assertEquals(FALLBACK, ApkDownloader.safeFileName(""));
        assertEquals(FALLBACK, ApkDownloader.safeFileName("download.zip"));
        assertEquals(FALLBACK, ApkDownloader.safeFileName("...."));
    }

    @Test
    public void stripsLeadingDotsAndCapsLength() {
        assertEquals("video.apk", ApkDownloader.safeFileName("...video.apk"));
        StringBuilder longName = new StringBuilder("x");
        for (int i = 0; i < 200; i++) {
            longName.append('a');
        }
        String result = ApkDownloader.safeFileName(longName + ".apk");
        assertEquals(80, result.length());
        assertEquals(true, result.endsWith(".apk"));
    }
}
