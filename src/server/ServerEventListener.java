package server;

/**
 * 服务端状态变化监听器。
 * ServerFrame 通过这个接口接收在线人数和日志变化。
 */
public interface ServerEventListener {

    void onServerChanged();

    void onNewLog(String logLine);
}
