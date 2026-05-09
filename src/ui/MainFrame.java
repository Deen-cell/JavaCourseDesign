package ui;

import client.ClientMessageListener;
import client.ClientNetwork;
import model.ChatMessage;
import model.UserInfo;
import util.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 客户端主界面。
 * 使用左侧导航、中间功能区和右侧在线状态栏的三栏布局。
 */
public class MainFrame extends JFrame implements ClientMessageListener {

    private static final String CHAT_PANEL = "聊天";
    private static final String FILE_PANEL = "文件";
    private static final String WHITEBOARD_PANEL = "白板";
    private static final String ALBUM_PANEL = "相册";
    private static final String SETTING_PANEL = "设置";
    private static final String ADMIN_PANEL = "管理员";

    private CardLayout cardLayout;
    private JPanel contentPanel;
    private JPanel onlineUserPanel;
    private JLabel onlineCountLabel;
    private JLabel connectionStateLabel;
    private Map<String, NavButton> navButtonMap;
    private ClientNetwork clientNetwork;
    private List<UserInfo> onlineUserList;

    public MainFrame() {
        this(null);
    }

    public MainFrame(ClientNetwork clientNetwork) {
        this.clientNetwork = clientNetwork;
        this.onlineUserList = new ArrayList<UserInfo>();

        setTitle("校园微空间 LAN Assistant Plus");
        setSize(1280, 760);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1060, 640));

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeNetwork();
            }
        });

        if (clientNetwork != null) {
            clientNetwork.addMessageListener(this);
        }
        initView();
    }

    private void initView() {
        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(ThemeManager.getBackgroundColor());

        contentPanel = createContentPanel();

        rootPanel.add(createNavigationPanel(), BorderLayout.WEST);
        rootPanel.add(createCenterShell(), BorderLayout.CENTER);
        rootPanel.add(createRightPanel(), BorderLayout.EAST);

        setContentPane(rootPanel);
        showPanel(CHAT_PANEL);
    }

    private JPanel createNavigationPanel() {
        LeftNavigationPanel navigationPanel = new LeftNavigationPanel();
        navigationPanel.setPreferredSize(new Dimension(210, 0));
        navigationPanel.setLayout(new BorderLayout(0, 24));
        navigationPanel.setBorder(BorderFactory.createEmptyBorder(34, 18, 24, 18));

        JPanel brandPanel = new JPanel(new BorderLayout(12, 0));
        brandPanel.setOpaque(false);

        JLabel logoLabel = new JLabel("微");
        logoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        logoLabel.setForeground(Color.WHITE);
        logoLabel.setFont(new Font("微软雅黑", Font.BOLD, 18));
        logoLabel.setOpaque(false);
        logoLabel.setPreferredSize(new Dimension(48, 48));

        RoundedPanel logoPanel = new RoundedPanel(18, ThemeManager.getButtonColor());
        logoPanel.setLayout(new BorderLayout());
        logoPanel.add(logoLabel, BorderLayout.CENTER);

        JLabel titleLabel = new JLabel("<html><b>校园微空间</b><br><span style='font-size:9px'>LAN Assistant Plus</span></html>");
        titleLabel.setFont(new Font("微软雅黑", Font.PLAIN, 15));
        titleLabel.setForeground(new Color(22, 70, 128));

        brandPanel.add(logoPanel, BorderLayout.WEST);
        brandPanel.add(titleLabel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel();
        buttonPanel.setOpaque(false);
        buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.Y_AXIS));

        navButtonMap = new LinkedHashMap<String, NavButton>();
        addNavigationButton(buttonPanel, CHAT_PANEL);
        addNavigationButton(buttonPanel, FILE_PANEL);
        addNavigationButton(buttonPanel, WHITEBOARD_PANEL);
        addNavigationButton(buttonPanel, ALBUM_PANEL);
        addNavigationButton(buttonPanel, SETTING_PANEL);
        if (isAdminUser()) {
            addNavigationButton(buttonPanel, ADMIN_PANEL);
        }

        navigationPanel.add(brandPanel, BorderLayout.NORTH);
        navigationPanel.add(buttonPanel, BorderLayout.CENTER);
        navigationPanel.add(createVersionLabel(), BorderLayout.SOUTH);
        return navigationPanel;
    }

    private JLabel createVersionLabel() {
        JLabel label = new JLabel("<html>版本 1.0.0<br>2026 LAN Assistant Plus</html>");
        label.setFont(new Font("微软雅黑", Font.PLAIN, 11));
        label.setForeground(new Color(104, 132, 164));
        return label;
    }

    private void addNavigationButton(JPanel parent, final String panelName) {
        NavButton button = new NavButton(getNavText(panelName));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(174, 58));
        button.setPreferredSize(new Dimension(174, 58));
        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showPanel(panelName);
            }
        });

        navButtonMap.put(panelName, button);
        parent.add(button);
        parent.add(Box.createVerticalStrut(12));
    }

    private String getNavText(String panelName) {
        if (CHAT_PANEL.equals(panelName)) {
            return "  聊天";
        }
        if (FILE_PANEL.equals(panelName)) {
            return "  文件";
        }
        if (WHITEBOARD_PANEL.equals(panelName)) {
            return "  白板";
        }
        if (ALBUM_PANEL.equals(panelName)) {
            return "  相册";
        }
        if (SETTING_PANEL.equals(panelName)) {
            return "  设置";
        }
        return "  管理员";
    }

    private JPanel createCenterShell() {
        JPanel shellPanel = new JPanel(new BorderLayout());
        shellPanel.setOpaque(false);
        shellPanel.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));

        RoundedPanel contentCard = new RoundedPanel(18, Color.WHITE);
        contentCard.setLayout(new BorderLayout());
        contentCard.add(contentPanel, BorderLayout.CENTER);

        shellPanel.add(contentCard, BorderLayout.CENTER);
        return shellPanel;
    }

    private JPanel createContentPanel() {
        cardLayout = new CardLayout();

        JPanel panel = new JPanel(cardLayout);
        panel.setOpaque(false);

        if (clientNetwork != null && clientNetwork.isConnected()) {
            panel.add(new ChatPanel(clientNetwork), CHAT_PANEL);
        } else {
            panel.add(createFeatureCard("聊天", "请先登录并连接服务端。"), CHAT_PANEL);
        }

        if (clientNetwork != null && clientNetwork.isConnected()) {
            panel.add(new FilePanel(clientNetwork), FILE_PANEL);
        } else {
            panel.add(createFeatureCard("文件", "请先登录并连接服务端。"), FILE_PANEL);
        }

        panel.add(new WhiteboardPanel(), WHITEBOARD_PANEL);

        if (clientNetwork != null && clientNetwork.isConnected()) {
            panel.add(new AlbumPanel(clientNetwork), ALBUM_PANEL);
        } else {
            panel.add(createFeatureCard("相册", "请先登录并连接服务端。"), ALBUM_PANEL);
        }

        if (clientNetwork != null && clientNetwork.isConnected()) {
            panel.add(new SettingsPanel(clientNetwork), SETTING_PANEL);
        } else {
            panel.add(createFeatureCard("设置", getSettingDescription()), SETTING_PANEL);
        }

        if (isAdminUser()) {
            panel.add(new AdminPanel(clientNetwork), ADMIN_PANEL);
        }

        return panel;
    }

    private JPanel createRightPanel() {
        JPanel rightPanel = new JPanel();
        rightPanel.setPreferredSize(new Dimension(200, 0));
        rightPanel.setBackground(Color.WHITE);
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));
        rightPanel.setBorder(BorderFactory.createEmptyBorder(58, 18, 22, 18));

        onlineCountLabel = createSectionTitle("在线用户 (0)");
        rightPanel.add(onlineCountLabel);
        rightPanel.add(Box.createVerticalStrut(14));

        onlineUserPanel = new JPanel();
        onlineUserPanel.setOpaque(false);
        onlineUserPanel.setLayout(new BoxLayout(onlineUserPanel, BoxLayout.Y_AXIS));

        JScrollPane onlineScrollPane = new JScrollPane(onlineUserPanel);
        onlineScrollPane.setBorder(BorderFactory.createEmptyBorder());
        onlineScrollPane.setOpaque(false);
        onlineScrollPane.getViewport().setOpaque(false);
        onlineScrollPane.setPreferredSize(new Dimension(160, 250));
        onlineScrollPane.setMaximumSize(new Dimension(180, 280));
        rightPanel.add(onlineScrollPane);

        rightPanel.add(Box.createVerticalStrut(20));
        rightPanel.add(createDivider());
        rightPanel.add(Box.createVerticalStrut(20));
        rightPanel.add(createConnectionInfoPanel());
        rightPanel.add(Box.createVerticalGlue());
        rightPanel.add(createSafeCard());

        refreshRightPanel();
        return rightPanel;
    }

    private JLabel createSectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("微软雅黑", Font.BOLD, 15));
        label.setForeground(new Color(68, 86, 110));
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private JPanel createDivider() {
        JPanel divider = new JPanel();
        divider.setBackground(new Color(225, 234, 244));
        divider.setMaximumSize(new Dimension(164, 1));
        return divider;
    }

    private JPanel createConnectionInfoPanel() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setAlignmentX(LEFT_ALIGNMENT);

        JLabel titleLabel = createSectionTitle("连接信息");
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(14));
        panel.add(createInfoLine("局域网连接", ""));
        panel.add(Box.createVerticalStrut(14));
        panel.add(createInfoLine("IP 地址", getServerIpText()));
        panel.add(Box.createVerticalStrut(12));
        panel.add(createInfoLine("端口", getServerPortText()));
        panel.add(Box.createVerticalStrut(12));

        connectionStateLabel = createInfoLine("传输状态", clientNetwork != null && clientNetwork.isConnected() ? "良好" : "未连接");
        panel.add(connectionStateLabel);
        return panel;
    }

    private JLabel createInfoLine(String title, String value) {
        String text = value.length() == 0 ? title : "<html><span style='color:#708099'>" + title + "</span><br><b>" + value + "</b></html>";
        JLabel label = new JLabel(text);
        label.setFont(new Font("微软雅黑", Font.PLAIN, 13));
        label.setForeground(new Color(35, 52, 73));
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private JPanel createSafeCard() {
        RoundedPanel card = new RoundedPanel(16, new Color(232, 250, 246));
        card.setLayout(new BorderLayout(10, 0));
        card.setMaximumSize(new Dimension(164, 58));
        card.setPreferredSize(new Dimension(164, 58));
        card.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel iconLabel = new JLabel("盾");
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setForeground(new Color(16, 161, 120));
        iconLabel.setFont(new Font("微软雅黑", Font.BOLD, 16));

        JLabel textLabel = new JLabel("<html><b>安全连接</b><br>数据已加密传输</html>");
        textLabel.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        textLabel.setForeground(new Color(25, 116, 96));

        card.add(iconLabel, BorderLayout.WEST);
        card.add(textLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel createFeatureCard(String title, String description) {
        JPanel outerPanel = new JPanel(new GridLayout(1, 1));
        outerPanel.setOpaque(false);
        outerPanel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        RoundedPanel cardPanel = new RoundedPanel(18, Color.WHITE);
        cardPanel.setLayout(new BorderLayout(0, 12));
        cardPanel.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 26));
        titleLabel.setForeground(new Color(22, 36, 56));

        JLabel descriptionLabel = new JLabel(description);
        descriptionLabel.setFont(new Font("微软雅黑", Font.PLAIN, 16));
        descriptionLabel.setForeground(new Color(104, 132, 164));

        cardPanel.add(titleLabel, BorderLayout.NORTH);
        cardPanel.add(descriptionLabel, BorderLayout.CENTER);
        outerPanel.add(cardPanel);
        return outerPanel;
    }

    private void showPanel(String panelName) {
        cardLayout.show(contentPanel, panelName);

        for (Map.Entry<String, NavButton> entry : navButtonMap.entrySet()) {
            entry.getValue().setSelectedStyle(entry.getKey().equals(panelName));
        }
    }

    private void refreshRightPanel() {
        if (onlineUserPanel == null) {
            return;
        }

        onlineUserPanel.removeAll();
        int onlineCount = 0;
        for (int i = 0; i < onlineUserList.size(); i++) {
            UserInfo userInfo = onlineUserList.get(i);
            if (userInfo.isOnline()) {
                onlineCount++;
                onlineUserPanel.add(createOnlineUserRow(userInfo));
                onlineUserPanel.add(Box.createVerticalStrut(10));
            }
        }

        if (onlineCount == 0) {
            JLabel emptyLabel = new JLabel("暂无在线用户");
            emptyLabel.setFont(new Font("微软雅黑", Font.PLAIN, 13));
            emptyLabel.setForeground(new Color(140, 154, 174));
            onlineUserPanel.add(emptyLabel);
        }

        onlineCountLabel.setText("在线用户 (" + onlineCount + ")");
        if (connectionStateLabel != null) {
            connectionStateLabel.setText("<html><span style='color:#708099'>传输状态</span><br><b>"
                    + (clientNetwork != null && clientNetwork.isConnected() ? "良好" : "未连接") + "</b></html>");
        }
        onlineUserPanel.revalidate();
        onlineUserPanel.repaint();
    }

    private JPanel createOnlineUserRow(UserInfo userInfo) {
        JPanel rowPanel = new JPanel(new BorderLayout(10, 0));
        rowPanel.setOpaque(false);
        rowPanel.setMaximumSize(new Dimension(164, 40));

        AvatarLabel avatarLabel = new AvatarLabel(userInfo.getNickname());
        avatarLabel.setPreferredSize(new Dimension(34, 34));

        JLabel nameLabel = new JLabel(userInfo.getNickname());
        nameLabel.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        nameLabel.setForeground(new Color(28, 42, 62));

        JLabel dotLabel = new JLabel("●");
        dotLabel.setForeground(new Color(35, 185, 118));
        dotLabel.setFont(new Font("微软雅黑", Font.BOLD, 12));

        rowPanel.add(avatarLabel, BorderLayout.WEST);
        rowPanel.add(nameLabel, BorderLayout.CENTER);
        rowPanel.add(dotLabel, BorderLayout.EAST);
        return rowPanel;
    }

    private String getSettingDescription() {
        if (clientNetwork != null && clientNetwork.isConnected()) {
            return "当前用户：" + clientNetwork.getNickname();
        }
        return "头像、昵称、签名和主题切换将在登录后可用。";
    }

    private String getServerIpText() {
        if (clientNetwork == null || clientNetwork.getServerIp() == null) {
            return "--";
        }
        return clientNetwork.getServerIp();
    }

    private String getServerPortText() {
        if (clientNetwork == null || clientNetwork.getServerPort() == 0) {
            return "--";
        }
        return String.valueOf(clientNetwork.getServerPort());
    }

    private boolean isAdminUser() {
        return clientNetwork != null && "admin".equals(clientNetwork.getUsername());
    }

    private void closeNetwork() {
        if (clientNetwork != null) {
            clientNetwork.close();
        }
    }

    @Override
    public void onUserList(final List<UserInfo> userList) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                onlineUserList = new ArrayList<UserInfo>(userList);
                refreshRightPanel();
            }
        });
    }

    @Override
    public void onChatMessage(ChatMessage message) {
    }

    @Override
    public void onDisconnected() {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                refreshRightPanel();
            }
        });
    }

    private static class LeftNavigationPanel extends JPanel {
        public LeftNavigationPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(239, 248, 255));
            g2.fillRect(0, 0, getWidth(), getHeight());

            g2.setColor(new Color(214, 235, 255));
            int baseY = getHeight() - 120;
            int[] xPoints = new int[]{0, getWidth() / 4, getWidth() / 2, getWidth(), getWidth(), 0};
            int[] yPoints = new int[]{baseY, baseY - 18, baseY + 8, baseY - 28, getHeight(), getHeight()};
            g2.fillPolygon(xPoints, yPoints, xPoints.length);

            g2.setColor(new Color(192, 222, 250));
            int[] yPoints2 = new int[]{baseY + 50, baseY + 18, baseY + 38, baseY + 8, getHeight(), getHeight()};
            g2.fillPolygon(xPoints, yPoints2, xPoints.length);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedPanel extends JPanel {
        private int arc;
        private Color backgroundColor;

        public RoundedPanel(int arc, Color backgroundColor) {
            this.arc = arc;
            this.backgroundColor = backgroundColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(backgroundColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class NavButton extends JButton {
        private boolean selectedStyle;

        public NavButton(String text) {
            super(text);
            setFont(new Font("微软雅黑", Font.BOLD, 16));
            setForeground(new Color(28, 42, 62));
            setHorizontalAlignment(SwingConstants.LEFT);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 12));
        }

        public void setSelectedStyle(boolean selectedStyle) {
            this.selectedStyle = selectedStyle;
            setForeground(selectedStyle ? Color.WHITE : new Color(28, 42, 62));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selectedStyle) {
                g2.setColor(ThemeManager.getButtonColor());
            } else {
                g2.setColor(new Color(0, 0, 0, 0));
            }
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class AvatarLabel extends JLabel {
        private String text;

        public AvatarLabel(String name) {
            this.text = name != null && name.length() > 0 ? name.substring(0, 1).toUpperCase() : "U";
            setHorizontalAlignment(SwingConstants.CENTER);
            setForeground(Color.WHITE);
            setFont(new Font("微软雅黑", Font.BOLD, 13));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(82, 158, 222));
            g2.fillOval(1, 1, getWidth() - 2, getHeight() - 2);
            g2.dispose();
            setText(text);
            super.paintComponent(g);
        }
    }
}
