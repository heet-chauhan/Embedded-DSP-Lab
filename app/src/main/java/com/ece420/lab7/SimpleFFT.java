package com.ece420.lab7;

public class SimpleFFT {

    private final int n;
    private final int levels;

    public SimpleFFT(int n) {
        this.n = n;

        if (Integer.bitCount(n) != 1) {
            throw new IllegalArgumentException("FFT size must be a power of 2");
        }

        this.levels = 31 - Integer.numberOfLeadingZeros(n);
    }

    public void fft(double[] real, double[] imag) {
        transform(real, imag, false);
    }

    public void ifft(double[] real, double[] imag) {
        transform(real, imag, true);

        for (int i = 0; i < n; i++) {
            real[i] /= n;
            imag[i] /= n;
        }
    }

    private void transform(double[] real, double[] imag, boolean inverse) {
        for (int i = 0; i < n; i++) {
            int j = Integer.reverse(i) >>> (32 - levels);

            if (j > i) {
                double tempReal = real[i];
                real[i] = real[j];
                real[j] = tempReal;

                double tempImag = imag[i];
                imag[i] = imag[j];
                imag[j] = tempImag;
            }
        }

        for (int size = 2; size <= n; size *= 2) {
            int halfSize = size / 2;
            double angleStep = 2.0 * Math.PI / size;

            if (!inverse) {
                angleStep = -angleStep;
            }

            for (int i = 0; i < n; i += size) {
                for (int j = 0; j < halfSize; j++) {
                    double angle = j * angleStep;

                    double cos = Math.cos(angle);
                    double sin = Math.sin(angle);

                    int evenIndex = i + j;
                    int oddIndex = i + j + halfSize;

                    double oddReal = real[oddIndex] * cos - imag[oddIndex] * sin;
                    double oddImag = real[oddIndex] * sin + imag[oddIndex] * cos;

                    real[oddIndex] = real[evenIndex] - oddReal;
                    imag[oddIndex] = imag[evenIndex] - oddImag;

                    real[evenIndex] += oddReal;
                    imag[evenIndex] += oddImag;
                }
            }
        }
    }
}