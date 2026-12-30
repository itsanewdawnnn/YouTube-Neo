package com.youtubeneo.app.common.misc;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build.VERSION;
import android.os.Bundle;

import androidx.annotation.NonNull;

import com.youtubeneo.app.common.R;
import com.youtubeneo.sharedutils.helpers.AppInfoHelpers;
import com.youtubeneo.sharedutils.helpers.PermissionHelpers;

public class BackupReceiverActivity extends Activity {
    private BackupAndRestoreHelper mRestoreHelper;
    private Runnable mPendingHandler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mRestoreHelper = new BackupAndRestoreHelper(this);
        confirmRestore(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        confirmRestore(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == PermissionHelpers.REQUEST_EXTERNAL_STORAGE) {
            if (grantResults.length >= 1 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (mPendingHandler != null) {
                    mPendingHandler.run();
                    mPendingHandler = null;
                }
            }
            finish();
        }
    }

    private void confirmRestore(Intent intent) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.app_restore)
                .setMessage(R.string.backup_restore_confirm)
                .setPositiveButton(R.string.btn_confirm, (dialog, which) -> startRestore(intent))
                .setNegativeButton(R.string.cancel_dialog, (dialog, which) -> finish())
                .setOnCancelListener(dialog -> finish())
                .show();
    }

    private void startRestore(Intent intent) {
        if (PermissionHelpers.hasStoragePermissions(this) || AppInfoHelpers.getRealSdkVersion(this) > 29) {
            mRestoreHelper.handleIncomingZip(intent);
            finish();
        } else {
            mPendingHandler = () -> mRestoreHelper.handleIncomingZip(intent);
            PermissionHelpers.verifyStoragePermissions(this);
        }
    }
}
