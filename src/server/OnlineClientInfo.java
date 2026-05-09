package server;

/**
 * 服务端控制台中显示的在线客户端信息。
 */
public class OnlineClientInfo {

    private String username;
    private String ipAddress;
    private String loginTime;
    private String status;

    public OnlineClientInfo(String username, String ipAddress, String loginTime, String status) {
        this.username = username;
        this.ipAddress = ipAddress;
        this.loginTime = loginTime;
        this.status = status;
    }

    public String getUsername() {
        return username;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getLoginTime() {
        return loginTime;
    }

    public String getStatus() {
        return status;
    }
}
