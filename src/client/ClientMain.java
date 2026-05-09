package client;

import ui.LoginFrame;

import javax.swing.SwingUtilities;

/**
 * 客户端程序入口。
 * 目前只启动登录界面，后续再加入网络通信功能。
 */
public class ClientMain {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                LoginFrame loginFrame = new LoginFrame();
                loginFrame.setVisible(true);
            }
        });
    }
}
