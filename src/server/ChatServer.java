package server;

import model.SharedFileInfo;
import model.AlbumImageInfo;
import model.UserProfile;
import model.UserInfo;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 聊天服务端管理类。
 * 负责接收客户端连接、管理在线客户端、转发消息、保存聊天记录和共享文件。
 */
public class ChatServer {

    private int port;
    private ServerSocket serverSocket;
    private List<ClientHandler> clientHandlerList;
    private UserService userService;
    private UserProfileService userProfileService;
    private File historyFile;
    private File systemLogFile;
    private File voiceDir;
    private File fileDir;
    private File fileMetaFile;
    private List<SharedFileInfo> sharedFileList;
    private File albumDir;
    private File albumMetaFile;
    private List<AlbumImageInfo> albumImageList;
    private volatile boolean running;
    private ServerEventListener eventListener;

    public ChatServer(int port) throws IOException {
        this.port = port;
        this.clientHandlerList = Collections.synchronizedList(new ArrayList<ClientHandler>());
        this.userService = new UserService("server_data/users.txt");
        this.userProfileService = new UserProfileService("server_data/user_profiles.txt", userService);
        this.historyFile = new File("server_data/chat_history.txt");
        this.systemLogFile = new File("server_data/system.log");
        this.voiceDir = new File("server_data/voices");
        this.fileDir = new File("server_data/files");
        this.fileMetaFile = new File(fileDir, "files.txt");
        this.sharedFileList = new ArrayList<SharedFileInfo>();
        this.albumDir = new File("server_data/album");
        this.albumMetaFile = new File(albumDir, "album.txt");
        this.albumImageList = new ArrayList<AlbumImageInfo>();
        this.running = false;
        initServerFiles();
        loadSharedFiles();
        loadAlbumImages();
    }

    private void initServerFiles() throws IOException {
        File parent = historyFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        if (!historyFile.exists()) {
            historyFile.createNewFile();
        }
        if (!systemLogFile.exists()) {
            systemLogFile.createNewFile();
        }
        if (!voiceDir.exists()) {
            voiceDir.mkdirs();
        }
        if (!fileDir.exists()) {
            fileDir.mkdirs();
        }
        if (!fileMetaFile.exists()) {
            fileMetaFile.createNewFile();
        }
        if (!albumDir.exists()) {
            albumDir.mkdirs();
        }
        if (!albumMetaFile.exists()) {
            albumMetaFile.createNewFile();
        }
    }

    /**
     * 启动服务端，并不断等待新的客户端连接。
     */
    public void start() throws IOException {
        if (running) {
            return;
        }

        serverSocket = new ServerSocket(port);
        running = true;
        System.out.println("LAN Assistant Plus 服务端已启动，监听端口：" + port);
        log("SERVER", "服务器已启动，监听端口 " + port);
        notifyServerChanged();

        try {
            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    ClientHandler clientHandler = new ClientHandler(clientSocket, this);
                    Thread clientThread = new Thread(clientHandler);
                    clientThread.start();
                } catch (IOException e) {
                    if (running) {
                        log("ERROR", "接收客户端连接失败：" + e.getMessage());
                    }
                    break;
                }
            }
        } finally {
            running = false;
            closeServerSocket();
            notifyServerChanged();
            log("SERVER", "服务器已停止");
        }
    }

    public void stopServer() {
        if (!running) {
            return;
        }

        running = false;
        log("SERVER", "正在停止服务器");

        List<ClientHandler> handlerCopy = new ArrayList<ClientHandler>();
        synchronized (clientHandlerList) {
            handlerCopy.addAll(clientHandlerList);
        }
        for (int i = 0; i < handlerCopy.size(); i++) {
            handlerCopy.get(i).forceOfflineByAdmin();
        }

        closeServerSocket();
        notifyServerChanged();
    }

    private void closeServerSocket() {
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            log("ERROR", "关闭服务端 Socket 失败：" + e.getMessage());
        }
    }

    public boolean isRunning() {
        return running;
    }

    public int getPort() {
        return port;
    }

    public void setEventListener(ServerEventListener eventListener) {
        this.eventListener = eventListener;
    }

    public UserService getUserService() {
        return userService;
    }

    public UserProfileService getUserProfileService() {
        return userProfileService;
    }

    public void addClient(ClientHandler clientHandler) {
        clientHandlerList.add(clientHandler);
        System.out.println(clientHandler.getUsername() + " 已连接，当前在线人数：" + getOnlineCount());
        broadcastUserList();
        notifyServerChanged();
    }

    public void removeClient(ClientHandler clientHandler) {
        clientHandlerList.remove(clientHandler);
        System.out.println(clientHandler.getUsername() + " 已断开，当前在线人数：" + getOnlineCount());
        log("EXIT", clientHandler.getUsername() + " 退出");
        broadcastUserList();
        notifyServerChanged();
    }

    public int getOnlineCount() {
        return clientHandlerList.size();
    }

    public List<OnlineClientInfo> getOnlineClientInfoList() {
        List<OnlineClientInfo> infoList = new ArrayList<OnlineClientInfo>();
        synchronized (clientHandlerList) {
            for (int i = 0; i < clientHandlerList.size(); i++) {
                ClientHandler clientHandler = clientHandlerList.get(i);
                String status = clientHandler.isOnline() ? "在线" : "离线";
                infoList.add(new OnlineClientInfo(
                        clientHandler.getUsername(),
                        clientHandler.getClientIp(),
                        clientHandler.getLoginTime(),
                        status
                ));
            }
        }
        return infoList;
    }

    public void sendGroupMessage(String fromUser, String content) {
        String fromNickname = userProfileService.getProfile(fromUser).getNickname();
        String line = "MSG|GROUP|" + fromUser + "|" + fromNickname + "|ALL|" + content;

        synchronized (clientHandlerList) {
            for (ClientHandler clientHandler : clientHandlerList) {
                clientHandler.sendLine(line);
            }
        }

        saveHistory("GROUP", fromUser, "ALL", content);
        log("GROUP", fromUser + " 群聊：" + content);
    }

    public void sendPrivateMessage(String fromUser, String toUser, String content) {
        String fromNickname = userProfileService.getProfile(fromUser).getNickname();
        String line = "MSG|PRIVATE|" + fromUser + "|" + fromNickname + "|" + toUser + "|" + content;

        synchronized (clientHandlerList) {
            for (ClientHandler clientHandler : clientHandlerList) {
                if (clientHandler.getUsername().equals(fromUser) || clientHandler.getUsername().equals(toUser)) {
                    clientHandler.sendLine(line);
                }
            }
        }

        saveHistory("PRIVATE", fromUser, toUser, content);
        log("PRIVATE", fromUser + " 私聊 " + toUser + "：" + content);
    }

    public void sendGroupVoice(String fromUser, int seconds, String fileName, String base64Text) {
        String serverFileName = saveVoiceFile(fromUser, fileName, base64Text);
        String fromNickname = userProfileService.getProfile(fromUser).getNickname();
        String line = "VOICE|GROUP|" + fromUser + "|" + fromNickname + "|ALL|" + seconds + "|" + serverFileName + "|" + base64Text;

        synchronized (clientHandlerList) {
            for (ClientHandler clientHandler : clientHandlerList) {
                clientHandler.sendLine(line);
            }
        }

        saveHistory("VOICE_GROUP", fromUser, "ALL", serverFileName + " " + seconds + "s");
        log("VOICE", fromUser + " 发送群聊语音消息 " + seconds + "s");
    }

    public void sendPrivateVoice(String fromUser, String toUser, int seconds, String fileName, String base64Text) {
        String serverFileName = saveVoiceFile(fromUser, fileName, base64Text);
        String fromNickname = userProfileService.getProfile(fromUser).getNickname();
        String line = "VOICE|PRIVATE|" + fromUser + "|" + fromNickname + "|" + toUser + "|" + seconds + "|" + serverFileName + "|" + base64Text;

        synchronized (clientHandlerList) {
            for (ClientHandler clientHandler : clientHandlerList) {
                if (clientHandler.getUsername().equals(fromUser) || clientHandler.getUsername().equals(toUser)) {
                    clientHandler.sendLine(line);
                }
            }
        }

        saveHistory("VOICE_PRIVATE", fromUser, toUser, serverFileName + " " + seconds + "s");
        log("VOICE", fromUser + " 发送私聊语音消息给 " + toUser + " " + seconds + "s");
    }

    private String saveVoiceFile(String fromUser, String fileName, String base64Text) {
        String safeName = fileName.replace("|", "_").replace("\\", "_").replace("/", "_");
        String serverFileName = "voice_" + fromUser + "_" + System.currentTimeMillis() + "_" + safeName;
        File voiceFile = new File(voiceDir, serverFileName);

        try {
            byte[] fileBytes = Base64.getDecoder().decode(base64Text);
            FileOutputStream outputStream = new FileOutputStream(voiceFile);
            outputStream.write(fileBytes);
            outputStream.close();
        } catch (IOException e) {
            System.out.println("保存语音文件失败：" + e.getMessage());
            log("ERROR", "保存语音文件失败：" + e.getMessage());
        }

        return serverFileName;
    }

    public synchronized String saveUploadedFile(String uploader, String fileName, long size, String base64Text) {
        try {
            String safeFileName = sanitizeFileName(fileName);
            String serverFileName = "file_" + System.currentTimeMillis() + "_" + safeFileName;
            File targetFile = new File(fileDir, serverFileName);

            byte[] fileBytes = Base64.getDecoder().decode(base64Text);
            FileOutputStream outputStream = new FileOutputStream(targetFile);
            outputStream.write(fileBytes);
            outputStream.close();

            String uploadTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            SharedFileInfo info = new SharedFileInfo(serverFileName, safeFileName, size, uploader, uploadTime, "可下载");
            sharedFileList.add(info);
            appendFileMeta(info);
            log("FILE_UPLOAD", uploader + " 上传文件 " + safeFileName);
            return "OK|上传成功";
        } catch (Exception e) {
            log("ERROR", uploader + " 上传文件失败：" + e.getMessage());
            return "FAIL|上传失败：" + e.getMessage();
        }
    }

    public synchronized String buildFileListLine() {
        StringBuilder builder = new StringBuilder("FILE_LIST|");
        for (int i = 0; i < sharedFileList.size(); i++) {
            SharedFileInfo info = sharedFileList.get(i);
            if (i > 0) {
                builder.append(";");
            }
            builder.append(info.getServerFileName()).append(",");
            builder.append(info.getFileName()).append(",");
            builder.append(info.getSize()).append(",");
            builder.append(info.getUploader()).append(",");
            builder.append(info.getUploadTime()).append(",");
            builder.append(info.getStatus());
        }
        return builder.toString();
    }

    public synchronized String buildDownloadLine(String serverFileName) {
        SharedFileInfo info = findSharedFile(serverFileName);
        if (info == null) {
            return "FILE_ERROR|文件不存在。";
        }

        File file = new File(fileDir, serverFileName);
        if (!file.exists()) {
            return "FILE_ERROR|服务端文件不存在。";
        }

        try {
            byte[] bytes = readFileBytes(file);
            String base64Text = Base64.getEncoder().encodeToString(bytes);
            log("FILE_DOWNLOAD", "下载文件 " + info.getFileName());
            return "FILE_DATA|" + info.getServerFileName() + "|" + info.getFileName() + "|" + info.getSize() + "|" + base64Text;
        } catch (IOException e) {
            log("ERROR", "读取下载文件失败：" + e.getMessage());
            return "FILE_ERROR|读取文件失败：" + e.getMessage();
        }
    }

    private byte[] readFileBytes(File file) throws IOException {
        FileInputStream inputStream = new FileInputStream(file);
        byte[] bytes = new byte[(int) file.length()];
        int offset = 0;
        int readLength;
        while (offset < bytes.length && (readLength = inputStream.read(bytes, offset, bytes.length - offset)) != -1) {
            offset += readLength;
        }
        inputStream.close();
        return bytes;
    }

    private SharedFileInfo findSharedFile(String serverFileName) {
        for (int i = 0; i < sharedFileList.size(); i++) {
            SharedFileInfo info = sharedFileList.get(i);
            if (info.getServerFileName().equals(serverFileName)) {
                return info;
            }
        }
        return null;
    }

    private void appendFileMeta(SharedFileInfo info) throws IOException {
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(fileMetaFile, true), "UTF-8"));
        writer.write(info.getServerFileName() + "|" + info.getFileName() + "|" + info.getSize() + "|"
                + info.getUploader() + "|" + info.getUploadTime() + "|" + info.getStatus());
        writer.newLine();
        writer.close();
    }

    private void rewriteFileMeta() throws IOException {
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(fileMetaFile, false), "UTF-8"));
        for (int i = 0; i < sharedFileList.size(); i++) {
            SharedFileInfo info = sharedFileList.get(i);
            writer.write(info.getServerFileName() + "|" + info.getFileName() + "|" + info.getSize() + "|"
                    + info.getUploader() + "|" + info.getUploadTime() + "|" + info.getStatus());
            writer.newLine();
        }
        writer.close();
    }

    private void loadSharedFiles() throws IOException {
        sharedFileList.clear();
        BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(fileMetaFile), "UTF-8"));
        String line;
        while ((line = reader.readLine()) != null) {
            String[] parts = line.split("\\|", -1);
            if (parts.length >= 6) {
                long size = 0;
                try {
                    size = Long.parseLong(parts[2]);
                } catch (NumberFormatException e) {
                    size = 0;
                }
                sharedFileList.add(new SharedFileInfo(parts[0], parts[1], size, parts[3], parts[4], parts[5]));
            }
        }
        reader.close();
    }

    private String sanitizeFileName(String fileName) {
        return fileName.replace("|", "_").replace(",", "_").replace(";", "_")
                .replace("\\", "_").replace("/", "_");
    }

    public synchronized String saveAlbumImage(String uploader, String fileName, String base64Text) {
        if (!isImageFile(fileName)) {
            return "FAIL|只支持 jpg、png、gif 图片。";
        }

        try {
            String safeFileName = sanitizeFileName(fileName);
            String serverFileName = "album_" + System.currentTimeMillis() + "_" + safeFileName;
            File targetFile = new File(albumDir, serverFileName);

            byte[] fileBytes = Base64.getDecoder().decode(base64Text);
            FileOutputStream outputStream = new FileOutputStream(targetFile);
            outputStream.write(fileBytes);
            outputStream.close();

            String uploadTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            AlbumImageInfo info = new AlbumImageInfo(serverFileName, safeFileName, uploader, uploadTime, targetFile.getAbsolutePath());
            albumImageList.add(info);
            appendAlbumMeta(info);
            log("IMAGE_UPLOAD", uploader + " 上传图片 " + safeFileName);
            return "OK|图片上传成功";
        } catch (Exception e) {
            log("ERROR", uploader + " 上传图片失败：" + e.getMessage());
            return "FAIL|图片上传失败：" + e.getMessage();
        }
    }

    public synchronized String buildAlbumListLine() {
        StringBuilder builder = new StringBuilder("ALBUM_LIST|");
        for (int i = 0; i < albumImageList.size(); i++) {
            AlbumImageInfo info = albumImageList.get(i);
            if (i > 0) {
                builder.append(";");
            }

            File imageFile = new File(albumDir, info.getServerFileName());
            String base64Text = "";
            try {
                base64Text = Base64.getEncoder().encodeToString(readFileBytes(imageFile));
            } catch (IOException e) {
                base64Text = "";
            }

            builder.append(info.getServerFileName()).append(",");
            builder.append(info.getFileName()).append(",");
            builder.append(info.getUploader()).append(",");
            builder.append(info.getUploadTime()).append(",");
            builder.append(base64Text);
        }
        return builder.toString();
    }

    public synchronized String deleteAlbumImage(String username, String serverFileName) {
        AlbumImageInfo target = null;
        for (int i = 0; i < albumImageList.size(); i++) {
            AlbumImageInfo info = albumImageList.get(i);
            if (info.getServerFileName().equals(serverFileName)) {
                target = info;
                break;
            }
        }

        if (target == null) {
            return "FAIL|图片不存在。";
        }
        if (!target.getUploader().equals(username)) {
            return "FAIL|只能删除自己上传的图片。";
        }

        File imageFile = new File(albumDir, target.getServerFileName());
        if (imageFile.exists()) {
            imageFile.delete();
        }
        albumImageList.remove(target);

        try {
            rewriteAlbumMeta();
            log("IMAGE_DELETE", username + " 删除图片 " + target.getFileName());
            return "OK|图片已删除";
        } catch (IOException e) {
            log("ERROR", username + " 删除图片失败：" + e.getMessage());
            return "FAIL|更新相册记录失败：" + e.getMessage();
        }
    }

    private boolean isImageFile(String fileName) {
        String lowerName = fileName.toLowerCase();
        return lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")
                || lowerName.endsWith(".png") || lowerName.endsWith(".gif");
    }

    private void appendAlbumMeta(AlbumImageInfo info) throws IOException {
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(albumMetaFile, true), "UTF-8"));
        writer.write(info.getServerFileName() + "|" + info.getFileName() + "|" + info.getUploader() + "|" + info.getUploadTime());
        writer.newLine();
        writer.close();
    }

    private void rewriteAlbumMeta() throws IOException {
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(albumMetaFile, false), "UTF-8"));
        for (int i = 0; i < albumImageList.size(); i++) {
            AlbumImageInfo info = albumImageList.get(i);
            writer.write(info.getServerFileName() + "|" + info.getFileName() + "|" + info.getUploader() + "|" + info.getUploadTime());
            writer.newLine();
        }
        writer.close();
    }

    private void loadAlbumImages() throws IOException {
        albumImageList.clear();
        BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(albumMetaFile), "UTF-8"));
        String line;
        while ((line = reader.readLine()) != null) {
            String[] parts = line.split("\\|", -1);
            if (parts.length >= 4) {
                File imageFile = new File(albumDir, parts[0]);
                albumImageList.add(new AlbumImageInfo(parts[0], parts[1], parts[2], parts[3], imageFile.getAbsolutePath()));
            }
        }
        reader.close();
    }

    public void broadcastUserList() {
        String line = buildUserListLine();
        synchronized (clientHandlerList) {
            for (ClientHandler clientHandler : clientHandlerList) {
                clientHandler.sendLine(line);
            }
        }
    }

    public void sendUserListTo(ClientHandler clientHandler) {
        clientHandler.sendLine(buildUserListLine());
    }

    private String buildUserListLine() {
        Set<String> onlineUserSet = new HashSet<String>();
        synchronized (clientHandlerList) {
            for (ClientHandler clientHandler : clientHandlerList) {
                onlineUserSet.add(clientHandler.getUsername());
            }
        }

        StringBuilder builder = new StringBuilder("USER_LIST|");
        List<UserInfo> userList = userService.getAllUsers();
        for (int i = 0; i < userList.size(); i++) {
            UserInfo userInfo = userList.get(i);
            if (i > 0) {
                builder.append(";");
            }
            UserProfile profile = userProfileService.getProfile(userInfo.getUsername());
            builder.append(userInfo.getUsername());
            builder.append(",");
            builder.append(profile.getNickname());
            builder.append(",");
            builder.append(onlineUserSet.contains(userInfo.getUsername()) ? "1" : "0");
            builder.append(",");
            builder.append(profile.getSignature());
            builder.append(",");
            builder.append(profile.getAvatarBase64());
        }
        return builder.toString();
    }

    public synchronized String buildAdminOnlineLine() {
        StringBuilder builder = new StringBuilder("ADMIN_ONLINE|");
        synchronized (clientHandlerList) {
            for (int i = 0; i < clientHandlerList.size(); i++) {
                if (i > 0) {
                    builder.append(";");
                }
                builder.append(clientHandlerList.get(i).getUsername());
            }
        }
        return builder.toString();
    }

    public String kickUser(String adminUser, String targetUser) {
        if (targetUser == null || targetUser.trim().length() == 0) {
            return "FAIL|请选择要下线的用户";
        }
        if ("admin".equals(targetUser)) {
            return "FAIL|不能强制管理员自己下线";
        }

        ClientHandler targetHandler = null;
        synchronized (clientHandlerList) {
            for (int i = 0; i < clientHandlerList.size(); i++) {
                ClientHandler clientHandler = clientHandlerList.get(i);
                if (targetUser.equals(clientHandler.getUsername())) {
                    targetHandler = clientHandler;
                    break;
                }
            }
        }

        if (targetHandler == null) {
            return "FAIL|用户不在线";
        }

        log("ADMIN", adminUser + " 强制 " + targetUser + " 下线");
        targetHandler.forceOfflineByAdmin();
        return "OK|已强制 " + targetUser + " 下线";
    }

    public synchronized String readSystemLog() {
        StringBuilder builder = new StringBuilder();
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(systemLogFile), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append("\n");
            }
            reader.close();
        } catch (IOException e) {
            log("ERROR", "读取系统日志失败：" + e.getMessage());
            return "读取系统日志失败：" + e.getMessage();
        }
        return builder.toString();
    }

    public synchronized String buildAdminFileListLine() {
        StringBuilder builder = new StringBuilder("ADMIN_FILES|");
        for (int i = 0; i < sharedFileList.size(); i++) {
            SharedFileInfo info = sharedFileList.get(i);
            if (i > 0) {
                builder.append(";");
            }
            builder.append(info.getServerFileName()).append(",");
            builder.append(info.getFileName()).append(",");
            builder.append(info.getSize()).append(",");
            builder.append(info.getUploader()).append(",");
            builder.append(info.getUploadTime()).append(",");
            builder.append(info.getStatus());
        }
        return builder.toString();
    }

    public synchronized String adminDeleteFile(String adminUser, String serverFileName) {
        SharedFileInfo target = findSharedFile(serverFileName);
        if (target == null) {
            return "FAIL|文件不存在";
        }

        File targetFile = new File(fileDir, target.getServerFileName());
        if (targetFile.exists() && !targetFile.delete()) {
            return "FAIL|删除文件失败";
        }

        sharedFileList.remove(target);
        try {
            rewriteFileMeta();
            log("ADMIN", adminUser + " 删除共享文件 " + target.getFileName());
            return "OK|共享文件已删除";
        } catch (IOException e) {
            log("ERROR", adminUser + " 删除共享文件失败：" + e.getMessage());
            return "FAIL|更新文件记录失败：" + e.getMessage();
        }
    }

    public synchronized String buildAdminAlbumLine() {
        StringBuilder builder = new StringBuilder("ADMIN_ALBUM|");
        for (int i = 0; i < albumImageList.size(); i++) {
            AlbumImageInfo info = albumImageList.get(i);
            if (i > 0) {
                builder.append(";");
            }
            builder.append(info.getServerFileName()).append(",");
            builder.append(info.getFileName()).append(",");
            builder.append(info.getUploader()).append(",");
            builder.append(info.getUploadTime());
        }
        return builder.toString();
    }

    public synchronized String adminDeleteAlbumImage(String adminUser, String serverFileName) {
        AlbumImageInfo target = null;
        for (int i = 0; i < albumImageList.size(); i++) {
            AlbumImageInfo info = albumImageList.get(i);
            if (info.getServerFileName().equals(serverFileName)) {
                target = info;
                break;
            }
        }

        if (target == null) {
            return "FAIL|图片不存在";
        }

        File imageFile = new File(albumDir, target.getServerFileName());
        if (imageFile.exists() && !imageFile.delete()) {
            return "FAIL|删除图片失败";
        }

        albumImageList.remove(target);
        try {
            rewriteAlbumMeta();
            log("IMAGE_DELETE", adminUser + " 删除相册图片 " + target.getFileName());
            log("ADMIN", adminUser + " 删除相册图片 " + target.getFileName());
            return "OK|相册图片已删除";
        } catch (IOException e) {
            log("ERROR", adminUser + " 删除相册图片失败：" + e.getMessage());
            return "FAIL|更新相册记录失败：" + e.getMessage();
        }
    }

    public synchronized void log(String type, String content) {
        try {
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(systemLogFile, true), "UTF-8"));
            String timeText = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            String logLine = timeText + " [" + type + "] " + content;
            writer.write(logLine);
            writer.newLine();
            writer.close();
            notifyNewLog(logLine);
        } catch (IOException e) {
            System.out.println("保存系统日志失败：" + e.getMessage());
        }
    }

    public synchronized void clearSystemLog() {
        try {
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(systemLogFile, false), "UTF-8"));
            writer.close();
            log("ADMIN", "服务端控制台清空日志");
        } catch (IOException e) {
            System.out.println("清空系统日志失败：" + e.getMessage());
        }
    }

    private void notifyServerChanged() {
        if (eventListener != null) {
            eventListener.onServerChanged();
        }
    }

    private void notifyNewLog(String logLine) {
        if (eventListener != null) {
            eventListener.onNewLog(logLine);
        }
    }

    private synchronized void saveHistory(String type, String fromUser, String toUser, String content) {
        try {
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(historyFile, true), "UTF-8"));
            String timeText = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            writer.write(timeText + "|" + type + "|" + fromUser + "|" + toUser + "|" + content);
            writer.newLine();
            writer.close();
        } catch (IOException e) {
            System.out.println("保存聊天记录失败：" + e.getMessage());
        }
    }
}
