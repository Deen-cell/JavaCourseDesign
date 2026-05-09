package server;

/**
 * 用户操作结果。
 * 用于表示登录或注册是否成功，以及返回提示信息。
 */
public class UserResult {

    private boolean success;
    private String message;
    private String nickname;

    public UserResult(boolean success, String message, String nickname) {
        this.success = success;
        this.message = message;
        this.nickname = nickname;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public String getNickname() {
        return nickname;
    }
}
