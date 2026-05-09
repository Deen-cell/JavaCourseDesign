package client;

import model.SharedFileInfo;

import java.io.File;
import java.util.List;

/**
 * 文件共享模块的客户端回调接口。
 */
public interface ClientFileListener {

    void onFileList(List<SharedFileInfo> fileList);

    void onUploadResult(boolean success, String message);

    void onDownloadProgress(int percent);

    void onDownloadResult(boolean success, String message, File file);
}
