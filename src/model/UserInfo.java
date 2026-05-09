package model;

/**
 * 用户列表中展示的用户信息。
 */
public class UserInfo {

    private String username;
    private String nickname;
    private boolean online;
    private String signature;
    private String avatarPath;

    public UserInfo(String username, String nickname, boolean online) {
        this(username, nickname, online, "", "");
    }

    public UserInfo(String username, String nickname, boolean online, String signature, String avatarPath) {
        this.username = username;
        this.nickname = nickname;
        this.online = online;
        this.signature = signature;
        this.avatarPath = avatarPath;
    }

    public String getUsername() {
        return username;
    }

    public String getNickname() {
        return nickname;
    }

    public boolean isOnline() {
        return online;
    }

    public String getSignature() {
        return signature;
    }

    public String getAvatarPath() {
        return avatarPath;
    }
}
