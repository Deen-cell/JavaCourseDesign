package client;

import model.AlbumImageInfo;
import model.SharedFileInfo;

import java.util.List;

/**
 * 管理员后台回调接口。
 */
public interface ClientAdminListener {

    void onAdminOnlineUsers(List<String> onlineUsers);

    void onAdminLog(String logText);

    void onAdminFiles(List<SharedFileInfo> fileList);

    void onAdminAlbumImages(List<AlbumImageInfo> imageList);

    void onAdminResult(boolean success, String message);
}
