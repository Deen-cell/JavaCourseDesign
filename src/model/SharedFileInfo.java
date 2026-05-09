package model;

/**
 * 文件共享列表中的文件信息。
 */
public class SharedFileInfo {

    private String serverFileName;
    private String fileName;
    private long size;
    private String uploader;
    private String uploadTime;
    private String status;

    public SharedFileInfo(String serverFileName, String fileName, long size, String uploader, String uploadTime, String status) {
        this.serverFileName = serverFileName;
        this.fileName = fileName;
        this.size = size;
        this.uploader = uploader;
        this.uploadTime = uploadTime;
        this.status = status;
    }

    public String getServerFileName() {
        return serverFileName;
    }

    public String getFileName() {
        return fileName;
    }

    public long getSize() {
        return size;
    }

    public String getUploader() {
        return uploader;
    }

    public String getUploadTime() {
        return uploadTime;
    }

    public String getStatus() {
        return status;
    }
}
