
package tw.edu.niu.hardwarehelper;

import android.content.Context;
import android.media.MediaPlayer;

public class MusicManager {

    private static MediaPlayer mediaPlayer;

    // 記錄目前在前景的 Activity 數量
    private static int activityCount = 0;

    // 是否靜音
    private static boolean muted = false;

    // 是否由使用者手動暫停
    private static boolean userPaused = false;

    // 目前播放的音樂 ID
    private static int currentTrack = -1;


    // Activity 進入前景
    public static void activityStarted(
            Context context, int resourceId) {

        activityCount++;

        // 第一次建立播放器
        if (mediaPlayer == null) {

            playTrack(context, resourceId);

        } else if (!userPaused && !mediaPlayer.isPlaying()) {

            mediaPlayer.start();
        }
    }


    // Activity 離開前景
    public static void activityStopped() {

        if (activityCount > 0) {
            activityCount--;
        }

        // 所有 Activity 都離開時暫停
        if (activityCount == 0) {

            pause();
        }
    }


    // 播放或切換音樂
    public static void playTrack(
            Context context, int resourceId) {

        // 如果已經是同一首歌，就不重新建立播放器
        if (mediaPlayer != null
                && currentTrack == resourceId) {
            return;
        }

        // 釋放原本的播放器
        releasePlayer();

        mediaPlayer = MediaPlayer.create(
                context.getApplicationContext(),
                resourceId
        );

        if (mediaPlayer != null) {

            currentTrack = resourceId;

            // 循環播放
            mediaPlayer.setLooping(true);

            // 套用目前靜音狀態
            applyVolume();

            // 只有 App 在前景且使用者沒有手動暫停才播放
            if (activityCount > 0 && !userPaused) {

                mediaPlayer.start();
            }
        }
    }


    // 播放 / 暫停
    public static boolean togglePlayback() {

        if (mediaPlayer == null) {
            return false;
        }

        if (mediaPlayer.isPlaying()) {

            userPaused = true;

            mediaPlayer.pause();

            return false;

        } else {

            userPaused = false;

            if (activityCount > 0) {

                mediaPlayer.start();

                return true;
            }

            return false;
        }
    }


    // 靜音 / 取消靜音
    public static boolean toggleMute() {

        muted = !muted;

        applyVolume();

        return muted;
    }


    // 套用音量
    private static void applyVolume() {

        if (mediaPlayer != null) {

            float volume = muted ? 0.0f : 0.5f;

            mediaPlayer.setVolume(volume, volume);
        }
    }


    // 確認是否靜音
    public static boolean isMuted() {

        return muted;
    }


    // 確認是否正在播放
    public static boolean isPlaying() {

        return mediaPlayer != null
                && mediaPlayer.isPlaying();
    }


    // 取得目前播放的音樂
    public static int getCurrentTrack() {

        return currentTrack;
    }


    // 暫停音樂
    public static void pause() {

        if (mediaPlayer != null
                && mediaPlayer.isPlaying()) {

            mediaPlayer.pause();
        }
    }


    // 釋放播放器
    private static void releasePlayer() {

        if (mediaPlayer != null) {

            mediaPlayer.release();

            mediaPlayer = null;
        }

        currentTrack = -1;
    }


    // 完全停止音樂
    public static void stop() {

        activityCount = 0;

        userPaused = false;

        releasePlayer();
    }
}
