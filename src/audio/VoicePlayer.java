package audio;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.io.File;

/**
 * wav 语音消息播放工具。
 */
public class VoicePlayer {

    public static void playAsync(final String filePath) {
        Thread playThread = new Thread(new Runnable() {
            @Override
            public void run() {
                play(filePath);
            }
        });
        playThread.start();
    }

    private static void play(String filePath) {
        AudioInputStream audioInputStream = null;
        Clip clip = null;
        try {
            audioInputStream = AudioSystem.getAudioInputStream(new File(filePath));
            clip = AudioSystem.getClip();
            clip.open(audioInputStream);
            clip.start();

            while (clip.isRunning()) {
                Thread.sleep(100);
            }
        } catch (Exception e) {
            System.out.println("播放语音失败：" + e.getMessage());
        } finally {
            if (clip != null) {
                clip.close();
            }
            try {
                if (audioInputStream != null) {
                    audioInputStream.close();
                }
            } catch (Exception e) {
                System.out.println("关闭语音文件失败：" + e.getMessage());
            }
        }
    }
}
