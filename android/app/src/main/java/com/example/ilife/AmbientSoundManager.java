package com.example.ilife;

import android.content.Context;
import android.media.MediaPlayer;

public class AmbientSoundManager {
    private MediaPlayer mediaPlayer;
    private String currentTrack = "";

    public void playSound(Context context, int rawResId, String trackName) {
        stop();
        try {
            mediaPlayer = MediaPlayer.create(context, rawResId);
            if (mediaPlayer != null) {
                mediaPlayer.setLooping(true);
                mediaPlayer.start();
                currentTrack = trackName;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void stop() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception ignored) {
            } finally {
                mediaPlayer = null;
                currentTrack = "";
            }
        }
    }

    public boolean isPlaying() {
        return mediaPlayer != null && mediaPlayer.isPlaying();
    }

    public String getCurrentTrack() {
        return currentTrack;
    }
}