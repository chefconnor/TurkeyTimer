/*
 * Copyright (C) 2015 The Android Open Source Project
 * modified
 * SPDX-License-Identifier: Apache-2.0 AND GPL-3.0-only
 */

package com.best.deskclock.timer;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;

import com.best.deskclock.data.DataModel;
import com.best.deskclock.data.SettingsDAO;
import com.best.deskclock.data.Timer;
import com.best.deskclock.ringtone.AsyncRingtonePlayer;
import com.best.deskclock.ringtone.RingtonePlayer;
import com.best.deskclock.utils.LogUtils;
import com.best.deskclock.utils.RingtoneUtils;
import com.best.deskclock.utils.SdkUtils;

/**
 * Manages playing the timer ringtone and vibrating the device.
 */
public abstract class TimerKlaxon {

    private static final long[] VIBRATE_PATTERN = {500, 500};

    private static boolean sStarted = false;

    private static AsyncRingtonePlayer sAsyncRingtonePlayer;

    private static RingtonePlayer sRingtonePlayer;

    private TimerKlaxon() {
    }

    public static void stop(Context context, SharedPreferences prefs) {
        if (sStarted) {
            LogUtils.i("TimerKlaxon.stop()");
            sStarted = false;
            if (SettingsDAO.isAdvancedAudioPlaybackEnabled(prefs)) {
                getRingtonePlayer(context).stop();
            } else {
                getAsyncRingtonePlayer(context).stop();
            }
            Vibrator vibrator = context.getSystemService(Vibrator.class);
            vibrator.cancel();
        }
    }

    public static void start(Context context, SharedPreferences prefs) {
        start(context, prefs, null);
    }

    public static void start(Context context, SharedPreferences prefs, Timer timer) {
        // Make sure we are stopped before starting
        stop(context, prefs);
        LogUtils.i("TimerKlaxon.start()");

        // Check for custom sound first
        Uri soundUri = null;
        if (timer != null && timer.hasCustomSound()) {
            try {
                soundUri = Uri.parse(timer.getCustomSoundUri());
                LogUtils.i("Using custom sound for timer: " + timer.getCustomSoundLabel());
            } catch (Exception e) {
                LogUtils.w("Failed to parse custom sound URI, falling back to default", e);
                soundUri = null;
            }
        }

        // Fall back to user-selected timer ringtone if no custom sound
        if (soundUri == null) {
            if (DataModel.getDataModel().isTimerRingtoneSilent()) {
                // Special case: Silent ringtone
                LogUtils.i("Playing silent ringtone for timer");
                soundUri = null;
            } else {
                soundUri = DataModel.getDataModel().getTimerRingtoneUri();
                if (RingtoneUtils.isRandomRingtone(soundUri)) {
                    soundUri = RingtoneUtils.getRandomRingtoneUri();
                } else if (RingtoneUtils.isRandomCustomRingtone(soundUri)) {
                    soundUri = RingtoneUtils.getRandomCustomRingtoneUri();
                }
            }
        }

        // Play the sound if we have one
        if (soundUri != null) {
            // Crescendo duration always in milliseconds
            final int crescendoDuration = SettingsDAO.getTimerVolumeCrescendoDuration(prefs) * 1000;

            try {
                if (SettingsDAO.isAdvancedAudioPlaybackEnabled(prefs)) {
                    getRingtonePlayer(context).play(soundUri, crescendoDuration);
                } else {
                    getAsyncRingtonePlayer(context).play(soundUri, crescendoDuration);
                }
            } catch (Exception e) {
                LogUtils.e("Failed to play sound, trying fallback", e);
                // Try fallback to default sound
                if (timer != null && timer.hasCustomSound()) {
                    // Retry with default sound if custom sound failed
                    start(context, prefs, null);
                    return;
                }
            }
        }

        if (SettingsDAO.isTimerVibrate(prefs)) {
            final Vibrator vibrator = context.getSystemService(Vibrator.class);
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();

            if (SdkUtils.isAtLeastAndroid13()) {
                VibrationAttributes vibrationAttributes = new VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build();
                VibrationEffect vibrationEffect = VibrationEffect.createWaveform(VIBRATE_PATTERN, 0);
                vibrator.vibrate(vibrationEffect, vibrationAttributes);
            } else if (SdkUtils.isAtLeastAndroid8()) {
                VibrationEffect vibrationEffect = VibrationEffect.createWaveform(VIBRATE_PATTERN, 0);
                vibrator.vibrate(vibrationEffect, audioAttributes);
            } else {
                vibrator.vibrate(VIBRATE_PATTERN, 0, audioAttributes);
            }
        }

        sStarted = true;
    }

    public static void deactivateRingtonePlayback(SharedPreferences prefs) {
        if (SettingsDAO.isAdvancedAudioPlaybackEnabled(prefs)) {
            stopListeningToPreferences();
        } else {
            releaseResources();
        }
    }

    // MediaPlayer
    private static synchronized AsyncRingtonePlayer getAsyncRingtonePlayer(Context context) {
        if (sAsyncRingtonePlayer == null) {
            sAsyncRingtonePlayer = new AsyncRingtonePlayer(context.getApplicationContext());
        }

        return sAsyncRingtonePlayer;
    }

    public static synchronized void releaseResources() {
        if (sAsyncRingtonePlayer != null) {
            sAsyncRingtonePlayer.shutdown();
            sAsyncRingtonePlayer = null;
        }
    }

    // ExoPlayer
    private static synchronized RingtonePlayer getRingtonePlayer(Context context) {
        if (sRingtonePlayer == null) {
            sRingtonePlayer = new RingtonePlayer(context.getApplicationContext());
        }

        return sRingtonePlayer;
    }

    public static synchronized void stopListeningToPreferences() {
        if (sRingtonePlayer != null) {
            sRingtonePlayer.stopListeningToPreferences();
            sRingtonePlayer = null;
        }
    }
}
