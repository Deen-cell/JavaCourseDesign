package ui;

import client.ClientNetwork;
import util.ModernUI;
import util.QRLoginHttpServer;
import util.QRTokenManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.io.IOException;

/**
 * 客户端登录界面。
 */
public class LoginFrame extends JFrame {

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JTextField serverIpField;
    private JTextField portField;
    private JButton loginButton;
    private JButton registerButton;

    public LoginFrame() {
        setTitle("校园微空间 LAN Assistant Plus - 登录");
        setSize(980, 620);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 560));
        initView();
    }

    private void initView() {
        LoginBackgroundPanel rootPanel = new LoginBackgroundPanel();
        rootPanel.setLayout(new BorderLayout());
        rootPanel.setBorder(BorderFactory.createEmptyBorder(34, 42, 34, 42));

        rootPanel.add(createBrandPanel(), BorderLayout.CENTER);
        rootPanel.add(createLoginCard(), BorderLayout.EAST);
        setContentPane(rootPanel);
    }

    private JPanel createBrandPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);

        JPanel contentPanel = new JPanel();
        contentPanel.setOpaque(false);
        contentPanel.setLayout(new javax.swing.BoxLayout(contentPanel, javax.swing.BoxLayout.Y_AXIS));

        JLabel logoLabel = new JLabel("校园微空间");
        logoLabel.setFont(ModernUI.font(Font.BOLD, 40));
        logoLabel.setForeground(ModernUI.PRIMARY);
        logoLabel.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subLabel = new JLabel("校园局域网协作平台");
        subLabel.setFont(ModernUI.font(Font.PLAIN, 20));
        subLabel.setForeground(new Color(83, 105, 132));
        subLabel.setAlignmentX(LEFT_ALIGNMENT);

        contentPanel.add(createMiniBrand());
        contentPanel.add(javax.swing.Box.createVerticalStrut(80));
        contentPanel.add(logoLabel);
        contentPanel.add(javax.swing.Box.createVerticalStrut(12));
        contentPanel.add(subLabel);
        contentPanel.add(javax.swing.Box.createVerticalStrut(34));
        contentPanel.add(createFeatureLine("安全可靠", "局域网环境，数据安全可控"));
        contentPanel.add(javax.swing.Box.createVerticalStrut(18));
        contentPanel.add(createFeatureLine("高效沟通", "即时消息，文件传输更便捷"));
        contentPanel.add(javax.swing.Box.createVerticalStrut(18));
        contentPanel.add(createFeatureLine("协作共享", "聊天、白板、相册一站完成"));

        panel.add(contentPanel);
        return panel;
    }

    private JPanel createMiniBrand() {
        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setOpaque(false);
        panel.setAlignmentX(LEFT_ALIGNMENT);

        ModernUI.RoundedPanel iconPanel = new ModernUI.RoundedPanel(18, ModernUI.PRIMARY);
        iconPanel.setPreferredSize(new Dimension(46, 46));
        iconPanel.setLayout(new BorderLayout());
        JLabel iconLabel = new JLabel("微");
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setForeground(Color.WHITE);
        iconLabel.setFont(ModernUI.font(Font.BOLD, 18));
        iconPanel.add(iconLabel);

        JLabel textLabel = new JLabel("<html><b>校园微空间</b><br><span style='font-size:9px'>LAN Assistant Plus</span></html>");
        textLabel.setFont(ModernUI.font(Font.PLAIN, 14));
        textLabel.setForeground(new Color(22, 70, 128));

        panel.add(iconPanel, BorderLayout.WEST);
        panel.add(textLabel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createFeatureLine(String title, String text) {
        JPanel panel = new JPanel(new BorderLayout(14, 0));
        panel.setOpaque(false);
        panel.setAlignmentX(LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(360, 56));

        ModernUI.RoundedPanel iconPanel = new ModernUI.RoundedPanel(24, new Color(222, 239, 255));
        iconPanel.setPreferredSize(new Dimension(46, 46));
        iconPanel.setLayout(new BorderLayout());
        JLabel iconLabel = new JLabel("✓");
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setFont(ModernUI.font(Font.BOLD, 18));
        iconLabel.setForeground(ModernUI.PRIMARY);
        iconPanel.add(iconLabel);

        JLabel textLabel = new JLabel("<html><b>" + title + "</b><br><span style='color:#64748b'>" + text + "</span></html>");
        textLabel.setFont(ModernUI.font(Font.PLAIN, 14));
        textLabel.setForeground(ModernUI.TEXT);

        panel.add(iconPanel, BorderLayout.WEST);
        panel.add(textLabel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createLoginCard() {
        ModernUI.RoundedPanel cardPanel = new ModernUI.RoundedPanel(22, Color.WHITE);
        cardPanel.setPreferredSize(new Dimension(390, 480));
        cardPanel.setLayout(new GridBagLayout());
        cardPanel.setBorder(BorderFactory.createEmptyBorder(28, 34, 28, 34));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 18, 0);

        JLabel titleLabel = new JLabel("用户登录");
        titleLabel.setFont(ModernUI.font(Font.BOLD, 26));
        titleLabel.setForeground(ModernUI.TEXT);
        c.gridy = 0;
        cardPanel.add(titleLabel, c);

        usernameField = createInput("用户名");
        c.gridy = 1;
        cardPanel.add(usernameField, c);

        passwordField = new JPasswordField();
        ModernUI.styleTextField(passwordField);
        passwordField.setToolTipText("密码");
        c.gridy = 2;
        cardPanel.add(passwordField, c);

        serverIpField = createInput("服务器 IP，例如 192.168.1.105");
        serverIpField.setText("127.0.0.1");
        c.gridy = 3;
        cardPanel.add(serverIpField, c);

        portField = createInput("端口，例如 23333");
        portField.setText("23333");
        c.gridy = 4;
        cardPanel.add(portField, c);

        loginButton = new ModernUI.RoundedButton("登录", ModernUI.PRIMARY, Color.WHITE);
        loginButton.setPreferredSize(new Dimension(0, 46));
        loginButton.addActionListener(e -> loginAndConnect());
        c.gridy = 5;
        c.insets = new Insets(6, 0, 12, 0);
        cardPanel.add(loginButton, c);

        registerButton = new ModernUI.RoundedButton("注册新账号", Color.WHITE, ModernUI.PRIMARY);
        registerButton.setPreferredSize(new Dimension(0, 44));
        registerButton.setBorder(BorderFactory.createLineBorder(new Color(178, 211, 255)));
        registerButton.addActionListener(e -> registerUser());
        c.gridy = 6;
        c.insets = new Insets(0, 0, 22, 0);
        cardPanel.add(registerButton, c);

        JLabel tipLabel = new JLabel("<html>测试账号：Tom / 123456，Lucy / 123456<br>Jack / 123456，Admin / 123456</html>");
        tipLabel.setFont(ModernUI.font(Font.PLAIN, 13));
        tipLabel.setForeground(new Color(83, 105, 132));
        c.gridy = 7;
        c.insets = new Insets(0, 0, 0, 0);
        cardPanel.add(tipLabel, c);

        return cardPanel;
    }

    private JTextField createInput(String tip) {
        JTextField textField = new JTextField();
        textField.setToolTipText(tip);
        textField.setPreferredSize(new Dimension(0, 44));
        ModernUI.styleTextField(textField);
        return textField;
    }

    private void loginAndConnect() {
        final LoginInput input = readLoginInput();
        if (input == null) {
            return;
        }

        setButtonsEnabled(false);
        loginButton.setText("登录中...");

        Thread connectThread = new Thread(new Runnable() {
            @Override
            public void run() {
                final ClientNetwork clientNetwork = new ClientNetwork();
                try {
                    clientNetwork.login(input.serverIp, input.port, input.username, input.password);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            showQRAndOpenMainFrame(clientNetwork);
                        }
                    });
                } catch (final IOException e) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            setButtonsEnabled(true);
                            loginButton.setText("登录");
                            JOptionPane.showMessageDialog(LoginFrame.this, "登录失败：" + e.getMessage());
                        }
                    });
                }
            }
        });
        connectThread.start();
    }

    private void showQRAndOpenMainFrame(ClientNetwork clientNetwork) {
        String token = QRTokenManager.createToken();
        String loginUrl;
        try {
            QRLoginHttpServer.startIfNeeded();
            loginUrl = QRLoginHttpServer.buildLoginUrl(token);
        } catch (IOException e) {
            clientNetwork.close();
            setButtonsEnabled(true);
            loginButton.setText("登录");
            JOptionPane.showMessageDialog(this, "启动二维码验证服务失败：" + e.getMessage());
            return;
        }

        QRVerifyDialog qrVerifyDialog = new QRVerifyDialog(this, token, loginUrl);
        qrVerifyDialog.setVisible(true);

        if (qrVerifyDialog.isVerified()) {
            openMainFrame(clientNetwork);
            return;
        }

        clientNetwork.close();
        setButtonsEnabled(true);
        loginButton.setText("登录");
    }

    private void registerUser() {
        final LoginInput input = readLoginInput();
        if (input == null) {
            return;
        }

        final String nickname = JOptionPane.showInputDialog(this, "请输入昵称：", input.username);
        if (nickname == null) {
            return;
        }
        if (nickname.trim().length() == 0) {
            JOptionPane.showMessageDialog(this, "昵称不能为空。");
            return;
        }

        setButtonsEnabled(false);
        registerButton.setText("注册中...");

        Thread registerThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    ClientNetwork.register(input.serverIp, input.port, input.username, input.password, nickname.trim());
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            setButtonsEnabled(true);
                            registerButton.setText("注册新账号");
                            JOptionPane.showMessageDialog(LoginFrame.this, "注册成功，请登录。");
                        }
                    });
                } catch (final IOException e) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            setButtonsEnabled(true);
                            registerButton.setText("注册新账号");
                            JOptionPane.showMessageDialog(LoginFrame.this, "注册失败：" + e.getMessage());
                        }
                    });
                }
            }
        });
        registerThread.start();
    }

    private LoginInput readLoginInput() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();
        String serverIp = serverIpField.getText().trim();
        String portText = portField.getText().trim();

        if (username.length() == 0) {
            JOptionPane.showMessageDialog(this, "请输入用户名。");
            return null;
        }
        if (password.length() == 0) {
            JOptionPane.showMessageDialog(this, "请输入密码。");
            return null;
        }
        if (serverIp.length() == 0 || portText.length() == 0) {
            JOptionPane.showMessageDialog(this, "请输入服务器 IP 和端口。");
            return null;
        }

        int port;
        try {
            port = Integer.parseInt(portText);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "端口号必须是数字。");
            return null;
        }

        if (username.indexOf('|') >= 0 || password.indexOf('|') >= 0) {
            JOptionPane.showMessageDialog(this, "用户名和密码不能包含 | 符号。");
            return null;
        }

        return new LoginInput(username, password, serverIp, port);
    }

    private void setButtonsEnabled(boolean enabled) {
        loginButton.setEnabled(enabled);
        registerButton.setEnabled(enabled);
    }

    private void openMainFrame(ClientNetwork clientNetwork) {
        MainFrame mainFrame = new MainFrame(clientNetwork);
        mainFrame.setVisible(true);
        dispose();
    }

    private static class LoginInput {
        private String username;
        private String password;
        private String serverIp;
        private int port;

        public LoginInput(String username, String password, String serverIp, int port) {
            this.username = username;
            this.password = password;
            this.serverIp = serverIp;
            this.port = port;
        }
    }

    private static class LoginBackgroundPanel extends JPanel {
        public LoginBackgroundPanel() {
            setBackground(ModernUI.PAGE_BACKGROUND);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(223, 238, 255));
            int baseY = getHeight() - 130;
            g2.fillOval(-100, baseY, getWidth() + 240, 260);
            g2.setColor(new Color(201, 224, 250));
            g2.fillOval(-160, baseY + 70, getWidth() + 320, 240);
            g2.dispose();
        }
    }
}
