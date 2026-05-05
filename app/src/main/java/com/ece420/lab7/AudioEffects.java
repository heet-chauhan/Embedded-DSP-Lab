package com.ece420.lab7;

public class AudioEffects {

    private static final int SAMPLE_RATE = 44100;

    public static short[] makeRobotVoice(short[] vocals, double carrierHz) {
        if (vocals == null || vocals.length == 0) {
            return new short[0];
        }

        short[] output = new short[vocals.length];

        for (int i = 0; i < vocals.length; i++) {
            double t = i / (double) SAMPLE_RATE;

            double carrier = Math.sin(2.0 * Math.PI * carrierHz * t);

            double dry = vocals[i];
            double wet = vocals[i] * carrier;

            double mixed = 0.35 * dry + 0.65 * wet;

            output[i] = clampToShort(mixed);
        }

        return normalize(output);
    }

    public static short[] makeHardRobotVoice(short[] vocals, double carrierHz) {
        if (vocals == null || vocals.length == 0) {
            return new short[0];
        }

        short[] output = new short[vocals.length];

        int bitCrushStep = 1024;

        for (int i = 0; i < vocals.length; i++) {
            double t = i / (double) SAMPLE_RATE;

            double carrier = Math.sin(2.0 * Math.PI * carrierHz * t);

            double dry = vocals[i];
            double wet = vocals[i] * carrier;

            double mixed = 0.25 * dry + 0.75 * wet;

            mixed = Math.round(mixed / bitCrushStep) * bitCrushStep;

            output[i] = clampToShort(mixed);
        }

        return normalize(output);
    }

    public static short[] mix(short[] vocals, short[] music, double vocalGain, double musicGain) {
        if (vocals == null && music == null) {
            return new short[0];
        }

        if (vocals == null) {
            return copyAndNormalize(music);
        }

        if (music == null) {
            return copyAndNormalize(vocals);
        }

        int length = Math.min(vocals.length, music.length);
        short[] output = new short[length];

        for (int i = 0; i < length; i++) {
            double value = vocals[i] * vocalGain + music[i] * musicGain;
            output[i] = clampToShort(value);
        }

        return normalize(output);
    }

    private static short[] copyAndNormalize(short[] input) {
        short[] copy = new short[input.length];
        System.arraycopy(input, 0, copy, 0, input.length);
        return normalize(copy);
    }

    private static short[] normalize(short[] input) {
        double max = 1.0;

        for (short sample : input) {
            max = Math.max(max, Math.abs((double) sample));
        }

        double scale = 30000.0 / max;

        short[] output = new short[input.length];

        for (int i = 0; i < input.length; i++) {
            output[i] = clampToShort(input[i] * scale);
        }

        return output;
    }

    private static short clampToShort(double value) {
        if (value > Short.MAX_VALUE) {
            return Short.MAX_VALUE;
        }

        if (value < Short.MIN_VALUE) {
            return Short.MIN_VALUE;
        }

        return (short) value;
    }
}