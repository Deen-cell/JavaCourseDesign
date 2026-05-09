package model;

/**
 * 用户资料。
 */
public class UserProfile {

    private String username;
    private String nickname;
    private String signature;
    private String avatarBase64;
    private String avatarPath;

    public UserProfile(String username, String nickname, String signature, String avatarBase64, String avatarPath) {
        this.username = username;
        this.nickname = nickname;
        this.signature = signature;
        this.avatarBase64 = avatarBase64;
        this.avatarPath = avatarPath;
    }

    public String getUsername() {
        return username;
    }

    public String getNickname() {
        return nickname;
    }

    public String getSignature() {
        return signature;
    }

    public String getAvatarBase64() {
        return avatarBase64;
    }

    public String getAvatarPath() {
        return avatarPath;
    }
}
