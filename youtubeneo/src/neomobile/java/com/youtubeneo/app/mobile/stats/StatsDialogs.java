package com.youtubeneo.app.mobile.stats;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;

import com.youtubeneo.app.R;

/** The three user-facing surfaces of the opt-in stats: first-run prompt, Settings picker, per-crash prompt. */
public final class StatsDialogs {
    private StatsDialogs() {}

    /**
     * On Home start: asks once for consent, or — if the user hasn't opted in — offers to send a
     * crash report saved from the previous run. Without a stats endpoint the consent prompt is
     * skipped and the crash report is offered for sharing through another app.
     * {@code done} runs once the dialog is closed, or right away when there's nothing to ask.
     */
    public static void maybeShowOnHome(Activity activity, Runnable done) {
        boolean configured = StatsReporter.isConfigured(activity);
        StatsPrefs.Consent consent = StatsPrefs.getConsent(activity);
        if (configured && consent == StatsPrefs.Consent.UNASKED) {
            showConsentPrompt(activity, done);
        } else if (StatsReporter.hasPendingCrash(activity)
                && (!configured || consent == StatsPrefs.Consent.OFF)) {
            showCrashPrompt(activity, done);
        } else {
            done.run();
        }
    }

    private static void showConsentPrompt(Activity activity, Runnable done) {
        new AlertDialog.Builder(activity)
                .setTitle(R.string.mobile_stats_prompt_title)
                .setMessage(R.string.mobile_stats_details)
                .setCancelable(false)
                .setPositiveButton(R.string.mobile_stats_prompt_yes, (d, w) -> setConsent(activity, true))
                .setNegativeButton(R.string.mobile_stats_prompt_no, (d, w) -> setConsent(activity, false))
                .setOnDismissListener(d -> done.run())
                .show();
    }

    private static void showCrashPrompt(Activity activity, Runnable done) {
        boolean configured = StatsReporter.isConfigured(activity);
        new AlertDialog.Builder(activity)
                .setTitle(R.string.mobile_stats_crash_title)
                .setMessage(R.string.mobile_stats_crash_message)
                .setPositiveButton(R.string.mobile_stats_crash_send, (d, w) -> {
                    if (configured) {
                        StatsReporter.sendPendingCrash(activity);
                    } else {
                        sharePendingCrash(activity);
                    }
                })
                .setNegativeButton(R.string.mobile_stats_crash_discard, (d, w) -> StatsReporter.discardPendingCrash(activity))
                .setOnCancelListener(d -> StatsReporter.discardPendingCrash(activity))
                .setOnDismissListener(d -> done.run())
                .show();
    }

    private static void sharePendingCrash(Activity activity) {
        String report = StatsReporter.pendingCrashText(activity);
        if (report == null) {
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, report);
        try {
            activity.startActivity(Intent.createChooser(send, activity.getString(R.string.mobile_stats_crash_title)));
            StatsReporter.discardPendingCrash(activity);
        } catch (Exception ignored) {
        }
    }

    /** Settings row: Off / On, with a "What's sent?" explainer. */
    public static void showSettingsPicker(Context context) {
        String[] labels = {
                context.getString(R.string.mobile_notifications_option_off),
                context.getString(R.string.mobile_notifications_option_on),
        };
        int checked = StatsPrefs.isEnabled(context) ? 1 : 0;
        new AlertDialog.Builder(context)
                .setTitle(R.string.mobile_stats_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    setConsent(context, which == 1);
                })
                .setNeutralButton(R.string.mobile_stats_whats_sent, (d, w) ->
                        new AlertDialog.Builder(context)
                                .setTitle(R.string.mobile_stats_title)
                                .setMessage(R.string.mobile_stats_details)
                                .setPositiveButton(android.R.string.ok, null)
                                .show())
                .show();
    }

    private static void setConsent(Context context, boolean on) {
        StatsPrefs.setConsent(context, on ? StatsPrefs.Consent.ON : StatsPrefs.Consent.OFF);
        if (on) {
            StatsReporter.onForeground(context);
        } else {
            StatsReporter.discardPendingCrash(context);
        }
    }
}
