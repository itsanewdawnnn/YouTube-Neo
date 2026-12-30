package com.youtubeneo.app.common.misc;

import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class ZipHelper2Test {
    @Test
    public void unzipRejectsTraversalEntry() throws Exception {
        File dir = tempDir();
        File zip = new File(dir, "evil.zip");
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip))) {
            out.putNextEntry(new ZipEntry("../escape.txt"));
            out.write("escaped".getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }
        File target = new File(dir, "out");
        assertTrue(target.mkdirs());

        try {
            ZipHelper2.unzip(zip, target);
            fail("traversal entry must be rejected");
        } catch (IOException expected) {
        }

        assertFalse(new File(dir, "escape.txt").exists());
    }

    @Test
    public void unzipRejectsNonZipFile() throws Exception {
        File dir = tempDir();
        File zip = new File(dir, "corrupt.zip");
        try (FileOutputStream out = new FileOutputStream(zip)) {
            out.write("not a zip archive".getBytes(StandardCharsets.UTF_8));
        }
        File target = new File(dir, "out");
        assertTrue(target.mkdirs());

        try {
            ZipHelper2.unzip(zip, target);
            fail("non-zip input must be rejected");
        } catch (IOException expected) {
        }
    }

    @Test
    public void unzipRejectsEmptyArchive() throws Exception {
        File dir = tempDir();
        File zip = new File(dir, "empty.zip");
        try (ZipOutputStream ignored = new ZipOutputStream(new FileOutputStream(zip))) {
        }
        File target = new File(dir, "out");
        assertTrue(target.mkdirs());

        try {
            ZipHelper2.unzip(zip, target);
            fail("empty archive must be rejected");
        } catch (IOException expected) {
        }
    }

    private static File tempDir() throws IOException {
        File dir = File.createTempFile("ziphelper", ".tmp");
        assertTrue(dir.delete());
        assertTrue(dir.mkdirs());
        return dir;
    }
}
