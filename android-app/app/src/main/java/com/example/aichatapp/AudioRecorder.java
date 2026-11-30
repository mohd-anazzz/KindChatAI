
package com.example.aichatapp;

import android.content.Context;
import android.media.MediaRecorder;
import android.os.Build;

import java.io.File;
import java.io.IOException;

public class AudioRecorder {

    private MediaRecorder recorder;
    private File audioFile;
    private boolean recording = false;

    public void startRecording(Context context) throws IOException {

        audioFile = new File(
                context.getCacheDir(),
                "kindchat_recording.m4a"
        );

        if (audioFile.exists()) {
            audioFile.delete();
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            recorder = new MediaRecorder(context);
        } else {
            recorder = new MediaRecorder();
        }

        recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        recorder.setAudioEncodingBitRate(128000);
        recorder.setAudioSamplingRate(44100);
        recorder.setOutputFile(audioFile.getAbsolutePath());

        recorder.prepare();
        recorder.start();

        recording = true;
    }

    public File stopRecording() {

        if (recorder == null || !recording) {
            return null;
        }

        try {
            recorder.stop();
        } catch (RuntimeException e) {
            if (audioFile != null && audioFile.exists()) {
                audioFile.delete();
            }
            audioFile = null;
        } finally {
            recorder.reset();
            recorder.release();
            recorder = null;
            recording = false;
        }

        return audioFile;
    }

    public boolean isRecording() {
        return recording;
    }

    public void release() {

        if (recorder != null) {
            try {
                recorder.stop();
            } catch (RuntimeException ignored) {
            }

            recorder.release();
            recorder = null;
        }

        recording = false;
    }
}
