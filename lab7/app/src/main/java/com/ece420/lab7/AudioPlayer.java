package com.ece420.lab7;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

public class AudioPlayer {

    private int sampleRate = 44100;
    private AudioTrack audioTrack;
    private short[] pulse;

    public AudioPlayer() {
        generatePulse();

        audioTrack = new AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                pulse.length * 2,
                AudioTrack.MODE_STATIC
        );

        audioTrack.write(pulse, 0, pulse.length);
    }

    // Generate a short sine wave pulse
    private void generatePulse() {
        int durationMs = 10; // 10 ms pulse
        int numSamples = sampleRate * durationMs / 1000;

        pulse = new short[numSamples];

        double freq = 4000; // 4 kHz tone

        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            pulse[i] = (short) (Math.sin(2 * Math.PI * freq * t) * 32767);
        }
    }

    // Play the pulse
    public void play() {
        audioTrack.reloadStaticData();
        audioTrack.play();
    }

    public void release() {
        audioTrack.release();
    }
}