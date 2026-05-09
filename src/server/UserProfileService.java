package server;

import model.UserProfile;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户资料管理类。
 * 资料保存在 server_data/user_profiles.txt。
 */
public class UserProfileService {

    private File profileFile;
    private UserService userService;
    private Map<String, UserProfile> profileMap;

    public UserProfileService(String filePath, UserService userService) throws IOException {
        this.profileFile = new File(filePath);
        this.userService = userService;
        this.profileMap = new HashMap<String, UserProfile>();
        initProfileFile();
        loadProfiles();
        ensureDefaultProfiles();
    }

    private void initProfileFile() throws IOException {
        File parent = profileFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        if (!profileFile.exists()) {
            profileFile.createNewFile();
        }
    }

    private synchronized void loadProfiles() throws IOException {
        profileMap.clear();
        BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(profileFile), "UTF-8"));
        String line;
        while ((line = reader.readLine()) != null) {
            String[] parts = line.split("\\|", -1);
            if (parts.length >= 4) {
                profileMap.put(parts[0], new UserProfile(parts[0], parts[1], parts[2], parts[3], ""));
            }
        }
        reader.close();
    }

    private synchronized void ensureDefaultProfiles() throws IOException {
        boolean changed = false;
        List<model.UserInfo> userList = userService.getAllUsers();
        for (int i = 0; i < userList.size(); i++) {
            model.UserInfo userInfo = userList.get(i);
            if (!profileMap.containsKey(userInfo.getUsername())) {
                profileMap.put(userInfo.getUsername(), new UserProfile(
                        userInfo.getUsername(), userInfo.getNickname(), "", "", ""));
                changed = true;
            }
        }
        if (changed) {
            saveAllProfiles();
        }
    }

    public synchronized UserProfile getProfile(String username) {
        UserProfile profile = profileMap.get(username);
        if (profile == null) {
            profile = new UserProfile(username, userService.getNickname(username), "", "", "");
            profileMap.put(username, profile);
        }
        return profile;
    }

    public synchronized UserResult updateProfile(String username, String nickname, String signature, String avatarBase64) {
        if (nickname == null || nickname.trim().length() == 0) {
            return new UserResult(false, "昵称不能为空。", "");
        }

        UserProfile oldProfile = getProfile(username);
        String avatar = avatarBase64;
        if (avatar == null || avatar.length() == 0) {
            avatar = oldProfile.getAvatarBase64();
        }

        UserProfile newProfile = new UserProfile(username, cleanText(nickname), cleanText(signature), avatar, "");
        profileMap.put(username, newProfile);

        try {
            saveAllProfiles();
            return new UserResult(true, "用户资料已保存。", newProfile.getNickname());
        } catch (IOException e) {
            return new UserResult(false, "保存用户资料失败：" + e.getMessage(), "");
        }
    }

    private String cleanText(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("|", " ").replace(",", " ").replace(";", " ").trim();
    }

    private synchronized void saveAllProfiles() throws IOException {
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(profileFile, false), "UTF-8"));
        for (UserProfile profile : profileMap.values()) {
            writer.write(profile.getUsername() + "|" + profile.getNickname() + "|"
                    + profile.getSignature() + "|" + profile.getAvatarBase64());
            writer.newLine();
        }
        writer.close();
    }
}
