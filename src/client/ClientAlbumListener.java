package client;

import model.AlbumImageInfo;

import java.util.List;

/**
 * 相册模块的客户端回调接口。
 */
public interface ClientAlbumListener {

    void onAlbumList(List<AlbumImageInfo> imageList);

    void onAlbumUploadResult(boolean success, String message);

    void onAlbumDeleteResult(boolean success, String message);
}
