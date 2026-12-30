package com.youtubeneo.app.mobile.update;

import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.widget.Toast;

import com.youtubeneo.sharedutils.mylogger.Log;
import com.youtubeneo.app.R;

import java.util.Locale;

/**
 * Downloads the update APK with the system {@link DownloadManager} instead of handing the URL to
 * a browser. Browser Custom Tabs (e.g. Brave) can leave the file as a hidden ".pending" download
 * stuck at 100% so the APK never appears. The system downloader always finalises the file and
 * shows a notification; {@link ApkInstaller} also opens the installer when it finishes.
 *
 * <p>The file goes to the public Downloads folder, or to the app's own external folder on Android
 * versions before 10 when the storage permission isn't granted.
 *
 * <p>Android 7.0 and older open the URL in a browser instead: their system certificate store
 * doesn't trust GitHub's download host, so {@link DownloadManager} retries forever. Browsers bring
 * their own certificates. The same fallback applies if the download can't be enqueued.
 */
public final class ApkDownloader {
    private static final String TAG = ApkDownloader.class.getSimpleName();

    private ApkDownloader() {
    }

    public static void download(Context context, String url) {
        if (url == null) {
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
            openInBrowser(context, url);
            return;
        }
        try {
            DownloadManager dm = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                throw new IllegalStateException("No DownloadManager");
            }
            String name = fileNameFor(url);
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url))
                    .setTitle(name)
                    .setMimeType("application/vnd.android.package-archive")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            long id;
            try {
                request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
                id = dm.enqueue(request);
            } catch (SecurityException e) {
                request.setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, name);
                id = dm.enqueue(request);
            }
            ApkInstaller.track(context, id);
            Toast.makeText(context, R.string.mobile_update_downloading, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Log.e(TAG, "DownloadManager failed, opening URL instead: %s", e.getMessage());
            openInBrowser(context, url);
        }
    }

    /**
     * Download file name taken from the URL path and reduced to a safe, plain {@code .apk} name.
     * Any other character (including percent-encoding and path separators) is replaced, so a URL
     * can never point the download outside the Downloads folder.
     */
    static String fileNameFor(String url) {
        String raw = null;
        try {
            String path = new java.net.URL(url).getPath();
            if (path != null) {
                int slash = path.lastIndexOf('/');
                raw = slash >= 0 ? path.substring(slash + 1) : path;
            }
        } catch (Exception ignored) {
            // fall through to the default name
        }
        return safeFileName(raw);
    }

    static String safeFileName(String raw) {
        final String fallback = "YouTubeNeo-update.apk";
        if (raw == null) {
            return fallback;
        }
        String name = raw.replaceAll("[^A-Za-z0-9._-]", "_");
        while (name.startsWith(".")) {
            name = name.substring(1);
        }
        if (name.length() > 80) {
            name = name.substring(name.length() - 80);
        }
        if (name.isEmpty() || name.contains("..") || !name.toLowerCase(Locale.ROOT).endsWith(".apk")) {
            return fallback;
        }
        return name;
    }

    private static void openInBrowser(Context context, String url) {
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) {
        }
    }
}
