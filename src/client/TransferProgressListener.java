package client;

/**
 * 文件传输进度回调。
 */
public interface TransferProgressListener {

    void onProgress(int percent);
}
