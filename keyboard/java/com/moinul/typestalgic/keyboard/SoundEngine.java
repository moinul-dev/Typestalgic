package com.moinul.typestalgic.keyboard;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.Random;

/**
 * Synthesised typewriter sounds — no audio files.
 *  clack : short filtered-noise strike + body thump (letter keys)
 *  thock : lower, softer thump (space bar)
 *  clunk : heavier strike (backspace / enter carriage)
 *  bell  : margin bell partials (language switch / caps lock)
 * Samples are pre-rendered once into AudioTracks in MODE_STATIC and
 * replayed, so key presses have near-zero latency.
 */
public final class SoundEngine {
    private static final int RATE = 22050;

    private AudioTrack clack, thock, clunk, bell;
    private final Random random = new Random();

    public SoundEngine() {
        clack = makeTrack(renderClack(0.09, 2600, 0.55));
        thock = makeTrack(renderClack(0.13, 900, 0.8));
        clunk = makeTrack(renderClack(0.16, 650, 0.9));
        bell = makeTrack(renderBell());
    }

    public void release() {
        for (AudioTrack t : new AudioTrack[]{clack, thock, clunk, bell}) {
            if (t != null) { try { t.release(); } catch (Exception ignored) {} }
        }
        clack = thock = clunk = bell = null;
    }

    public void playClack(float volume) { play(clack, volume * (0.9f + random.nextFloat() * 0.2f)); }
    public void playThock(float volume) { play(thock, volume); }
    public void playClunk(float volume) { play(clunk, volume); }
    public void playBell(float volume) { play(bell, volume * 0.7f); }

    private void play(AudioTrack track, float volume) {
        if (track == null || volume <= 0f) return;
        try {
            track.setVolume(Math.min(1f, volume));
            track.stop();
            track.reloadStaticData();
            track.play();
        } catch (Exception ignored) {
            // Sound must never break typing.
        }
    }

    private AudioTrack makeTrack(short[] samples) {
        try {
            AudioTrack track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(samples.length * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build();
            track.write(samples, 0, samples.length);
            return track;
        } catch (Exception e) {
            return null;
        }
    }

    /** Noise strike through a one-pole lowpass + decaying sine body. */
    private short[] renderClack(double seconds, double cutoffHz, double bodyGain) {
        int n = (int) (RATE * seconds);
        short[] out = new short[n];
        double alpha = 1.0 - Math.exp(-2.0 * Math.PI * cutoffHz / RATE);
        double lp = 0;
        Random rnd = new Random(42);
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            double noise = rnd.nextDouble() * 2 - 1;
            lp += alpha * (noise - lp);
            double strike = lp * Math.exp(-t * 90);              // sharp attack, fast decay
            double body = Math.sin(2 * Math.PI * 180 * t) * Math.exp(-t * 45) * bodyGain;
            double click = (i < RATE * 0.004) ? noise * 0.6 : 0; // initial hammer tick
            double v = (strike * 0.9 + body * 0.5 + click) * 0.85;
            out[i] = clamp(v);
        }
        return out;
    }

    private short[] renderBell() {
        int n = (int) (RATE * 0.55);
        short[] out = new short[n];
        double[] partials = {2093, 2637, 3520, 4978};
        double[] gains = {0.55, 0.35, 0.22, 0.1};
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            double v = 0;
            for (int p = 0; p < partials.length; p++) {
                v += Math.sin(2 * Math.PI * partials[p] * t) * gains[p] * Math.exp(-t * (6 + p * 3));
            }
            out[i] = clamp(v * 0.7);
        }
        return out;
    }

    private static short clamp(double v) {
        v = Math.max(-1, Math.min(1, v));
        return (short) (v * Short.MAX_VALUE);
    }
}
