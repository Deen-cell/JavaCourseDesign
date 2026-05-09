package server;

import javax.swing.SwingUtilities;

/**
 * 服务端程序入口。
 * 启动后会监听 23333 端口，等待客户端登录或注册。
 */
public class ServerMain {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                ServerFrame serverFrame = new ServerFrame(23333);
                serverFrame.setVisible(true);
            }
        });
    }
}
