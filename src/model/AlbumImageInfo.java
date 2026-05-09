package model;

/**
 * 相册图片信息。
 */
public class AlbumImageInfo {

    private String serverFileName;
    private String fileName;
    private String uploader;
    private String uploadTime;
    private String localFilePath;

    public AlbumImageInfo(String serverFileName, String fileName, String uploader, String uploadTime, String localFilePath) {
        this.serverFileName = serverFileName;
        this.fileName = fileName;
        this.uploader = uploader;
        this.uploadTime = uploadTime;
        this.localFilePath = localFilePath;
    }

    public String getServerFileName() {
        return serverFileName;
    }

    public String getFileName() {
        return fileName;
    }

    public String getUploader() {
        return uploader;
    }

    public String getUploadTime() {
        return uploadTime;
    }

    public String getLocalFilePath() {
        return localFilePath;
    }
}
