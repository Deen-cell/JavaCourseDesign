package client;

import model.ChatMessage;
import model.AlbumImageInfo;
import model.SharedFileInfo;
import model.UserInfo;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * 客户端网络连接类。
 * 当前负责登录、注册、接收用户列表和收发文字/语音消息。
 */
public class ClientNetwork {

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private String serverIp;
    private int serverPort;
    private String username;
    private String nickname;
    private ClientMessageListener messageListener;
    private List<ClientMessageListener> messageListenerList;
    private ClientFileListener fileListener;
    private ClientAlbumListener albumListener;
    private ClientProfileListener profileListener;
    private ClientAdminListener adminListener;
    private boolean listening;

    public ClientNetwork() {
        this.messageListenerList = new ArrayList<ClientMessageListener>();
    }

    /**
     * 登录并连接服务端。
     */
    public void login(String serverIp, int port, String username, String password) throws IOException {
        this.serverIp = serverIp;
        this.serverPort = port;
        this.username = username;
        socket = new Socket(serverIp, port);
        socket.setSoTimeout(5000);
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
        writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);

        writer.println("LOGIN|" + username + "|" + password);
        String reply = reader.readLine();
        if (reply == null) {
            close();
            throw new IOException("服务端没有返回登录结果。");
        }

        String[] parts = reply.split("\\|", -1);
        if ("LOGIN_SUCCESS".equals(parts[0])) {
            nickname = parts.length > 1 ? parts[1] : username;
            socket.setSoTimeout(0);
            return;
        }

        close();
        String message = parts.length > 1 ? parts[1] : "登录失败。";
        throw new IOException(message);
    }

    /**
     * 注册新用户。
     * 注册只需要短连接，服务端写入 users.txt 后就会关闭连接。
     */
    public static void register(String serverIp, int port, String username, String password, String nickname) throws IOException {
        Socket registerSocket = null;

        try {
            registerSocket = new Socket(serverIp, port);
            registerSocket.setSoTimeout(5000);

            BufferedReader registerReader = new BufferedReader(new InputStreamReader(registerSocket.getInputStream(), "UTF-8"));
            PrintWriter registerWriter = new PrintWriter(new OutputStreamWriter(registerSocket.getOutputStream(), "UTF-8"), true);

            registerWriter.println("REGISTER|" + username + "|" + password + "|" + nickname);
            String reply = registerReader.readLine();

            if (reply == null) {
                throw new IOException("服务端没有返回注册结果。");
            }

            String[] parts = reply.split("\\|", -1);
            if ("REGISTER_SUCCESS".equals(parts[0])) {
                return;
            }

            String message = parts.length > 1 ? parts[1] : "注册失败。";
            throw new IOException(message);
        } finally {
            if (registerSocket != null) {
                registerSocket.close();
            }
        }
    }

    public void setMessageListener(ClientMessageListener messageListener) {
        this.messageListener = messageListener;
        addMessageListener(messageListener);
    }

    public void addMessageListener(ClientMessageListener listener) {
        if (listener == null) {
            return;
        }
        if (!messageListenerList.contains(listener)) {
            messageListenerList.add(listener);
        }
    }

    public void setFileListener(ClientFileListener fileListener) {
        this.fileListener = fileListener;
    }

    public void setAlbumListener(ClientAlbumListener albumListener) {
        this.albumListener = albumListener;
    }

    public void setProfileListener(ClientProfileListener profileListener) {
        this.profileListener = profileListener;
    }

    public void setAdminListener(ClientAdminListener adminListener) {
        this.adminListener = adminListener;
    }

    /**
     * 启动后台线程，持续接收服务端推送。
     */
    public void startListen() {
        if (listening) {
            return;
        }

        listening = true;
        Thread listenThread = new Thread(new Runnable() {
            @Override
            public void run() {
                listenLoop();
            }
        });
        listenThread.start();
    }

    private void listenLoop() {
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                handleServerLine(line);
            }
        } catch (IOException e) {
            // 关闭窗口时 socket 会被关闭，这里不弹窗，交给界面决定如何展示。
        } finally {
            listening = false;
            notifyDisconnected();
        }
    }

    private void handleServerLine(String line) {
        if (line.startsWith("USER_LIST|")) {
            List<UserInfo> userList = parseUserList(line.substring("USER_LIST|".length()));
            notifyUserList(userList);
            return;
        }

        if (line.startsWith("MSG|")) {
            ChatMessage message = parseTextMessage(line);
            if (message != null) {
                notifyChatMessage(message);
            }
            return;
        }

        if (line.startsWith("VOICE|")) {
            ChatMessage message = parseVoiceMessage(line);
            if (message != null) {
                notifyChatMessage(message);
            }
            return;
        }

        if (line.startsWith("FILE_LIST|")) {
            if (fileListener != null) {
                fileListener.onFileList(parseFileList(line.substring("FILE_LIST|".length())));
            }
            return;
        }

        if (line.startsWith("UPLOAD_RESULT|")) {
            handleUploadResult(line);
            return;
        }

        if (line.startsWith("FILE_DATA|")) {
            handleFileData(line);
            return;
        }

        if (line.startsWith("FILE_ERROR|")) {
            if (fileListener != null) {
                fileListener.onDownloadResult(false, line.substring("FILE_ERROR|".length()), null);
            }
            return;
        }

        if (line.startsWith("ALBUM_LIST|")) {
            if (albumListener != null) {
                albumListener.onAlbumList(parseAlbumList(line.substring("ALBUM_LIST|".length())));
            }
            return;
        }

        if (line.startsWith("ALBUM_UPLOAD_RESULT|")) {
            handleAlbumUploadResult(line);
            return;
        }

        if (line.startsWith("ALBUM_DELETE_RESULT|")) {
            handleAlbumDeleteResult(line);
            return;
        }

        if (line.startsWith("PROFILE_RESULT|")) {
            handleProfileResult(line);
            return;
        }

        if (line.startsWith("ADMIN_ONLINE|")) {
            if (adminListener != null) {
                adminListener.onAdminOnlineUsers(parseOnlineUsers(line.substring("ADMIN_ONLINE|".length())));
            }
            return;
        }

        if (line.startsWith("ADMIN_LOG|")) {
            if (adminListener != null) {
                adminListener.onAdminLog(line.substring("ADMIN_LOG|".length()).replace("\\n", "\n"));
            }
            return;
        }

        if (line.startsWith("ADMIN_FILES|")) {
            if (adminListener != null) {
                adminListener.onAdminFiles(parseFileList(line.substring("ADMIN_FILES|".length())));
            }
            return;
        }

        if (line.startsWith("ADMIN_ALBUM|")) {
            if (adminListener != null) {
                adminListener.onAdminAlbumImages(parseAdminAlbumList(line.substring("ADMIN_ALBUM|".length())));
            }
            return;
        }

        if (line.startsWith("ADMIN_RESULT|")) {
            handleAdminResult(line);
        }
    }

    private List<UserInfo> parseUserList(String text) {
        List<UserInfo> userList = new ArrayList<UserInfo>();
        if (text.length() == 0) {
            return userList;
        }

        String[] userItems = text.split(";");
        for (int i = 0; i < userItems.length; i++) {
            String[] parts = userItems[i].split(",", 5);
            if (parts.length >= 3) {
                String signature = parts.length >= 4 ? parts[3] : "";
                String avatarBase64 = parts.length >= 5 ? parts[4] : "";
                String avatarPath = saveAvatarToCache(parts[0], avatarBase64);
                userList.add(new UserInfo(parts[0], parts[1], "1".equals(parts[2]), signature, avatarPath));
            }
        }
        return userList;
    }

    private String saveAvatarToCache(String username, String avatarBase64) {
        if (avatarBase64 == null || avatarBase64.length() == 0) {
            return "";
        }

        try {
            File cacheDir = new File("profile_cache");
            if (!cacheDir.exists()) {
                cacheDir.mkdirs();
            }
            File avatarFile = new File(cacheDir, "avatar_" + username + ".png");
            byte[] bytes = Base64.getDecoder().decode(avatarBase64);
            FileOutputStream outputStream = new FileOutputStream(avatarFile);
            outputStream.write(bytes);
            outputStream.close();
            return avatarFile.getAbsolutePath();
        } catch (Exception e) {
            System.out.println("保存头像缓存失败：" + e.getMessage());
            return "";
        }
    }

    private ChatMessage parseTextMessage(String line) {
        String[] parts = line.split("\\|", 6);
        if (parts.length < 6) {
            return null;
        }

        return new ChatMessage(parts[1], parts[2], parts[3], parts[4], parts[5], System.currentTimeMillis());
    }

    private ChatMessage parseVoiceMessage(String line) {
        String[] parts = line.split("\\|", 8);
        if (parts.length < 8) {
            return null;
        }

        try {
            String type = parts[1];
            String fromUser = parts[2];
            String fromNickname = parts[3];
            String toUser = parts[4];
            int seconds = Integer.parseInt(parts[5]);
            String fileName = parts[6];
            byte[] fileBytes = Base64.getDecoder().decode(parts[7]);

            File voiceDir = new File("voices");
            if (!voiceDir.exists()) {
                voiceDir.mkdirs();
            }

            File voiceFile = new File(voiceDir, "recv_" + System.currentTimeMillis() + "_" + fileName);
            FileOutputStream outputStream = new FileOutputStream(voiceFile);
            outputStream.write(fileBytes);
            outputStream.close();

            return ChatMessage.createVoiceMessage(type, fromUser, fromNickname, toUser,
                    voiceFile.getAbsolutePath(), seconds, System.currentTimeMillis());
        } catch (Exception e) {
            System.out.println("接收语音消息失败：" + e.getMessage());
            return null;
        }
    }

    private List<SharedFileInfo> parseFileList(String text) {
        List<SharedFileInfo> fileList = new ArrayList<SharedFileInfo>();
        if (text.length() == 0) {
            return fileList;
        }

        String[] fileItems = text.split(";");
        for (int i = 0; i < fileItems.length; i++) {
            String[] parts = fileItems[i].split(",", -1);
            if (parts.length >= 6) {
                long size = 0;
                try {
                    size = Long.parseLong(parts[2]);
                } catch (NumberFormatException e) {
                    size = 0;
                }
                fileList.add(new SharedFileInfo(parts[0], parts[1], size, parts[3], parts[4], parts[5]));
            }
        }
        return fileList;
    }

    private void handleUploadResult(String line) {
        String[] parts = line.split("\\|", 3);
        if (fileListener != null) {
            boolean success = parts.length >= 2 && "OK".equals(parts[1]);
            String message = parts.length >= 3 ? parts[2] : "";
            fileListener.onUploadResult(success, message);
        }
    }

    private void handleFileData(String line) {
        String[] parts = line.split("\\|", 5);
        if (parts.length < 5) {
            if (fileListener != null) {
                fileListener.onDownloadResult(false, "下载数据不完整。", null);
            }
            return;
        }

        try {
            String fileName = parts[2];
            byte[] fileBytes = Base64.getDecoder().decode(parts[4]);

            File downloadDir = new File("downloads");
            if (!downloadDir.exists()) {
                downloadDir.mkdirs();
            }

            File downloadFile = new File(downloadDir, fileName);
            FileOutputStream outputStream = new FileOutputStream(downloadFile);
            int offset = 0;
            int chunkSize = 4096;
            while (offset < fileBytes.length) {
                int writeLength = Math.min(chunkSize, fileBytes.length - offset);
                outputStream.write(fileBytes, offset, writeLength);
                offset += writeLength;
                notifyDownloadProgress(offset, fileBytes.length);
            }
            outputStream.close();

            if (fileListener != null) {
                fileListener.onDownloadResult(true, "下载完成。", downloadFile);
            }
        } catch (Exception e) {
            if (fileListener != null) {
                fileListener.onDownloadResult(false, "下载失败：" + e.getMessage(), null);
            }
        }
    }

    private List<AlbumImageInfo> parseAlbumList(String text) {
        List<AlbumImageInfo> imageList = new ArrayList<AlbumImageInfo>();
        if (text.length() == 0) {
            return imageList;
        }

        File cacheDir = new File("album_cache");
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }

        String[] imageItems = text.split(";");
        for (int i = 0; i < imageItems.length; i++) {
            String[] parts = imageItems[i].split(",", 5);
            if (parts.length >= 5) {
                try {
                    byte[] imageBytes = Base64.getDecoder().decode(parts[4]);
                    File imageFile = new File(cacheDir, parts[0]);
                    FileOutputStream outputStream = new FileOutputStream(imageFile);
                    outputStream.write(imageBytes);
                    outputStream.close();

                    imageList.add(new AlbumImageInfo(parts[0], parts[1], parts[2], parts[3], imageFile.getAbsolutePath()));
                } catch (Exception e) {
                    System.out.println("读取相册图片失败：" + e.getMessage());
                }
            }
        }
        return imageList;
    }

    private void handleAlbumUploadResult(String line) {
        String[] parts = line.split("\\|", 3);
        if (albumListener != null) {
            boolean success = parts.length >= 2 && "OK".equals(parts[1]);
            String message = parts.length >= 3 ? parts[2] : "";
            albumListener.onAlbumUploadResult(success, message);
        }
    }

    private void handleAlbumDeleteResult(String line) {
        String[] parts = line.split("\\|", 3);
        if (albumListener != null) {
            boolean success = parts.length >= 2 && "OK".equals(parts[1]);
            String message = parts.length >= 3 ? parts[2] : "";
            albumListener.onAlbumDeleteResult(success, message);
        }
    }

    private void handleProfileResult(String line) {
        String[] parts = line.split("\\|", 3);
        if (profileListener != null) {
            boolean success = parts.length >= 2 && "OK".equals(parts[1]);
            String message = parts.length >= 3 ? parts[2] : "";
            profileListener.onProfileUpdateResult(success, message);
        }
    }

    private List<String> parseOnlineUsers(String text) {
        List<String> userList = new ArrayList<String>();
        if (text.length() == 0) {
            return userList;
        }

        String[] items = text.split(";");
        for (int i = 0; i < items.length; i++) {
            if (items[i].trim().length() > 0) {
                userList.add(items[i]);
            }
        }
        return userList;
    }

    private List<AlbumImageInfo> parseAdminAlbumList(String text) {
        List<AlbumImageInfo> imageList = new ArrayList<AlbumImageInfo>();
        if (text.length() == 0) {
            return imageList;
        }

        String[] imageItems = text.split(";");
        for (int i = 0; i < imageItems.length; i++) {
            String[] parts = imageItems[i].split(",", -1);
            if (parts.length >= 4) {
                imageList.add(new AlbumImageInfo(parts[0], parts[1], parts[2], parts[3], ""));
            }
        }
        return imageList;
    }

    private void handleAdminResult(String line) {
        String[] parts = line.split("\\|", 3);
        if (adminListener != null) {
            boolean success = parts.length >= 2 && "OK".equals(parts[1]);
            String message = parts.length >= 3 ? parts[2] : "";
            adminListener.onAdminResult(success, message);
        }
    }

    private void notifyUserList(List<UserInfo> userList) {
        for (int i = 0; i < messageListenerList.size(); i++) {
            messageListenerList.get(i).onUserList(userList);
        }
    }

    private void notifyChatMessage(ChatMessage message) {
        for (int i = 0; i < messageListenerList.size(); i++) {
            messageListenerList.get(i).onChatMessage(message);
        }
    }

    private void notifyDisconnected() {
        for (int i = 0; i < messageListenerList.size(); i++) {
            messageListenerList.get(i).onDisconnected();
        }
    }

    public void sendGroupMessage(String content) {
        if (writer != null) {
            writer.println("SEND_GROUP|" + content);
        }
    }

    public void sendPrivateMessage(String toUser, String content) {
        if (writer != null) {
            writer.println("SEND_PRIVATE|" + toUser + "|" + content);
        }
    }

    public void requestUserList() {
        if (writer != null) {
            writer.println("USER_LIST_REQUEST");
        }
    }

    public void requestFileList() {
        if (writer != null) {
            writer.println("LIST_FILES");
        }
    }

    public void uploadFile(File file, TransferProgressListener progressListener) throws IOException {
        if (writer == null) {
            throw new IOException("尚未连接服务端。");
        }

        byte[] fileBytes = readFileBytes(file, progressListener);
        String base64Text = Base64.getEncoder().encodeToString(fileBytes);
        writer.println("UPLOAD_FILE|" + sanitizeName(file.getName()) + "|" + file.length() + "|" + base64Text);
        if (progressListener != null) {
            progressListener.onProgress(90);
        }
    }

    public void downloadFile(SharedFileInfo fileInfo) {
        if (writer != null) {
            writer.println("DOWNLOAD_FILE|" + fileInfo.getServerFileName());
        }
    }

    public void requestAlbumList() {
        if (writer != null) {
            writer.println("ALBUM_LIST");
        }
    }

    public void uploadAlbumImage(File imageFile) throws IOException {
        if (writer == null) {
            throw new IOException("尚未连接服务端。");
        }

        byte[] imageBytes = readFileBytes(imageFile, null);
        String base64Text = Base64.getEncoder().encodeToString(imageBytes);
        writer.println("UPLOAD_ALBUM|" + sanitizeName(imageFile.getName()) + "|" + base64Text);
    }

    public void deleteAlbumImage(AlbumImageInfo imageInfo) {
        if (writer != null) {
            writer.println("DELETE_ALBUM|" + imageInfo.getServerFileName());
        }
    }

    public void updateProfile(String nickname, String signature, File avatarFile) throws IOException {
        if (writer == null) {
            throw new IOException("尚未连接服务端。");
        }

        this.nickname = cleanText(nickname);
        String avatarBase64 = "";
        if (avatarFile != null) {
            byte[] bytes = readFileBytes(avatarFile, null);
            avatarBase64 = Base64.getEncoder().encodeToString(bytes);
        }

        writer.println("UPDATE_PROFILE|" + cleanText(nickname) + "|" + cleanText(signature) + "|" + avatarBase64);
    }

    public void adminRequestOnlineUsers() {
        if (writer != null) {
            writer.println("ADMIN_ONLINE");
        }
    }

    public void adminKickUser(String username) {
        if (writer != null) {
            writer.println("ADMIN_KICK|" + username);
        }
    }

    public void adminRequestLog() {
        if (writer != null) {
            writer.println("ADMIN_LOG");
        }
    }

    public void adminRequestFiles() {
        if (writer != null) {
            writer.println("ADMIN_FILES");
        }
    }

    public void adminDeleteFile(String serverFileName) {
        if (writer != null) {
            writer.println("ADMIN_DELETE_FILE|" + serverFileName);
        }
    }

    public void adminRequestAlbumImages() {
        if (writer != null) {
            writer.println("ADMIN_ALBUM");
        }
    }

    public void adminDeleteAlbumImage(String serverFileName) {
        if (writer != null) {
            writer.println("ADMIN_DELETE_ALBUM|" + serverFileName);
        }
    }

    private String cleanText(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("|", " ").replace(",", " ").replace(";", " ").trim();
    }

    private byte[] readFileBytes(File file, TransferProgressListener progressListener) throws IOException {
        FileInputStream inputStream = new FileInputStream(file);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        long total = file.length();
        long current = 0;
        int readLength;
        while ((readLength = inputStream.read(buffer)) != -1) {
            outputStream.write(buffer, 0, readLength);
            current += readLength;
            if (progressListener != null && total > 0) {
                int percent = (int) (current * 80 / total);
                progressListener.onProgress(percent);
            }
        }
        inputStream.close();
        return outputStream.toByteArray();
    }

    private String sanitizeName(String fileName) {
        return fileName.replace("|", "_").replace(",", "_").replace(";", "_")
                .replace("\\", "_").replace("/", "_");
    }

    private void notifyDownloadProgress(int current, int total) {
        if (fileListener != null && total > 0) {
            int percent = (int) (current * 100L / total);
            fileListener.onDownloadProgress(percent);
        }
    }

    public void sendGroupVoice(File voiceFile, int seconds) throws IOException {
        sendVoiceLine("SEND_VOICE_GROUP|" + seconds + "|" + voiceFile.getName() + "|", voiceFile);
    }

    public void sendPrivateVoice(String toUser, File voiceFile, int seconds) throws IOException {
        sendVoiceLine("SEND_VOICE_PRIVATE|" + toUser + "|" + seconds + "|" + voiceFile.getName() + "|", voiceFile);
    }

    private void sendVoiceLine(String prefix, File voiceFile) throws IOException {
        if (writer == null) {
            throw new IOException("尚未连接服务端。");
        }

        byte[] fileBytes = Files.readAllBytes(voiceFile.toPath());
        String base64Text = Base64.getEncoder().encodeToString(fileBytes);
        writer.println(prefix + base64Text);
    }

    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    public String getUsername() {
        return username;
    }

    public String getNickname() {
        return nickname;
    }

    public String getServerIp() {
        return serverIp;
    }

    public int getServerPort() {
        return serverPort;
    }

    public void close() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            System.out.println("关闭客户端网络连接失败：" + e.getMessage());
        }
    }
}
