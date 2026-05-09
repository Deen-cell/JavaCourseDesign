package server;

import model.UserInfo;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户数据管理类。
 * 用户信息保存在 server_data/users.txt，不使用数据库。
 */
public class UserService {

    private File userFile;
    private Map<String, User> userMap;
    private Map<String, Integer> wrongCountMap;
    private Map<String, Long> lockTimeMap;

    public UserService(String filePath) throws IOException {
        userFile = new File(filePath);
        userMap = new HashMap<String, User>();
        wrongCountMap = new HashMap<String, Integer>();
        lockTimeMap = new HashMap<String, Long>();

        initUserFile();
        loadUsers();
    }

    /**
     * 如果用户文件不存在，就创建默认账号。
     */
    private void initUserFile() throws IOException {
        File parent = userFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        if (!userFile.exists()) {
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(userFile), "UTF-8"));
            writer.write("admin|123456|管理员");
            writer.newLine();
            writer.write("tom|123456|Tom");
            writer.newLine();
            writer.write("lucy|123456|Lucy");
            writer.newLine();
            writer.write("jack|123456|Jack");
            writer.newLine();
            writer.close();
        }
    }

    /**
     * 从 users.txt 读取所有用户。
     */
    private synchronized void loadUsers() throws IOException {
        userMap.clear();

        BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(userFile), "UTF-8"));
        String line;
        while ((line = reader.readLine()) != null) {
            String[] parts = line.split("\\|", -1);
            if (parts.length >= 3) {
                User user = new User(parts[0], parts[1], parts[2]);
                userMap.put(user.getUsername(), user);
            }
        }
        reader.close();
    }

    public synchronized UserResult login(String username, String password) {
        long now = System.currentTimeMillis();
        Long lockEndTime = lockTimeMap.get(username);
        if (lockEndTime != null && now < lockEndTime.longValue()) {
            long seconds = (lockEndTime.longValue() - now + 999) / 1000;
            return new UserResult(false, "密码错误次数过多，请 " + seconds + " 秒后再试。", "");
        }

        User user = userMap.get(username);
        if (user == null) {
            return new UserResult(false, "用户不存在。", "");
        }

        if (!user.getPassword().equals(password)) {
            int wrongCount = 1;
            if (wrongCountMap.containsKey(username)) {
                wrongCount = wrongCountMap.get(username).intValue() + 1;
            }
            wrongCountMap.put(username, Integer.valueOf(wrongCount));

            if (wrongCount >= 3) {
                wrongCountMap.put(username, Integer.valueOf(0));
                lockTimeMap.put(username, Long.valueOf(now + 30 * 1000));
                return new UserResult(false, "密码错误 3 次，账号已锁定 30 秒。", "");
            }

            return new UserResult(false, "密码错误，还可以尝试 " + (3 - wrongCount) + " 次。", "");
        }

        wrongCountMap.put(username, Integer.valueOf(0));
        lockTimeMap.remove(username);
        return new UserResult(true, "登录成功。", user.getNickname());
    }

    public synchronized UserResult register(String username, String password, String nickname) {
        if (username.length() == 0 || password.length() == 0 || nickname.length() == 0) {
            return new UserResult(false, "用户名、密码和昵称不能为空。", "");
        }

        if (username.indexOf('|') >= 0 || password.indexOf('|') >= 0 || nickname.indexOf('|') >= 0) {
            return new UserResult(false, "用户名、密码和昵称不能包含 | 符号。", "");
        }

        if (userMap.containsKey(username)) {
            return new UserResult(false, "用户名已存在。", "");
        }

        User user = new User(username, password, nickname);
        userMap.put(username, user);

        try {
            appendUser(user);
        } catch (IOException e) {
            userMap.remove(username);
            return new UserResult(false, "写入用户文件失败：" + e.getMessage(), "");
        }

        return new UserResult(true, "注册成功。", nickname);
    }

    public synchronized List<UserInfo> getAllUsers() {
        List<UserInfo> userList = new ArrayList<UserInfo>();
        for (User user : userMap.values()) {
            userList.add(new UserInfo(user.getUsername(), user.getNickname(), false));
        }
        return userList;
    }

    public synchronized String getNickname(String username) {
        User user = userMap.get(username);
        if (user == null) {
            return username;
        }
        return user.getNickname();
    }

    private void appendUser(User user) throws IOException {
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(userFile, true), "UTF-8"));
        writer.write(user.getUsername() + "|" + user.getPassword() + "|" + user.getNickname());
        writer.newLine();
        writer.close();
    }

    /**
     * 简单用户对象。
     */
    private static class User {
        private String username;
        private String password;
        private String nickname;

        public User(String username, String password, String nickname) {
            this.username = username;
            this.password = password;
            this.nickname = nickname;
        }

        public String getUsername() {
            return username;
        }

        public String getPassword() {
            return password;
        }

        public String getNickname() {
            return nickname;
        }
    }
}
