//package com.ece420.lab7;
//
//public class KaraokeSeparator {
//
//    private static final int FFT_SIZE = 2048;
//    private static final int HOP_SIZE = 1024;
//
//    private final SimpleFFT fft = new SimpleFFT(FFT_SIZE);
//
//    public SeparationResult separate(short[] input) {
//        short[] vocals = new short[input.length];
//        short[] music = new short[input.length];
//
//        int numFrames = 1 + (input.length - FFT_SIZE) / HOP_SIZE;
//
//        if (numFrames <= 0) {
//            return new SeparationResult(vocals, music);
//        }
//
//        double[][] magnitudes = new double[numFrames][FFT_SIZE / 2];
//        double[][] phases = new double[numFrames][FFT_SIZE / 2];
//
//        for (int frame = 0; frame < numFrames; frame++) {
//            int offset = frame * HOP_SIZE;
//
//            double[] real = new double[FFT_SIZE];
//            double[] imag = new double[FFT_SIZE];
//
//            for (int i = 0; i < FFT_SIZE; i++) {
//                real[i] = input[offset + i] * hann(i);
//                imag[i] = 0;
//            }
//
//            fft.fft(real, imag);
//
//            for (int bin = 0; bin < FFT_SIZE / 2; bin++) {
//                magnitudes[frame][bin] = Math.sqrt(real[bin] * real[bin] + imag[bin] * imag[bin]);
//                phases[frame][bin] = Math.atan2(imag[bin], real[bin]);
//            }
//        }
//
//        double[][] musicMag = new double[numFrames][FFT_SIZE / 2];
//        double[][] vocalMag = new double[numFrames][FFT_SIZE / 2];
//
//        for (int frame = 0; frame < numFrames; frame++) {
//            for (int bin = 0; bin < FFT_SIZE / 2; bin++) {
//                double background = estimateBackground(magnitudes, frame, bin);
//
//                double current = magnitudes[frame][bin];
//
//                double musicValue = Math.min(background, current);
//                double vocalValue = current - musicValue;
//
//                musicMag[frame][bin] = musicValue;
//                vocalMag[frame][bin] = vocalValue;
//            }
//        }
//
//        double[] vocalOutput = reconstruct(vocalMag, phases, input.length);
//        double[] musicOutput = reconstruct(musicMag, phases, input.length);
//
//        normalizeToShort(vocalOutput, vocals);
//        normalizeToShort(musicOutput, music);
//
//        return new SeparationResult(vocals, music);
//    }
//
//    private double estimateBackground(double[][] magnitudes, int frame, int bin) {
//        int start = Math.max(0, frame - 8);
//        int end = Math.min(magnitudes.length - 1, frame + 8);
//
//        double sum = 0;
//        int count = 0;
//
//        for (int i = start; i <= end; i++) {
//            sum += magnitudes[i][bin];
//            count++;
//        }
//
//        if (count == 0) {
//            return 0;
//        }
//
//        return sum / count;
//    }
//
//    private double[] reconstruct(double[][] magnitudes, double[][] phases, int outputLength) {
//        double[] output = new double[outputLength];
//        double[] windowSum = new double[outputLength];
//
//        for (int frame = 0; frame < magnitudes.length; frame++) {
//            int offset = frame * HOP_SIZE;
//
//            double[] real = new double[FFT_SIZE];
//            double[] imag = new double[FFT_SIZE];
//
//            for (int bin = 0; bin < FFT_SIZE / 2; bin++) {
//                real[bin] = magnitudes[frame][bin] * Math.cos(phases[frame][bin]);
//                imag[bin] = magnitudes[frame][bin] * Math.sin(phases[frame][bin]);
//
//                if (bin > 0) {
//                    real[FFT_SIZE - bin] = real[bin];
//                    imag[FFT_SIZE - bin] = -imag[bin];
//                }
//            }
//
//            fft.ifft(real, imag);
//
//            for (int i = 0; i < FFT_SIZE; i++) {
//                int index = offset + i;
//
//                if (index < output.length) {
//                    double w = hann(i);
//                    output[index] += real[i] * w;
//                    windowSum[index] += w * w;
//                }
//            }
//        }
//
//        for (int i = 0; i < output.length; i++) {
//            if (windowSum[i] > 0.000001) {
//                output[i] /= windowSum[i];
//            }
//        }
//
//        return output;
//    }
//
//    private void normalizeToShort(double[] input, short[] output) {
//        double max = 1.0;
//
//        for (double v : input) {
//            max = Math.max(max, Math.abs(v));
//        }
//
//        double scale = 30000.0 / max;
//
//        for (int i = 0; i < input.length && i < output.length; i++) {
//            double value = input[i] * scale;
//
//            if (value > Short.MAX_VALUE) {
//                value = Short.MAX_VALUE;
//            } else if (value < Short.MIN_VALUE) {
//                value = Short.MIN_VALUE;
//            }
//
//            output[i] = (short) value;
//        }
//    }
//
//    private double hann(int n) {
//        return 0.5 * (1.0 - Math.cos((2.0 * Math.PI * n) / (FFT_SIZE - 1)));
//    }
//
//    public static class SeparationResult {
//        public final short[] vocals;
//        public final short[] music;
//
//        public SeparationResult(short[] vocals, short[] music) {
//            this.vocals = vocals;
//            this.music = music;
//        }
//    }
//}

package com.ece420.lab7;

import java.util.Arrays;

public class KaraokeSeparator {

    private static final int FFT_SIZE = 2048;
    private static final int HOP_SIZE = 1024;

    /*
     * Lower MUSIC_PERCENTILE = less vocal leakage in music,
     * but thinner/weaker music.
     *
     * Good range: 0.20 to 0.35
     */
    private static final double MUSIC_PERCENTILE = 0.2;

    /*
     * Raises the estimated music background level.
     *
     * Good range: 1.05 to 1.35
     */
    private static final double MUSIC_GAIN = 1.2;

    /*
     * Controls how much repeating background is removed from vocals.
     *
     * Higher = cleaner vocals but thinner/robotic sound.
     * Lower = fuller vocals but more music leakage.
     *
     * Good range: 1.30 to 1.80
     */
    private static final double VOCAL_SUBTRACTION_GAIN = 2.7;

    /*
     * Makes vocal output easier to hear after subtraction.
     */
    private static final double VOCAL_GAIN = 1.7;

    /*
     * Prevents divide-by-zero problems.
     */
    private static final double EPSILON = 1e-9;

    private final SimpleFFT fft = new SimpleFFT(FFT_SIZE);

    public SeparationResult separate(short[] input) {
        short[] vocals = new short[input.length];
        short[] music = new short[input.length];

        if (input == null || input.length < FFT_SIZE) {
            return new SeparationResult(vocals, music);
        }

        int numFrames = 1 + (input.length - FFT_SIZE) / HOP_SIZE;

        if (numFrames <= 0) {
            return new SeparationResult(vocals, music);
        }

        double[][] magnitudes = new double[numFrames][FFT_SIZE / 2];
        double[][] phases = new double[numFrames][FFT_SIZE / 2];

        // ------------------------------------------------------------
        // 1. STFT: Convert time-domain audio into magnitude + phase
        // ------------------------------------------------------------
        for (int frame = 0; frame < numFrames; frame++) {
            int offset = frame * HOP_SIZE;

            double[] real = new double[FFT_SIZE];
            double[] imag = new double[FFT_SIZE];

            for (int i = 0; i < FFT_SIZE; i++) {
                real[i] = input[offset + i] * hann(i);
                imag[i] = 0.0;
            }

            fft.fft(real, imag);

            for (int bin = 0; bin < FFT_SIZE / 2; bin++) {
                magnitudes[frame][bin] =
                        Math.sqrt(real[bin] * real[bin] + imag[bin] * imag[bin]);

                phases[frame][bin] =
                        Math.atan2(imag[bin], real[bin]);
            }
        }

        // ------------------------------------------------------------
        // 2. Estimate repeating background spectrum
        // ------------------------------------------------------------
        double[] backgroundSpectrum = estimateGlobalBackground(magnitudes);

        double[][] musicMag = new double[numFrames][FFT_SIZE / 2];
        double[][] vocalMag = new double[numFrames][FFT_SIZE / 2];

        // ------------------------------------------------------------
        // 3. Separate music and vocals with different masks
        // ------------------------------------------------------------
        for (int frame = 0; frame < numFrames; frame++) {
            for (int bin = 0; bin < FFT_SIZE / 2; bin++) {

                double current = magnitudes[frame][bin];
                double background = backgroundSpectrum[bin] * MUSIC_GAIN;

                if (current <= EPSILON) {
                    musicMag[frame][bin] = 0.0;
                    vocalMag[frame][bin] = 0.0;
                    continue;
                }

                // ----------------------------
                // MUSIC TRACK
                // ----------------------------
                /*
                 * Music should mainly be the repeating background.
                 * This keeps vocals from leaking into PLAY MUSIC.
                 */
                double musicValue = Math.min(background, current);

                /*
                 * If current energy is much higher than background,
                 * it is likely a vocal/transient spike.
                 * Reduce music value there.
                 */
                if (current > background * 1.7) {
                    musicValue = background * 0.80;
                }

                /*
                 * Soft music mask.
                 * Frequencies close to the repeating background stay.
                 * Frequencies dominated by non-repeating content get reduced.
                 */
                double nonRepeating = Math.max(0.0, current - background);

                double musicMask =
                        (background * background) /
                                ((background * background)
                                        + (nonRepeating * nonRepeating)
                                        + EPSILON);



                musicMask = clamp(musicMask, 0.0, 1.0);

                musicValue = musicValue * musicMask;

                // ----------------------------
                // VOCAL TRACK
                // ----------------------------
                /*
                 * Vocals are the part left after removing a stronger version
                 * of the repeating background.
                 */
                double vocalSubtract = Math.min(background * VOCAL_SUBTRACTION_GAIN, current);

                double vocalValue = current - vocalSubtract;

                if (vocalValue < 0.0) {
                    vocalValue = 0.0;
                }

                /*
                 * Extra vocal mask:
                 * If current is not meaningfully above background,
                 * it is probably mostly music, so reduce it in vocals.
                 */
                double vocalMaskNumerator = nonRepeating * nonRepeating;
                double vocalMaskDenominator =
                        vocalMaskNumerator + (background * background) + EPSILON;


                double vocalMask = vocalMaskNumerator / vocalMaskDenominator;
                vocalMask = clamp(vocalMask, 0.0, 1.0);

                vocalValue = vocalValue * vocalMask * VOCAL_GAIN;

                /*
                 * Keep both tracks from exceeding the original magnitude too badly.
                 */
                if (musicValue > current) {
                    musicValue = current;
                }

                if (vocalValue > current) {
                    vocalValue = current;
                }

                musicMag[frame][bin] = musicValue;
                vocalMag[frame][bin] = vocalValue;
            }
        }

        // ------------------------------------------------------------
        // 4. Reconstruct time-domain audio
        // ------------------------------------------------------------
        double[] vocalOutput = reconstruct(vocalMag, phases, input.length);
        double[] musicOutput = reconstruct(musicMag, phases, input.length);

        normalizeToShort(vocalOutput, vocals);
        normalizeToShort(musicOutput, music);

        return new SeparationResult(vocals, music);
    }

    private double[] estimateGlobalBackground(double[][] magnitudes) {
        int numFrames = magnitudes.length;
        int numBins = FFT_SIZE / 2;

        double[] background = new double[numBins];

        for (int bin = 0; bin < numBins; bin++) {
            double[] values = new double[numFrames];

            for (int frame = 0; frame < numFrames; frame++) {
                values[frame] = magnitudes[frame][bin];
            }

            Arrays.sort(values);

            int index = (int) Math.round(MUSIC_PERCENTILE * (numFrames - 1));
            index = Math.max(0, Math.min(index, numFrames - 1));

            background[bin] = values[index];
        }

        return background;
    }

    private double[] reconstruct(double[][] magnitudes, double[][] phases, int outputLength) {
        double[] output = new double[outputLength];
        double[] windowSum = new double[outputLength];

        for (int frame = 0; frame < magnitudes.length; frame++) {
            int offset = frame * HOP_SIZE;

            double[] real = new double[FFT_SIZE];
            double[] imag = new double[FFT_SIZE];

            for (int bin = 0; bin < FFT_SIZE / 2; bin++) {
                real[bin] = magnitudes[frame][bin] * Math.cos(phases[frame][bin]);
                imag[bin] = magnitudes[frame][bin] * Math.sin(phases[frame][bin]);

                if (bin > 0) {
                    real[FFT_SIZE - bin] = real[bin];
                    imag[FFT_SIZE - bin] = -imag[bin];
                }
            }

            fft.ifft(real, imag);

            for (int i = 0; i < FFT_SIZE; i++) {
                int index = offset + i;

                if (index < output.length) {
                    double w = hann(i);
                    output[index] += real[i] * w;
                    windowSum[index] += w * w;
                }
            }
        }

        for (int i = 0; i < output.length; i++) {
            if (windowSum[i] > 0.000001) {
                output[i] /= windowSum[i];
            }
        }

        return output;
    }

    private void normalizeToShort(double[] input, short[] output) {
        double max = 1.0;

        for (double v : input) {
            max = Math.max(max, Math.abs(v));
        }

        double scale = 30000.0 / max;

        for (int i = 0; i < input.length && i < output.length; i++) {
            double value = input[i] * scale;

            if (value > Short.MAX_VALUE) {
                value = Short.MAX_VALUE;
            } else if (value < Short.MIN_VALUE) {
                value = Short.MIN_VALUE;
            }

            output[i] = (short) value;
        }
    }

    private double hann(int n) {
        return 0.5 * (1.0 - Math.cos((2.0 * Math.PI * n) / (FFT_SIZE - 1)));
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public static class SeparationResult {
        public final short[] vocals;
        public final short[] music;

        public SeparationResult(short[] vocals, short[] music) {
            this.vocals = vocals;
            this.music = music;
        }
    }
}