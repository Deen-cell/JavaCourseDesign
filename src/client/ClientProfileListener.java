package client;

/**
 * 用户资料保存结果回调。
 */
public interface ClientProfileListener {

    void onProfileUpdateResult(boolean success, String message);
}
