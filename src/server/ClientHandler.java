package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 单个客户端连接处理类。
 * 每个客户端连接都会由一个独立线程运行本类。
 */
public class ClientHandler implements Runnable {

    private Socket socket;
    private ChatServer chatServer;
    private String username;
    private BufferedReader reader;
    private PrintWriter writer;
    private boolean online;
    private String clientIp;
    private String loginTime;

    public ClientHandler(Socket socket, ChatServer chatServer) {
        this.socket = socket;
        this.chatServer = chatServer;
        this.username = "未知用户";
        this.online = false;
        this.clientIp = socket.getInetAddress().getHostAddress();
        this.loginTime = "";
    }

    @Override
    public void run() {
        try {
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);

            String firstLine = reader.readLine();
            if (firstLine == null) {
                return;
            }

            String[] parts = firstLine.split("\\|", -1);
            if ("REGISTER".equals(parts[0])) {
                handleRegister(parts);
                return;
            }

            if ("LOGIN".equals(parts[0])) {
                handleLogin(parts);
                return;
            }

            writer.println("FAIL|未知请求");
        } catch (IOException e) {
            System.out.println(username + " 连接异常：" + e.getMessage());
            chatServer.log("ERROR", username + " 连接异常：" + e.getMessage());
        } finally {
            close();
            if (online) {
                chatServer.removeClient(this);
            }
        }
    }

    private void handleRegister(String[] parts) {
        if (parts.length < 4) {
            writer.println("REGISTER_FAIL|注册信息不完整");
            return;
        }

        String registerName = parts[1].trim();
        String password = parts[2].trim();
        String nickname = parts[3].trim();

        UserResult result = chatServer.getUserService().register(registerName, password, nickname);
        if (result.isSuccess()) {
            writer.println("REGISTER_SUCCESS|" + result.getMessage());
            System.out.println(registerName + " 注册成功");
            chatServer.broadcastUserList();
        } else {
            writer.println("REGISTER_FAIL|" + result.getMessage());
        }
    }

    private void handleLogin(String[] parts) throws IOException {
        if (parts.length < 3) {
            writer.println("LOGIN_FAIL|登录信息不完整");
            return;
        }

        String loginName = parts[1].trim();
        String password = parts[2].trim();
        UserResult result = chatServer.getUserService().login(loginName, password);

        if (!result.isSuccess()) {
            writer.println("LOGIN_FAIL|" + result.getMessage());
            chatServer.log("ERROR", loginName + " 登录失败：" + result.getMessage());
            return;
        }

        username = loginName;
        online = true;
        loginTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        writer.println("LOGIN_SUCCESS|" + result.getNickname());
        chatServer.log("LOGIN", loginName + " 登录成功");
        chatServer.addClient(this);

        String line;
        while ((line = reader.readLine()) != null) {
            handleClientMessage(line);
        }
    }

    private void handleClientMessage(String line) {
        if (line.startsWith("SEND_GROUP|")) {
            String content = line.substring("SEND_GROUP|".length()).trim();
            if (content.length() > 0) {
                chatServer.sendGroupMessage(username, content);
            }
            return;
        }

        if ("USER_LIST_REQUEST".equals(line)) {
            chatServer.sendUserListTo(this);
            return;
        }

        if (line.startsWith("SEND_PRIVATE|")) {
            String[] parts = line.split("\\|", 3);
            if (parts.length == 3 && parts[1].trim().length() > 0 && parts[2].trim().length() > 0) {
                chatServer.sendPrivateMessage(username, parts[1].trim(), parts[2].trim());
            }
            return;
        }

        if (line.startsWith("SEND_VOICE_GROUP|")) {
            String[] parts = line.split("\\|", 4);
            if (parts.length == 4) {
                chatServer.sendGroupVoice(username, parseSeconds(parts[1]), parts[2], parts[3]);
            }
            return;
        }

        if (line.startsWith("SEND_VOICE_PRIVATE|")) {
            String[] parts = line.split("\\|", 5);
            if (parts.length == 5) {
                chatServer.sendPrivateVoice(username, parts[1], parseSeconds(parts[2]), parts[3], parts[4]);
            }
            return;
        }

        if (line.startsWith("UPLOAD_FILE|")) {
            String[] parts = line.split("\\|", 4);
            if (parts.length == 4) {
                long size = parseLong(parts[2]);
                String result = chatServer.saveUploadedFile(username, parts[1], size, parts[3]);
                sendLine("UPLOAD_RESULT|" + result);
                sendLine(chatServer.buildFileListLine());
            } else {
                sendLine("UPLOAD_RESULT|FAIL|上传信息不完整。");
            }
            return;
        }

        if ("LIST_FILES".equals(line)) {
            sendLine(chatServer.buildFileListLine());
            return;
        }

        if (line.startsWith("DOWNLOAD_FILE|")) {
            String serverFileName = line.substring("DOWNLOAD_FILE|".length()).trim();
            if (serverFileName.length() == 0) {
                sendLine("FILE_ERROR|请选择要下载的文件。");
            } else {
                sendLine(chatServer.buildDownloadLine(serverFileName));
            }
            return;
        }

        if (line.startsWith("UPLOAD_ALBUM|")) {
            String[] parts = line.split("\\|", 3);
            if (parts.length == 3) {
                String result = chatServer.saveAlbumImage(username, parts[1], parts[2]);
                sendLine("ALBUM_UPLOAD_RESULT|" + result);
                sendLine(chatServer.buildAlbumListLine());
            } else {
                sendLine("ALBUM_UPLOAD_RESULT|FAIL|图片上传信息不完整。");
            }
            return;
        }

        if ("ALBUM_LIST".equals(line)) {
            sendLine(chatServer.buildAlbumListLine());
            return;
        }

        if (line.startsWith("DELETE_ALBUM|")) {
            String serverFileName = line.substring("DELETE_ALBUM|".length()).trim();
            String result = chatServer.deleteAlbumImage(username, serverFileName);
            sendLine("ALBUM_DELETE_RESULT|" + result);
            sendLine(chatServer.buildAlbumListLine());
            return;
        }

        if ("ADMIN_ONLINE".equals(line)) {
            if (isAdmin()) {
                sendLine(chatServer.buildAdminOnlineLine());
            } else {
                sendLine("ADMIN_RESULT|FAIL|没有管理员权限");
            }
            return;
        }

        if (line.startsWith("ADMIN_KICK|")) {
            if (isAdmin()) {
                String targetUser = line.substring("ADMIN_KICK|".length()).trim();
                String result = chatServer.kickUser(username, targetUser);
                sendLine("ADMIN_RESULT|" + result);
                sendLine(chatServer.buildAdminOnlineLine());
            } else {
                sendLine("ADMIN_RESULT|FAIL|没有管理员权限");
            }
            return;
        }

        if ("ADMIN_LOG".equals(line)) {
            if (isAdmin()) {
                String logText = chatServer.readSystemLog().replace("\r", "").replace("\n", "\\n");
                sendLine("ADMIN_LOG|" + logText);
            } else {
                sendLine("ADMIN_RESULT|FAIL|没有管理员权限");
            }
            return;
        }

        if ("ADMIN_FILES".equals(line)) {
            if (isAdmin()) {
                sendLine(chatServer.buildAdminFileListLine());
            } else {
                sendLine("ADMIN_RESULT|FAIL|没有管理员权限");
            }
            return;
        }

        if (line.startsWith("ADMIN_DELETE_FILE|")) {
            if (isAdmin()) {
                String serverFileName = line.substring("ADMIN_DELETE_FILE|".length()).trim();
                String result = chatServer.adminDeleteFile(username, serverFileName);
                sendLine("ADMIN_RESULT|" + result);
                sendLine(chatServer.buildAdminFileListLine());
            } else {
                sendLine("ADMIN_RESULT|FAIL|没有管理员权限");
            }
            return;
        }

        if ("ADMIN_ALBUM".equals(line)) {
            if (isAdmin()) {
                sendLine(chatServer.buildAdminAlbumLine());
            } else {
                sendLine("ADMIN_RESULT|FAIL|没有管理员权限");
            }
            return;
        }

        if (line.startsWith("ADMIN_DELETE_ALBUM|")) {
            if (isAdmin()) {
                String serverFileName = line.substring("ADMIN_DELETE_ALBUM|".length()).trim();
                String result = chatServer.adminDeleteAlbumImage(username, serverFileName);
                sendLine("ADMIN_RESULT|" + result);
                sendLine(chatServer.buildAdminAlbumLine());
            } else {
                sendLine("ADMIN_RESULT|FAIL|没有管理员权限");
            }
            return;
        }

        if (line.startsWith("UPDATE_PROFILE|")) {
            String[] parts = line.split("\\|", 4);
            if (parts.length == 4) {
                UserResult result = chatServer.getUserProfileService().updateProfile(username, parts[1], parts[2], parts[3]);
                if (result.isSuccess()) {
                    sendLine("PROFILE_RESULT|OK|" + result.getMessage());
                    chatServer.broadcastUserList();
                } else {
                    sendLine("PROFILE_RESULT|FAIL|" + result.getMessage());
                }
            } else {
                sendLine("PROFILE_RESULT|FAIL|资料信息不完整。");
            }
        }
    }

    private boolean isAdmin() {
        return "admin".equals(username);
    }

    private int parseSeconds(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private long parseLong(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public String getUsername() {
        return username;
    }

    public String getClientIp() {
        return clientIp;
    }

    public String getLoginTime() {
        return loginTime;
    }

    public boolean isOnline() {
        return online;
    }

    public void sendLine(String line) {
        if (writer != null) {
            writer.println(line);
        }
    }

    public void forceOfflineByAdmin() {
        sendLine("KICKED|管理员已强制你下线");
        close();
    }

    private void close() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            System.out.println("关闭客户端连接失败：" + e.getMessage());
        }
    }
}
