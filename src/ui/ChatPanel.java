package ui;

import audio.VoicePlayer;
import audio.VoiceRecorder;
import client.ClientMessageListener;
import client.ClientNetwork;
import model.ChatMessage;
import model.UserInfo;
import util.ModernUI;

import javax.sound.sampled.LineUnavailableException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 聊天页面。
 */
public class ChatPanel extends JPanel implements ClientMessageListener {

    private ClientNetwork clientNetwork;
    private DefaultListModel<FriendItem> friendListModel;
    private JList<FriendItem> friendList;
    private JPanel messagePanel;
    private JScrollPane messageScrollPane;
    private JTextField inputField;
    private JButton voiceButton;
    private JLabel chatTitleLabel;
    private JLabel chatSubTitleLabel;
    private VoiceRecorder voiceRecorder;
    private Map<String, FriendItem> friendMap;
    private List<ChatMessage> groupMessages;
    private Map<String, List<ChatMessage>> privateMessageMap;
    private String currentTargetUser;
    private boolean groupMode;

    public ChatPanel(ClientNetwork clientNetwork) {
        this.clientNetwork = clientNetwork;
        this.voiceRecorder = new VoiceRecorder();
        this.friendMap = new HashMap<String, FriendItem>();
        this.groupMessages = new ArrayList<ChatMessage>();
        this.privateMessageMap = new HashMap<String, List<ChatMessage>>();
        this.currentTargetUser = "";
        this.groupMode = true;

        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        initView();

        if (clientNetwork != null) {
            clientNetwork.setMessageListener(this);
            clientNetwork.startListen();
            clientNetwork.requestUserList();
        }
    }

    private void initView() {
        add(createFriendPanel(), BorderLayout.WEST);
        add(createChatArea(), BorderLayout.CENTER);
    }

    private JPanel createFriendPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setPreferredSize(new Dimension(300, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(22, 20, 18, 16));

        JLabel titleLabel = new JLabel("好友列表");
        titleLabel.setFont(ModernUI.font(Font.BOLD, 22));
        titleLabel.setForeground(ModernUI.TEXT);

        JTextField searchField = new JTextField();
        searchField.setToolTipText("搜索联系人或群聊");
        searchField.setPreferredSize(new Dimension(0, 42));
        ModernUI.styleTextField(searchField);

        JPanel topPanel = new JPanel(new BorderLayout(0, 14));
        topPanel.setOpaque(false);
        topPanel.add(titleLabel, BorderLayout.NORTH);
        topPanel.add(searchField, BorderLayout.CENTER);

        friendListModel = new DefaultListModel<FriendItem>();
        friendList = new JList<FriendItem>(friendListModel);
        friendList.setCellRenderer(new FriendCellRenderer());
        friendList.setFixedCellHeight(82);
        friendList.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        friendList.setBackground(Color.WHITE);
        friendList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openPrivateChat();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(friendList);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());

        JButton groupButton = new ModernUI.RoundedButton("进入群聊", ModernUI.PRIMARY, Color.WHITE);
        groupButton.setPreferredSize(new Dimension(0, 42));
        groupButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showGroupChat();
            }
        });

        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(groupButton, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createChatArea() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        headerPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ModernUI.BORDER));

        JPanel titlePanel = new JPanel(new GridLayout(2, 1, 0, 2));
        titlePanel.setOpaque(false);
        chatTitleLabel = new JLabel("Study Group");
        chatTitleLabel.setFont(ModernUI.font(Font.BOLD, 22));
        chatTitleLabel.setForeground(ModernUI.TEXT);
        chatSubTitleLabel = new JLabel("群聊 · 在线协作");
        chatSubTitleLabel.setFont(ModernUI.font(Font.PLAIN, 13));
        chatSubTitleLabel.setForeground(ModernUI.SUB_TEXT);
        titlePanel.add(chatTitleLabel);
        titlePanel.add(chatSubTitleLabel);

        JLabel actionLabel = new JLabel("电话   视频   更多");
        actionLabel.setFont(ModernUI.font(Font.PLAIN, 14));
        actionLabel.setForeground(ModernUI.PRIMARY);

        headerPanel.add(titlePanel, BorderLayout.WEST);
        headerPanel.add(actionLabel, BorderLayout.EAST);

        messagePanel = new JPanel();
        messagePanel.setLayout(new BoxLayout(messagePanel, BoxLayout.Y_AXIS));
        messagePanel.setBackground(Color.WHITE);
        messagePanel.setBorder(BorderFactory.createEmptyBorder(18, 6, 18, 6));
        messageScrollPane = new JScrollPane(messagePanel);
        messageScrollPane.setBorder(BorderFactory.createEmptyBorder());

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(messageScrollPane, BorderLayout.CENTER);
        panel.add(createInputPanel(), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ModernUI.BORDER));

        JPanel toolPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        toolPanel.setOpaque(false);

        voiceButton = new JButton("语音");
        ModernUI.styleSecondaryButton(voiceButton);
        voiceButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleVoiceRecord();
            }
        });

        JButton fileButton = new JButton("文件");
        ModernUI.styleSecondaryButton(fileButton);
        JButton emojiButton = new JButton("表情");
        ModernUI.styleSecondaryButton(emojiButton);
        toolPanel.add(voiceButton);
        toolPanel.add(fileButton);
        toolPanel.add(emojiButton);

        inputField = new JTextField();
        inputField.setPreferredSize(new Dimension(0, 48));
        ModernUI.styleTextField(inputField);
        inputField.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendCurrentMessage();
            }
        });

        JButton sendButton = new ModernUI.RoundedButton("发送", ModernUI.PRIMARY, Color.WHITE);
        sendButton.setPreferredSize(new Dimension(104, 48));
        sendButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendCurrentMessage();
            }
        });

        JPanel bottomPanel = new JPanel(new BorderLayout(12, 0));
        bottomPanel.setOpaque(false);
        bottomPanel.add(inputField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);

        panel.add(toolPanel, BorderLayout.NORTH);
        panel.add(bottomPanel, BorderLayout.CENTER);
        return panel;
    }

    private void sendCurrentMessage() {
        String content = inputField.getText().trim();
        if (content.length() == 0 || !checkConnected()) {
            return;
        }

        if (groupMode) {
            clientNetwork.sendGroupMessage(content);
        } else {
            if (!checkPrivateTarget()) {
                return;
            }
            clientNetwork.sendPrivateMessage(currentTargetUser, content);
        }
        inputField.setText("");
    }

    private void toggleVoiceRecord() {
        if (voiceRecorder.isRecording()) {
            stopRecordAndSend();
        } else {
            startRecord();
        }
    }

    private void startRecord() {
        if (!checkConnected()) {
            return;
        }
        if (!groupMode && !checkPrivateTarget()) {
            return;
        }

        Thread recordThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    voiceRecorder.start(clientNetwork.getUsername());
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            voiceButton.setText("停止");
                        }
                    });
                } catch (final LineUnavailableException e) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(ChatPanel.this, "无法开始录音：" + e.getMessage());
                        }
                    });
                }
            }
        });
        recordThread.start();
    }

    private void stopRecordAndSend() {
        final VoiceRecorder.VoiceRecordResult result = voiceRecorder.stop();
        voiceButton.setText("语音");

        if (result == null || result.getFile() == null || !result.getFile().exists()) {
            JOptionPane.showMessageDialog(this, "录音文件生成失败。");
            return;
        }

        final boolean sendGroup = groupMode;
        final String toUser = currentTargetUser;
        Thread sendThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (sendGroup) {
                        clientNetwork.sendGroupVoice(result.getFile(), result.getSeconds());
                    } else {
                        clientNetwork.sendPrivateVoice(toUser, result.getFile(), result.getSeconds());
                    }
                } catch (final IOException e) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(ChatPanel.this, "发送语音失败：" + e.getMessage());
                        }
                    });
                }
            }
        });
        sendThread.start();
    }

    private boolean checkConnected() {
        if (clientNetwork == null || !clientNetwork.isConnected()) {
            JOptionPane.showMessageDialog(this, "尚未连接服务端。");
            return false;
        }
        return true;
    }

    private boolean checkPrivateTarget() {
        if (currentTargetUser.length() == 0) {
            JOptionPane.showMessageDialog(this, "请先双击左侧好友进入私聊。");
            return false;
        }
        return true;
    }

    private void showGroupChat() {
        groupMode = true;
        currentTargetUser = "";
        chatTitleLabel.setText("Study Group");
        chatSubTitleLabel.setText("群聊 · 在线协作");
        refreshMessages();
    }

    private void openPrivateChat() {
        FriendItem item = friendList.getSelectedValue();
        if (item == null) {
            return;
        }
        if (clientNetwork != null && item.username.equals(clientNetwork.getUsername())) {
            JOptionPane.showMessageDialog(this, "不能和自己私聊。");
            return;
        }

        groupMode = false;
        currentTargetUser = item.username;
        item.unreadCount = 0;
        chatTitleLabel.setText(item.nickname);
        chatSubTitleLabel.setText(item.online ? "在线 · 私聊" : "离线 · 私聊");
        friendList.repaint();
        refreshMessages();
    }

    @Override
    public void onUserList(final List<UserInfo> userList) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                updateFriendList(userList);
            }
        });
    }

    private void updateFriendList(List<UserInfo> userList) {
        friendListModel.clear();
        for (int i = 0; i < userList.size(); i++) {
            UserInfo userInfo = userList.get(i);
            FriendItem item = friendMap.get(userInfo.getUsername());
            if (item == null) {
                item = new FriendItem(userInfo.getUsername(), userInfo.getNickname());
                friendMap.put(userInfo.getUsername(), item);
            }
            item.nickname = userInfo.getNickname();
            item.online = userInfo.isOnline();
            item.signature = userInfo.getSignature();
            item.avatarPath = userInfo.getAvatarPath();
            friendListModel.addElement(item);
        }
    }

    @Override
    public void onChatMessage(final ChatMessage message) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                handleChatMessage(message);
            }
        });
    }

    private void handleChatMessage(ChatMessage message) {
        if ("GROUP".equals(message.getType())) {
            groupMessages.add(message);
            if (groupMode) {
                addBubble(message);
            }
            updatePreview(message.getFromUser(), message, false);
            return;
        }

        String otherUser = message.getFromUser();
        if (clientNetwork != null && message.getFromUser().equals(clientNetwork.getUsername())) {
            otherUser = message.getToUser();
        }

        List<ChatMessage> messageList = privateMessageMap.get(otherUser);
        if (messageList == null) {
            messageList = new ArrayList<ChatMessage>();
            privateMessageMap.put(otherUser, messageList);
        }
        messageList.add(message);

        boolean activePrivateChat = !groupMode && otherUser.equals(currentTargetUser);
        updatePreview(otherUser, message, !activePrivateChat);
        if (activePrivateChat) {
            refreshMessages();
        }
    }

    private void updatePreview(String username, ChatMessage message, boolean unread) {
        FriendItem item = friendMap.get(username);
        if (item != null) {
            item.preview = message.isVoiceMessage() ? "语音消息 " + message.getVoiceSeconds() + "s" : message.getContent();
            if (unread) {
                item.unreadCount++;
            }
            friendList.repaint();
        }
    }

    private void refreshMessages() {
        messagePanel.removeAll();
        List<ChatMessage> list = groupMode ? groupMessages : privateMessageMap.get(currentTargetUser);
        if (list != null) {
            for (int i = 0; i < list.size(); i++) {
                addBubble(list.get(i));
            }
        }
        messagePanel.revalidate();
        messagePanel.repaint();
        scrollToBottom();
    }

    private void addBubble(final ChatMessage message) {
        boolean self = clientNetwork != null && message.getFromUser().equals(clientNetwork.getUsername());

        JPanel rowPanel = new JPanel(new FlowLayout(self ? FlowLayout.RIGHT : FlowLayout.LEFT, 8, 6));
        rowPanel.setOpaque(false);
        rowPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel bubblePanel = new JPanel(new BorderLayout(6, 4));
        bubblePanel.setBackground(self ? new Color(217, 235, 255) : new Color(244, 247, 251));
        bubblePanel.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        String timeText = new SimpleDateFormat("HH:mm").format(new Date(message.getTime()));
        JLabel topLabel = new JLabel(message.getFromNickname() + "  " + timeText);
        topLabel.setFont(ModernUI.font(Font.PLAIN, 12));
        topLabel.setForeground(ModernUI.SUB_TEXT);
        bubblePanel.add(topLabel, BorderLayout.NORTH);

        if (message.isVoiceMessage()) {
            bubblePanel.add(createVoiceContent(message), BorderLayout.CENTER);
        } else {
            JLabel textLabel = new JLabel("<html><body style='width:300px'>" + escapeHtml(message.getContent()) + "</body></html>");
            textLabel.setFont(ModernUI.font(Font.PLAIN, 14));
            textLabel.setForeground(ModernUI.TEXT);
            bubblePanel.add(textLabel, BorderLayout.CENTER);
        }

        rowPanel.add(bubblePanel);
        messagePanel.add(rowPanel);
        messagePanel.add(Box.createVerticalStrut(2));
        messagePanel.revalidate();
        messagePanel.repaint();
        scrollToBottom();
    }

    private JPanel createVoiceContent(final ChatMessage message) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);
        JLabel label = new JLabel("语音消息  " + message.getVoiceSeconds() + "s");
        label.setFont(ModernUI.font(Font.BOLD, 13));
        label.setForeground(ModernUI.TEXT);
        JButton playButton = new JButton("播放");
        ModernUI.styleSecondaryButton(playButton);
        playButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                VoicePlayer.playAsync(message.getVoiceFilePath());
            }
        });
        panel.add(label);
        panel.add(playButton);
        return panel;
    }

    private void scrollToBottom() {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                messageScrollPane.getVerticalScrollBar().setValue(messageScrollPane.getVerticalScrollBar().getMaximum());
            }
        });
    }

    private String escapeHtml(String text) {
        String result = text.replace("&", "&amp;");
        result = result.replace("<", "&lt;");
        result = result.replace(">", "&gt;");
        result = result.replace("\"", "&quot;");
        result = result.replace(" ", "&nbsp;");
        return result;
    }

    @Override
    public void onDisconnected() {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                inputField.setEnabled(false);
                voiceButton.setEnabled(false);
            }
        });
    }

    private static class FriendItem {
        private String username;
        private String nickname;
        private boolean online;
        private String preview;
        private int unreadCount;
        private String signature;
        private String avatarPath;

        public FriendItem(String username, String nickname) {
            this.username = username;
            this.nickname = nickname;
            this.online = false;
            this.preview = "";
            this.unreadCount = 0;
            this.signature = "";
            this.avatarPath = "";
        }
    }

    private static class FriendCellRenderer extends JPanel implements ListCellRenderer<FriendItem> {
        private JLabel avatarLabel;
        private JLabel nameLabel;
        private JLabel previewLabel;
        private JLabel unreadLabel;

        public FriendCellRenderer() {
            setLayout(new BorderLayout(12, 0));
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

            avatarLabel = new JLabel();
            avatarLabel.setPreferredSize(new Dimension(46, 46));
            avatarLabel.setHorizontalAlignment(SwingConstants.CENTER);
            avatarLabel.setOpaque(true);
            avatarLabel.setBackground(new Color(214, 232, 250));

            JPanel textPanel = new JPanel(new GridLayout(2, 1, 0, 2));
            textPanel.setOpaque(false);
            nameLabel = new JLabel();
            nameLabel.setFont(ModernUI.font(Font.BOLD, 15));
            previewLabel = new JLabel();
            previewLabel.setFont(ModernUI.font(Font.PLAIN, 12));
            previewLabel.setForeground(ModernUI.SUB_TEXT);
            textPanel.add(nameLabel);
            textPanel.add(previewLabel);

            unreadLabel = new JLabel();
            unreadLabel.setPreferredSize(new Dimension(24, 24));
            unreadLabel.setHorizontalAlignment(SwingConstants.CENTER);
            unreadLabel.setForeground(Color.WHITE);
            unreadLabel.setFont(ModernUI.font(Font.BOLD, 12));
            unreadLabel.setOpaque(true);
            unreadLabel.setBackground(new Color(232, 64, 64));

            add(avatarLabel, BorderLayout.WEST);
            add(textPanel, BorderLayout.CENTER);
            add(unreadLabel, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends FriendItem> list, FriendItem value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            setBackground(isSelected ? ModernUI.PRIMARY_LIGHT : Color.WHITE);
            avatarLabel.setIcon(null);
            if (value.avatarPath != null && value.avatarPath.length() > 0) {
                ImageIcon icon = new ImageIcon(value.avatarPath);
                Image image = icon.getImage().getScaledInstance(46, 46, Image.SCALE_SMOOTH);
                avatarLabel.setText("");
                avatarLabel.setIcon(new ImageIcon(image));
            } else {
                avatarLabel.setText(value.nickname.length() > 0 ? value.nickname.substring(0, 1).toUpperCase() : "U");
                avatarLabel.setFont(ModernUI.font(Font.BOLD, 16));
                avatarLabel.setForeground(Color.WHITE);
            }
            nameLabel.setText(value.nickname + (value.online ? "  ●" : ""));
            nameLabel.setForeground(value.online ? ModernUI.TEXT : ModernUI.SUB_TEXT);
            previewLabel.setText(value.preview.length() == 0 ? "暂无消息" : value.preview);

            if (value.unreadCount > 0) {
                unreadLabel.setVisible(true);
                unreadLabel.setText(String.valueOf(value.unreadCount));
            } else {
                unreadLabel.setVisible(false);
            }
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(2, 4, getWidth() - 4, getHeight() - 8, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
