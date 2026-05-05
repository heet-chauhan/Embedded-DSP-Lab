package com.ece420.lab7;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

import androidx.core.app.ActivityCompat;

public class AudioRecorder {

    private AudioRecord audioRecord;
    private boolean isRecording = false;

    private int sampleRate = 44100;
    private int bufferSize;

    public interface AudioCallback {
        void onAudioData(short[] data);
    }

    private AudioCallback callback;

    public AudioRecorder(AudioCallback callback) {
        this.callback = callback;

        bufferSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
        );

        audioRecord = new AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
        );
    }

    public void start() {
        isRecording = true;
        audioRecord.startRecording();

        new Thread(() -> {
            short[] buffer = new short[bufferSize];

            while (isRecording) {
                int read = audioRecord.read(buffer, 0, buffer.length);

                if (read > 0 && callback != null) {
                    callback.onAudioData(buffer.clone());
                }
            }
        }).start();
    }

    public void stop() {
        isRecording = false;
        audioRecord.stop();
    }
}