package com.ece420.lab7;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

public class AudioOutputPlayer {

    private static final int SAMPLE_RATE = 44100;

    private AudioTrack audioTrack;

    public void play(short[] audioData, int pitchSemitones) {
        stop();

        if (audioData == null || audioData.length == 0) {
            return;
        }

        float pitchFactor = (float) Math.pow(2.0, pitchSemitones / 12.0);

        int playbackSampleRate = Math.round(SAMPLE_RATE * pitchFactor);

        if (playbackSampleRate < 4000) {
            playbackSampleRate = 4000;
        }

        if (playbackSampleRate > 96000) {
            playbackSampleRate = 96000;
        }

        int minBufferSize = AudioTrack.getMinBufferSize(
                playbackSampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
        );

        int bufferSize = Math.max(minBufferSize, audioData.length * 2);

        audioTrack = new AudioTrack.Builder()
                .setAudioAttributes(
                        new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                )
                .setAudioFormat(
                        new AudioFormat.Builder()
                                .setSampleRate(playbackSampleRate)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build();

        audioTrack.write(audioData, 0, audioData.length);
        audioTrack.play();
    }

    public void stop() {
        if (audioTrack != null) {
            try {
                audioTrack.stop();
            } catch (Exception ignored) {
            }

            audioTrack.release();
            audioTrack = null;
        }
    }
}