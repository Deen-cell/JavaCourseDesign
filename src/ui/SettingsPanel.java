package ui;

import client.ClientNetwork;
import client.ClientProfileListener;
import util.ModernUI;
import util.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;

/**
 * 设置页面。
 * 支持修改昵称、个性签名、上传头像和切换主题。
 */
public class SettingsPanel extends JPanel implements ClientProfileListener {

    private ClientNetwork clientNetwork;
    private JTextField nicknameField;
    private JTextField signatureField;
    private JLabel avatarLabel;
    private JComboBox<String> themeComboBox;
    private File selectedAvatarFile;

    public SettingsPanel(ClientNetwork clientNetwork) {
        this.clientNetwork = clientNetwork;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(22, 22, 22, 22));
        setBackground(Color.WHITE);

        initView();

        if (clientNetwork != null) {
            clientNetwork.setProfileListener(this);
        }
    }

    private void initView() {
        ModernUI.RoundedPanel cardPanel = new ModernUI.RoundedPanel(18, Color.WHITE);
        cardPanel.setLayout(new GridBagLayout());
        cardPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ModernUI.BORDER),
                BorderFactory.createEmptyBorder(24, 28, 24, 28)
        ));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(10, 8, 10, 8);
        constraints.anchor = GridBagConstraints.WEST;

        JLabel titleLabel = new JLabel("设置");
        titleLabel.setFont(ModernUI.font(Font.BOLD, 24));
        titleLabel.setForeground(ModernUI.TEXT);
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.gridwidth = 2;
        cardPanel.add(titleLabel, constraints);

        constraints.gridwidth = 1;
        addLabel(cardPanel, "昵称", 1);
        nicknameField = createTextField(clientNetwork == null ? "" : clientNetwork.getNickname());
        addField(cardPanel, nicknameField, 1);

        addLabel(cardPanel, "个性签名", 2);
        signatureField = createTextField("");
        addField(cardPanel, signatureField, 2);

        addLabel(cardPanel, "头像", 3);
        JPanel avatarPanel = new JPanel(new BorderLayout(8, 0));
        avatarPanel.setOpaque(false);
        avatarLabel = new JLabel("头像");
        avatarLabel.setPreferredSize(new Dimension(90, 90));
        avatarLabel.setHorizontalAlignment(JLabel.CENTER);
        avatarLabel.setBorder(BorderFactory.createLineBorder(ModernUI.BORDER));

        JButton avatarButton = new JButton("上传头像");
        ModernUI.styleSecondaryButton(avatarButton);
        avatarButton.addActionListener(e -> chooseAvatar());
        avatarPanel.add(avatarLabel, BorderLayout.WEST);
        avatarPanel.add(avatarButton, BorderLayout.CENTER);
        addField(cardPanel, avatarPanel, 3);

        addLabel(cardPanel, "主题", 4);
        themeComboBox = new JComboBox<String>(new String[]{
                ThemeManager.LIGHT, ThemeManager.DARK, ThemeManager.BLUE, ThemeManager.WECHAT
        });
        themeComboBox.setSelectedItem(ThemeManager.getCurrentTheme());
        themeComboBox.addActionListener(e -> changeTheme());
        addField(cardPanel, themeComboBox, 4);

        JButton saveButton = new JButton("保存资料");
        ModernUI.stylePrimaryButton(saveButton);
        saveButton.addActionListener(e -> saveProfile());

        constraints.gridx = 1;
        constraints.gridy = 5;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        cardPanel.add(saveButton, constraints);

        add(cardPanel, BorderLayout.NORTH);
    }

    private void addLabel(JPanel panel, String text, int row) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.insets = new Insets(10, 8, 10, 8);
        constraints.anchor = GridBagConstraints.WEST;

        JLabel label = new JLabel(text);
        label.setFont(ModernUI.font(Font.PLAIN, 15));
        label.setForeground(ModernUI.SUB_TEXT);
        panel.add(label, constraints);
    }

    private JTextField createTextField(String text) {
        JTextField textField = new JTextField(text);
        textField.setPreferredSize(new Dimension(260, 36));
        ModernUI.styleTextField(textField);
        return textField;
    }

    private void addField(JPanel panel, java.awt.Component field, int row) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 1;
        constraints.gridy = row;
        constraints.insets = new Insets(10, 8, 10, 8);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        panel.add(field, constraints);
    }

    private void chooseAvatar() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter("图片文件", "jpg", "jpeg", "png", "gif"));
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            selectedAvatarFile = fileChooser.getSelectedFile();
            ImageIcon icon = new ImageIcon(selectedAvatarFile.getAbsolutePath());
            Image image = icon.getImage().getScaledInstance(80, 80, Image.SCALE_SMOOTH);
            avatarLabel.setText("");
            avatarLabel.setIcon(new ImageIcon(image));
        }
    }

    private void saveProfile() {
        if (clientNetwork == null || !clientNetwork.isConnected()) {
            JOptionPane.showMessageDialog(this, "尚未连接服务端。");
            return;
        }

        Thread saveThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    clientNetwork.updateProfile(nicknameField.getText(), signatureField.getText(), selectedAvatarFile);
                } catch (final IOException e) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(SettingsPanel.this, "保存失败：" + e.getMessage());
                        }
                    });
                }
            }
        });
        saveThread.start();
    }

    private void changeTheme() {
        String selectedTheme = (String) themeComboBox.getSelectedItem();
        ThemeManager.setTheme(selectedTheme);
        ThemeManager.applyTheme(SwingUtilities.getWindowAncestor(this));
        SwingUtilities.updateComponentTreeUI(SwingUtilities.getWindowAncestor(this));
    }

    @Override
    public void onProfileUpdateResult(final boolean success, final String message) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JOptionPane.showMessageDialog(SettingsPanel.this, message);
            }
        });
    }
}
