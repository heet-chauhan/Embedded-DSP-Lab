package com.ece420.lab7;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends Activity {

    private static final int AUDIO_PERMISSION_CODE = 1;

    private Button startButton;
    private TextView statusText;

    private boolean isRunning = false;

    private AudioRecorder audioRecorder;
    private AudioPlayer audioPlayer;

    private Thread pulseThread;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        startButton = findViewById(R.id.startButton);
        statusText = findViewById(R.id.statusText);

        // Request mic permission
        if (!hasAudioPermission()) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    AUDIO_PERMISSION_CODE
            );
        }

        // Initialize AudioPlayer
        audioPlayer = new AudioPlayer();

        // Initialize AudioRecorder
        audioRecorder = new AudioRecorder(data -> {

            // Simple energy calculation
            long energy = 0;
            for (short s : data) {
                energy += s * s;
            }

            String state;

            if (energy > 1e9) {
                state = "NEAR";
            } else if (energy > 5e8) {
                state = "MEDIUM";
            } else {
                state = "FAR";
            }

            runOnUiThread(() -> updateUI(state));
        });

        // Button logic
        startButton.setOnClickListener(v -> {
            if (!isRunning) {

                if (!hasAudioPermission()) return;

                startButton.setText("STOP");
                isRunning = true;

                audioRecorder.start();
                startPulseLoop();

            } else {
                startButton.setText("START");
                isRunning = false;

                stopPulseLoop();
                audioRecorder.stop();

                updateUI("READY");
            }
        });
    }

    // Start repeating pulse
    private void startPulseLoop() {
        pulseThread = new Thread(() -> {
            while (isRunning) {
                audioPlayer.play();

                try {
                    Thread.sleep(200); // 200 ms between pulses
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        });
        pulseThread.start();
    }

    // Stop pulse loop
    private void stopPulseLoop() {
        if (pulseThread != null) {
            pulseThread.interrupt();
            pulseThread = null;
        }
    }

    // Permission check
    private boolean hasAudioPermission() {
        return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED;
    }

    // Handle permission result
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }

    // UI update
    private void updateUI(String state) {
        statusText.setText(state);

        View root = findViewById(android.R.id.content);

        switch (state) {
            case "NEAR":
                root.setBackgroundColor(Color.RED);
                break;
            case "MEDIUM":
                root.setBackgroundColor(Color.YELLOW);
                break;
            case "FAR":
                root.setBackgroundColor(Color.GREEN);
                break;
            default:
                root.setBackgroundColor(Color.WHITE);
                break;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (audioRecorder != null) {
            audioRecorder.stop();
        }

        if (audioPlayer != null) {
            audioPlayer.release();
        }
    }
}