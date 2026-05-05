package com.ece420.lab7;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class MainActivity extends Activity {

    private static final int AUDIO_PERMISSION_CODE = 1;
    private static final int SAMPLE_RATE = 44100;
    private static final int MAX_RECORD_SECONDS = 12;

    private Button recordButton;
    private Button processButton;
    private Button playOriginalButton;
    private Button playVocalsButton;
    private Button playMusicButton;
    private Button playRobotVocalsButton;
    private Button playRobotMixButton;

    private TextView statusText;
    private TextView pitchText;
    private TextView infoText;
    private SeekBar pitchSlider;

    private AudioRecorder audioRecorder;
    private AudioOutputPlayer audioOutputPlayer;
    private KaraokeSeparator karaokeSeparator;

    private boolean isRecording = false;

    private final ArrayList<Short> recordedSamples = new ArrayList<>();

    private short[] originalAudio;
    private short[] vocalAudio;
    private short[] musicAudio;
    private short[] robotVocalAudio;
    private short[] robotMixAudio;

    private int pitchSemitones = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recordButton = findViewById(R.id.recordButton);
        processButton = findViewById(R.id.processButton);
        playOriginalButton = findViewById(R.id.playOriginalButton);
        playVocalsButton = findViewById(R.id.playVocalsButton);
        playMusicButton = findViewById(R.id.playMusicButton);
        playRobotVocalsButton = findViewById(R.id.playRobotVocalsButton);
        playRobotMixButton = findViewById(R.id.playRobotMixButton);

        statusText = findViewById(R.id.statusText);
        pitchText = findViewById(R.id.pitchText);
        infoText = findViewById(R.id.infoText);
        pitchSlider = findViewById(R.id.pitchSlider);

        audioOutputPlayer = new AudioOutputPlayer();
        karaokeSeparator = new KaraokeSeparator();

        if (!hasAudioPermission()) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    AUDIO_PERMISSION_CODE
            );
        }

        audioRecorder = new AudioRecorder(data -> {
            synchronized (recordedSamples) {
                int maxSamples = SAMPLE_RATE * MAX_RECORD_SECONDS;

                for (short sample : data) {
                    if (recordedSamples.size() < maxSamples) {
                        recordedSamples.add(sample);
                    }
                }

                if (recordedSamples.size() >= maxSamples && isRecording) {
                    runOnUiThread(this::stopRecording);
                    return;
                }
            }

            runOnUiThread(() -> {
                double seconds = recordedSamples.size() / (double) SAMPLE_RATE;
                statusText.setText("RECORDING");
                infoText.setText("Recorded: " + String.format("%.1f", seconds)
                        + " / " + MAX_RECORD_SECONDS + " seconds");
            });
        });

        recordButton.setOnClickListener(v -> {
            if (!isRecording) {
                startRecording();
            } else {
                stopRecording();
            }
        });

        processButton.setOnClickListener(v -> processRecording());

        playOriginalButton.setOnClickListener(v -> {
            if (originalAudio != null) {
                statusText.setText("PLAYING ORIGINAL");
                audioOutputPlayer.play(originalAudio, pitchSemitones);
            } else {
                statusText.setText("NO ORIGINAL AUDIO");
                infoText.setText("Record a sample first.");
            }
        });

        playVocalsButton.setOnClickListener(v -> {
            if (vocalAudio != null) {
                statusText.setText("PLAYING VOCALS");
                audioOutputPlayer.play(vocalAudio, pitchSemitones);
            } else {
                statusText.setText("NO VOCAL AUDIO");
                infoText.setText("Process a recording first.");
            }
        });

        playMusicButton.setOnClickListener(v -> {
            if (musicAudio != null) {
                statusText.setText("PLAYING MUSIC");
                audioOutputPlayer.play(musicAudio, pitchSemitones);
            } else {
                statusText.setText("NO MUSIC AUDIO");
                infoText.setText("Process a recording first.");
            }
        });

        playRobotVocalsButton.setOnClickListener(v -> {
            if (robotVocalAudio != null) {
                statusText.setText("PLAYING ROBOT VOCALS");
                audioOutputPlayer.play(robotVocalAudio, pitchSemitones);
            } else {
                statusText.setText("NO ROBOT VOCALS");
                infoText.setText("Process a recording first.");
            }
        });

        playRobotMixButton.setOnClickListener(v -> {
            if (robotMixAudio != null) {
                statusText.setText("PLAYING ROBOT + MUSIC");
                audioOutputPlayer.play(robotMixAudio, pitchSemitones);
            } else {
                statusText.setText("NO ROBOT MIX");
                infoText.setText("Process a recording first.");
            }
        });

        pitchSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                pitchSemitones = progress - 12;
                pitchText.setText("Pitch Shift: " + pitchSemitones + " semitones");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                // Not needed
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                // Not needed
            }
        });
    }

    private void startRecording() {
        if (!hasAudioPermission()) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    AUDIO_PERMISSION_CODE
            );
            return;
        }

        audioOutputPlayer.stop();

        synchronized (recordedSamples) {
            recordedSamples.clear();
        }

        originalAudio = null;
        vocalAudio = null;
        musicAudio = null;
        robotVocalAudio = null;
        robotMixAudio = null;

        isRecording = true;

        recordButton.setText("STOP");
        statusText.setText("RECORDING");
        infoText.setText("Play a song near the tablet microphone. Max recording: "
                + MAX_RECORD_SECONDS + " seconds.");

        audioRecorder.start();
    }

    private void stopRecording() {
        if (!isRecording) {
            return;
        }

        isRecording = false;
        recordButton.setText("RECORD");

        audioRecorder.stop();

        synchronized (recordedSamples) {
            originalAudio = new short[recordedSamples.size()];

            for (int i = 0; i < recordedSamples.size(); i++) {
                originalAudio[i] = recordedSamples.get(i);
            }
        }

        statusText.setText("RECORDED");
        infoText.setText("Recorded "
                + String.format("%.1f", originalAudio.length / (double) SAMPLE_RATE)
                + " seconds. Press PROCESS.");
    }

    private void processRecording() {
        if (originalAudio == null || originalAudio.length == 0) {
            statusText.setText("NO AUDIO");
            infoText.setText("Record a sample first.");
            return;
        }

        statusText.setText("PROCESSING");
        infoText.setText("Separating vocals/music and creating robot effects...");

        setButtonsEnabled(false);

        new Thread(() -> {
            try {
                KaraokeSeparator.SeparationResult result =
                        karaokeSeparator.separate(originalAudio);

                vocalAudio = result.vocals;
                musicAudio = result.music;

                robotVocalAudio = AudioEffects.makeRobotVoice(vocalAudio, 55.0);

                robotMixAudio = AudioEffects.mix(
                        robotVocalAudio,
                        musicAudio,
                        1.00,
                        0.85
                );

                runOnUiThread(() -> {
                    statusText.setText("PROCESSED");
                    infoText.setText("Ready: play vocals, music, robot vocals, or robot + music.");
                    setButtonsEnabled(true);
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    statusText.setText("PROCESS FAILED");
                    infoText.setText("Error: " + e.getMessage());
                    setButtonsEnabled(true);
                });
            }
        }).start();
    }

    private void setButtonsEnabled(boolean enabled) {
        recordButton.setEnabled(enabled);
        processButton.setEnabled(enabled);
        playOriginalButton.setEnabled(enabled);
        playVocalsButton.setEnabled(enabled);
        playMusicButton.setEnabled(enabled);
        playRobotVocalsButton.setEnabled(enabled);
        playRobotMixButton.setEnabled(enabled);
    }

    private boolean hasAudioPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (audioRecorder != null) {
            audioRecorder.release();
        }

        if (audioOutputPlayer != null) {
            audioOutputPlayer.stop();
        }
    }
}