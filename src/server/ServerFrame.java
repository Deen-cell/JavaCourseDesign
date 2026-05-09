package server;

import util.ModernUI;
import util.ThemeManager;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.List;

/**
 * 服务端可视化控制台。
 * 可以启动、停止、重启服务器，并查看在线用户和实时系统日志。
 */
public class ServerFrame extends JFrame implements ServerEventListener {

    private int port;
    private ChatServer chatServer;
    private Thread serverThread;
    private JLabel statusLabel;
    private JLabel portLabel;
    private JLabel onlineCountLabel;
    private JTable onlineTable;
    private DefaultTableModel onlineTableModel;
    private JTextArea logTextArea;
    private Timer refreshTimer;

    public ServerFrame(int port) {
        this.port = port;

        setTitle("LAN Assistant Plus 服务端控制台");
        setSize(1180, 720);
        setMinimumSize(new Dimension(980, 620));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stopServer();
            }
        });

        createServer();
        initView();
        startRefreshTimer();
        startServer();
    }

    private void createServer() {
        try {
            chatServer = new ChatServer(port);
            chatServer.setEventListener(this);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "创建服务端失败：" + e.getMessage());
        }
    }

    private void initView() {
        JPanel rootPanel = new JPanel(new BorderLayout(18, 18));
        rootPanel.setBackground(ModernUI.PAGE_BACKGROUND);
        rootPanel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        rootPanel.add(createTopPanel(), BorderLayout.NORTH);
        rootPanel.add(createCenterPanel(), BorderLayout.CENTER);
        rootPanel.add(createLogPanel(), BorderLayout.SOUTH);

        add(rootPanel);
        refreshView();
    }

    private JPanel createTopPanel() {
        JPanel topPanel = new JPanel(new BorderLayout(12, 12));
        topPanel.setOpaque(false);

        JLabel titleLabel = new JLabel("服务端控制台");
        titleLabel.setFont(ModernUI.font(Font.BOLD, 26));
        titleLabel.setForeground(ModernUI.TEXT);

        JPanel statusPanel = new JPanel(new GridLayout(1, 3, 12, 0));
        statusPanel.setOpaque(false);

        statusLabel = createInfoLabel("服务器状态：未启动");
        portLabel = createInfoLabel("监听端口：" + port);
        onlineCountLabel = createInfoLabel("在线人数：0");

        statusPanel.add(createCard(statusLabel));
        statusPanel.add(createCard(portLabel));
        statusPanel.add(createCard(onlineCountLabel));

        topPanel.add(titleLabel, BorderLayout.NORTH);
        topPanel.add(statusPanel, BorderLayout.CENTER);
        topPanel.add(createButtonPanel(), BorderLayout.SOUTH);
        return topPanel;
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttonPanel.setOpaque(false);

        JButton startButton = createButton("启动服务器");
        startButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                startServer();
            }
        });

        JButton stopButton = createButton("停止服务器");
        stopButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                stopServer();
            }
        });

        JButton restartButton = createButton("重启服务器");
        restartButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                restartServer();
            }
        });

        JButton clearLogButton = createButton("清空日志");
        clearLogButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clearLog();
            }
        });

        buttonPanel.add(startButton);
        buttonPanel.add(stopButton);
        buttonPanel.add(restartButton);
        buttonPanel.add(clearLogButton);
        return buttonPanel;
    }

    private JPanel createCenterPanel() {
        RoundedPanel panel = new RoundedPanel(18, Color.WHITE);
        panel.setLayout(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JLabel titleLabel = new JLabel("在线用户列表");
        titleLabel.setFont(ModernUI.font(Font.BOLD, 18));
        titleLabel.setForeground(ModernUI.TEXT);

        onlineTableModel = new DefaultTableModel(new String[]{"用户名", "IP 地址", "登录时间", "状态", "操作"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 4;
            }
        };

        onlineTable = new JTable(onlineTableModel);
        ModernUI.styleTable(onlineTable);
        onlineTable.getColumn("操作").setCellRenderer(new KickButtonRenderer());
        onlineTable.getColumn("操作").setCellEditor(new KickButtonEditor());

        JScrollPane scrollPane = new JScrollPane(onlineTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(ModernUI.BORDER));

        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createLogPanel() {
        RoundedPanel panel = new RoundedPanel(18, Color.WHITE);
        panel.setLayout(new BorderLayout(0, 10));
        panel.setPreferredSize(new Dimension(0, 210));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JLabel titleLabel = new JLabel("实时日志");
        titleLabel.setFont(ModernUI.font(Font.BOLD, 18));
        titleLabel.setForeground(ModernUI.TEXT);

        logTextArea = new JTextArea();
        logTextArea.setEditable(false);
        logTextArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        logTextArea.setLineWrap(true);
        logTextArea.setWrapStyleWord(true);
        logTextArea.setBackground(Color.WHITE);
        logTextArea.setForeground(new Color(40, 50, 60));

        JScrollPane scrollPane = new JScrollPane(logTextArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(ModernUI.BORDER));

        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JLabel createInfoLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(ModernUI.font(Font.BOLD, 15));
        label.setForeground(ModernUI.TEXT);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    private JPanel createCard(JLabel label) {
        RoundedPanel cardPanel = new RoundedPanel(18, Color.WHITE);
        cardPanel.setLayout(new BorderLayout());
        cardPanel.setPreferredSize(new Dimension(0, 64));
        cardPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        cardPanel.add(label, BorderLayout.CENTER);
        return cardPanel;
    }

    private JButton createButton(String text) {
        return new RoundedButton(text);
    }

    private void startServer() {
        if (chatServer == null) {
            createServer();
        }
        if (chatServer == null || chatServer.isRunning()) {
            refreshView();
            return;
        }

        serverThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    chatServer.start();
                } catch (final IOException e) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            appendLogLine("启动服务器失败：" + e.getMessage());
                            JOptionPane.showMessageDialog(ServerFrame.this, "启动服务器失败：" + e.getMessage());
                            refreshView();
                        }
                    });
                }
            }
        });
        serverThread.start();
    }

    private void stopServer() {
        if (chatServer != null) {
            chatServer.stopServer();
        }
        refreshView();
    }

    private void restartServer() {
        stopServer();
        Thread restartThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(600);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        startServer();
                    }
                });
            }
        });
        restartThread.start();
    }

    private void clearLog() {
        if (chatServer != null) {
            chatServer.clearSystemLog();
            logTextArea.setText("");
            refreshView();
        }
    }

    private void startRefreshTimer() {
        refreshTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshView();
            }
        });
        refreshTimer.start();
    }

    private void refreshView() {
        if (chatServer == null) {
            statusLabel.setText("服务器状态：创建失败");
            portLabel.setText("监听端口：" + port);
            onlineCountLabel.setText("在线人数：0");
            onlineTableModel.setRowCount(0);
            return;
        }

        statusLabel.setText(chatServer.isRunning() ? "服务器状态：运行中" : "服务器状态：已停止");
        portLabel.setText("监听端口：" + chatServer.getPort());
        onlineCountLabel.setText("在线人数：" + chatServer.getOnlineCount());
        refreshOnlineTable();
    }

    private void refreshOnlineTable() {
        if (onlineTableModel == null || chatServer == null) {
            return;
        }

        onlineTableModel.setRowCount(0);
        List<OnlineClientInfo> infoList = chatServer.getOnlineClientInfoList();
        for (int i = 0; i < infoList.size(); i++) {
            OnlineClientInfo info = infoList.get(i);
            onlineTableModel.addRow(new Object[]{
                    info.getUsername(),
                    info.getIpAddress(),
                    info.getLoginTime(),
                    info.getStatus(),
                    "强制下线"
            });
        }
    }

    private void kickUserAtRow(int row) {
        if (chatServer == null || row < 0 || row >= onlineTableModel.getRowCount()) {
            return;
        }

        String username = String.valueOf(onlineTableModel.getValueAt(row, 0));
        if ("admin".equals(username)) {
            JOptionPane.showMessageDialog(this, "不能强制管理员自己下线");
            return;
        }

        String result = chatServer.kickUser("服务端控制台", username);
        JOptionPane.showMessageDialog(this, result.replace("OK|", "").replace("FAIL|", ""));
        refreshView();
    }

    private void appendLogLine(String text) {
        logTextArea.append(text + "\n");
        logTextArea.setCaretPosition(logTextArea.getDocument().getLength());
    }

    @Override
    public void onServerChanged() {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                refreshView();
            }
        });
    }

    @Override
    public void onNewLog(final String logLine) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                appendLogLine(logLine);
            }
        });
    }

    private class KickButtonRenderer extends JButton implements TableCellRenderer {
        public KickButtonRenderer() {
            setText("强制下线");
            setForeground(Color.WHITE);
            setBackground(ThemeManager.getButtonColor());
            setFocusPainted(false);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            return this;
        }
    }

    private class KickButtonEditor extends AbstractCellEditor implements TableCellEditor {
        private JButton button;
        private int row;

        public KickButtonEditor() {
            button = new JButton("强制下线");
            button.setForeground(Color.WHITE);
            button.setBackground(ThemeManager.getButtonColor());
            button.setFocusPainted(false);
            button.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    fireEditingStopped();
                    kickUserAtRow(row);
                }
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected,
                                                     int row, int column) {
            this.row = row;
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            return "强制下线";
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

    private static class RoundedButton extends JButton {
        public RoundedButton(String text) {
            super(text);
            setFont(new Font("微软雅黑", Font.BOLD, 14));
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(112, 36));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ThemeManager.getButtonColor());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
