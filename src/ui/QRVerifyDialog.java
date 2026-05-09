package ui;

import util.QRCodeUtil;
import util.QRTokenManager;
import util.ModernUI;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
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
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;

/**
 * 二维码 token 验证窗口。
 * 电脑端只显示二维码并轮询 token 状态，手机扫码访问 URL 后才会验证成功。
 */
public class QRVerifyDialog extends JDialog {

    private String token;
    private boolean verified;
    private int remainSeconds;
    private Timer timer;
    private JLabel timeLabel;
    private JLabel statusLabel;

    public QRVerifyDialog(Window owner, String token, String loginUrl) {
        super(owner, "二维码验证", ModalityType.APPLICATION_MODAL);
        this.token = token;
        this.verified = false;
        this.remainSeconds = 60;

        setSize(430, 520);
        setLocationRelativeTo(owner);
        setResizable(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                stopTimer();
            }
        });

        initView(loginUrl);
        startTimer();
    }

    private void initView(String loginUrl) {
        JPanel rootPanel = new JPanel(new BorderLayout(0, 18));
        rootPanel.setBackground(ModernUI.PAGE_BACKGROUND);
        rootPanel.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));

        JLabel titleLabel = new JLabel("安全验证");
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        titleLabel.setFont(ModernUI.font(Font.BOLD, 26));
        titleLabel.setForeground(ModernUI.TEXT);

        JPanel centerPanel = new JPanel(new GridBagLayout());
        centerPanel.setOpaque(false);

        BufferedImage qrImage = QRCodeUtil.createQRCodeImage(loginUrl, 240);
        JLabel subTitleLabel = new JLabel("请使用手机扫码确认登录");
        subTitleLabel.setFont(ModernUI.font(Font.PLAIN, 14));
        subTitleLabel.setForeground(ModernUI.SUB_TEXT);
        subTitleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        addCenterComponent(centerPanel, subTitleLabel, 0, new Insets(0, 0, 14, 0));

        JLabel qrLabel = new JLabel(new ImageIcon(qrImage));
        ModernUI.RoundedPanel qrCard = new ModernUI.RoundedPanel(22, Color.WHITE);
        qrCard.setPreferredSize(new Dimension(286, 286));
        qrCard.setLayout(new GridBagLayout());
        qrCard.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        qrCard.add(qrLabel);
        addCenterComponent(centerPanel, qrCard, 1, new Insets(0, 0, 14, 0));

        statusLabel = new JLabel("等待手机扫码确认...");
        statusLabel.setFont(ModernUI.font(Font.PLAIN, 14));
        statusLabel.setForeground(ModernUI.PRIMARY);
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        addCenterComponent(centerPanel, statusLabel, 2, new Insets(0, 0, 8, 0));

        timeLabel = new JLabel("剩余时间：60 秒");
        timeLabel.setFont(ModernUI.font(Font.PLAIN, 13));
        timeLabel.setForeground(ModernUI.SUB_TEXT);
        timeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        addCenterComponent(centerPanel, timeLabel, 3, new Insets(0, 0, 0, 0));

        JLabel hintLabel = new JLabel("手机和电脑需要连接同一个局域网");
        hintLabel.setFont(ModernUI.font(Font.PLAIN, 12));
        hintLabel.setForeground(ModernUI.SUB_TEXT);
        hintLabel.setHorizontalAlignment(SwingConstants.CENTER);

        if (!QRCodeUtil.isZXingAvailable()) {
            hintLabel.setText("当前使用内置二维码生成器，手机和电脑需在同一局域网");
            hintLabel.setForeground(ModernUI.SUB_TEXT);
        }

        rootPanel.add(titleLabel, BorderLayout.NORTH);
        rootPanel.add(centerPanel, BorderLayout.CENTER);
        rootPanel.add(hintLabel, BorderLayout.SOUTH);
        setContentPane(rootPanel);
    }

    private void addCenterComponent(JPanel parent, java.awt.Component component, int row, Insets insets) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.insets = insets;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.fill = GridBagConstraints.NONE;
        parent.add(component, constraints);
    }

    private void startTimer() {
        timer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                pollVerifyState();
            }
        });
        timer.start();
    }

    private void pollVerifyState() {
        QRTokenManager.VerifyResult result = QRTokenManager.checkVerifiedForComputer(token);
        if (result.isSuccess()) {
            verified = true;
            statusLabel.setText("扫码成功，正在进入主界面...");
            stopTimer();
            dispose();
            return;
        }

        remainSeconds--;
        timeLabel.setText("剩余时间：" + remainSeconds + " 秒");
        if (remainSeconds <= 0 || QRTokenManager.isExpired(token)) {
            stopTimer();
            JOptionPane.showMessageDialog(QRVerifyDialog.this, "二维码已过期，请重新登录");
            dispose();
        }
    }

    private void stopTimer() {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
    }

    public boolean isVerified() {
        return verified;
    }

}
