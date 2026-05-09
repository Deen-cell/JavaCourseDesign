package audio;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import java.io.File;
import java.io.IOException;

/**
 * wav 语音消息录音工具。
 */
public class VoiceRecorder {

    private TargetDataLine targetDataLine;
    private File voiceFile;
    private long startTime;
    private boolean recording;

    public void start(String username) throws LineUnavailableException {
        File voiceDir = new File("voices");
        if (!voiceDir.exists()) {
            voiceDir.mkdirs();
        }

        AudioFormat format = createAudioFormat();
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
        if (!AudioSystem.isLineSupported(info)) {
            throw new LineUnavailableException("当前电脑没有可用的麦克风。");
        }

        targetDataLine = (TargetDataLine) AudioSystem.getLine(info);
        targetDataLine.open(format);
        targetDataLine.start();

        String fileName = "voice_" + username + "_" + System.currentTimeMillis() + ".wav";
        voiceFile = new File(voiceDir, fileName);
        startTime = System.currentTimeMillis();
        recording = true;

        Thread recordThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    AudioSystem.write(new javax.sound.sampled.AudioInputStream(targetDataLine),
                            AudioFileFormat.Type.WAVE, voiceFile);
                } catch (IOException e) {
                    System.out.println("录音保存失败：" + e.getMessage());
                }
            }
        });
        recordThread.start();
    }

    public VoiceRecordResult stop() {
        if (!recording) {
            return null;
        }

        recording = false;
        if (targetDataLine != null) {
            targetDataLine.stop();
            targetDataLine.close();
        }

        int seconds = (int) ((System.currentTimeMillis() - startTime + 999) / 1000);
        if (seconds <= 0) {
            seconds = 1;
        }
        return new VoiceRecordResult(voiceFile, seconds);
    }

    public boolean isRecording() {
        return recording;
    }

    private AudioFormat createAudioFormat() {
        float sampleRate = 16000.0F;
        int sampleSizeInBits = 16;
        int channels = 1;
        boolean signed = true;
        boolean bigEndian = false;
        return new AudioFormat(sampleRate, sampleSizeInBits, channels, signed, bigEndian);
    }

    /**
     * 录音停止后的结果。
     */
    public static class VoiceRecordResult {
        private File file;
        private int seconds;

        public VoiceRecordResult(File file, int seconds) {
            this.file = file;
            this.seconds = seconds;
        }

        public File getFile() {
            return file;
        }

        public int getSeconds() {
            return seconds;
        }
    }
}
