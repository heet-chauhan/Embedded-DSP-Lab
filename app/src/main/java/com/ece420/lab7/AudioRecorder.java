package com.ece420.lab7;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

public class AudioRecorder {

    private AudioRecord audioRecord;
    private Thread recordingThread;

    private boolean isRecording = false;

    private static final int SAMPLE_RATE = 44100;
    private static final int BUFFER_SIZE = 2048;

    public interface AudioCallback {
        void onAudioData(short[] data);
    }

    private final AudioCallback callback;

    public AudioRecorder(AudioCallback callback) {
        this.callback = callback;

        int minBufferSize = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
        );

        int actualBufferSize = Math.max(minBufferSize, BUFFER_SIZE * 4);

        audioRecord = new AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                actualBufferSize
        );
    }

    public void start() {
        if (isRecording) {
            return;
        }

        if (audioRecord == null) {
            return;
        }

        if (audioRecord.getState() != AudioRecord.STATE_INITIALIZED) {
            return;
        }

        isRecording = true;

        audioRecord.startRecording();

        recordingThread = new Thread(() -> {
            short[] readBuffer = new short[BUFFER_SIZE];

            while (isRecording) {
                int samplesRead = audioRecord.read(
                        readBuffer,
                        0,
                        readBuffer.length
                );

                if (samplesRead > 0 && callback != null) {
                    short[] audioChunk = new short[samplesRead];

                    System.arraycopy(
                            readBuffer,
                            0,
                            audioChunk,
                            0,
                            samplesRead
                    );

                    callback.onAudioData(audioChunk);
                }
            }
        });

        recordingThread.start();
    }

    public void stop() {
        isRecording = false;

        if (recordingThread != null) {
            try {
                recordingThread.join(500);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            recordingThread = null;
        }

        if (audioRecord != null) {
            try {
                if (audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord.stop();
                }
            } catch (IllegalStateException e) {
                e.printStackTrace();
            }
        }
    }

    public void release() {
        stop();

        if (audioRecord != null) {
            audioRecord.release();
            audioRecord = null;
        }
    }

    public int getSampleRate() {
        return SAMPLE_RATE;
    }

    public int getBufferSize() {
        return BUFFER_SIZE;
    }
}