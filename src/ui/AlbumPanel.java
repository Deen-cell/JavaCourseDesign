package ui;

import client.ClientAlbumListener;
import client.ClientNetwork;
import model.AlbumImageInfo;
import util.ModernUI;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * 相册页面。
 * 支持上传图片、刷新相册、缩略图网格、大图预览和删除自己上传的图片。
 */
public class AlbumPanel extends JPanel implements ClientAlbumListener {

    private ClientNetwork clientNetwork;
    private JPanel gridPanel;

    public AlbumPanel(ClientNetwork clientNetwork) {
        this.clientNetwork = clientNetwork;

        setLayout(new BorderLayout(0, 12));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(22, 22, 22, 22));

        initView();

        if (clientNetwork != null) {
            clientNetwork.setAlbumListener(this);
            clientNetwork.requestAlbumList();
        }
    }

    private void initView() {
        JPanel northPanel = new JPanel(new BorderLayout(0, 14));
        northPanel.setOpaque(false);
        JLabel titleLabel = new JLabel("相册");
        titleLabel.setFont(ModernUI.font(Font.BOLD, 24));
        titleLabel.setForeground(ModernUI.TEXT);
        northPanel.add(titleLabel, BorderLayout.WEST);
        northPanel.add(createTopPanel(), BorderLayout.EAST);
        add(northPanel, BorderLayout.NORTH);

        gridPanel = new JPanel(new GridLayout(0, 4, 12, 12));
        gridPanel.setBackground(Color.WHITE);
        gridPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JScrollPane scrollPane = new JScrollPane(gridPanel);
        scrollPane.setBorder(BorderFactory.createLineBorder(ModernUI.BORDER));
        add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);

        JButton uploadButton = new ModernUI.RoundedButton("上传图片", ModernUI.PRIMARY, Color.WHITE);
        uploadButton.setPreferredSize(new Dimension(112, 40));
        uploadButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chooseAndUploadImage();
            }
        });

        JButton refreshButton = new JButton("刷新相册");
        ModernUI.styleSecondaryButton(refreshButton);
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshAlbum();
            }
        });

        panel.add(uploadButton);
        panel.add(refreshButton);
        return panel;
    }

    private void chooseAndUploadImage() {
        if (!checkConnected()) {
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter("图片文件", "jpg", "jpeg", "png", "gif"));
        int result = fileChooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        final File imageFile = fileChooser.getSelectedFile();
        if (!isImageFile(imageFile.getName())) {
            JOptionPane.showMessageDialog(this, "只支持 jpg、png、gif 图片。");
            return;
        }

        Thread uploadThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    clientNetwork.uploadAlbumImage(imageFile);
                } catch (final IOException e) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(AlbumPanel.this, "上传失败：" + e.getMessage());
                        }
                    });
                }
            }
        });
        uploadThread.start();
    }

    private boolean isImageFile(String fileName) {
        String lowerName = fileName.toLowerCase();
        return lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")
                || lowerName.endsWith(".png") || lowerName.endsWith(".gif");
    }

    private void refreshAlbum() {
        if (checkConnected()) {
            clientNetwork.requestAlbumList();
        }
    }

    private boolean checkConnected() {
        if (clientNetwork == null || !clientNetwork.isConnected()) {
            JOptionPane.showMessageDialog(this, "尚未连接服务端。");
            return false;
        }
        return true;
    }

    @Override
    public void onAlbumList(final List<AlbumImageInfo> imageList) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                showImageGrid(imageList);
            }
        });
    }

    private void showImageGrid(List<AlbumImageInfo> imageList) {
        gridPanel.removeAll();

        for (int i = 0; i < imageList.size(); i++) {
            gridPanel.add(createImageCard(imageList.get(i)));
        }

        gridPanel.revalidate();
        gridPanel.repaint();
    }

    private JPanel createImageCard(final AlbumImageInfo imageInfo) {
        ModernUI.RoundedPanel card = new ModernUI.RoundedPanel(16, new Color(248, 251, 255));
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ModernUI.BORDER),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JLabel imageLabel = new JLabel();
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imageLabel.setPreferredSize(new Dimension(150, 110));
        imageLabel.setIcon(createThumbnailIcon(imageInfo.getLocalFilePath(), 150, 110));
        imageLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showPreviewDialog(imageInfo);
            }
        });

        JLabel nameLabel = new JLabel(imageInfo.getFileName());
        nameLabel.setFont(ModernUI.font(Font.BOLD, 12));
        nameLabel.setForeground(ModernUI.TEXT);
        nameLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel uploaderLabel = new JLabel("上传者：" + imageInfo.getUploader());
        uploaderLabel.setFont(ModernUI.font(Font.PLAIN, 12));
        uploaderLabel.setForeground(ModernUI.SUB_TEXT);
        uploaderLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JButton deleteButton = new JButton("删除");
        ModernUI.styleSecondaryButton(deleteButton);
        deleteButton.setEnabled(clientNetwork != null && imageInfo.getUploader().equals(clientNetwork.getUsername()));
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteImage(imageInfo);
            }
        });

        JPanel textPanel = new JPanel(new GridLayout(3, 1, 0, 3));
        textPanel.setOpaque(false);
        textPanel.add(nameLabel);
        textPanel.add(uploaderLabel);
        textPanel.add(deleteButton);

        card.add(imageLabel, BorderLayout.CENTER);
        card.add(textPanel, BorderLayout.SOUTH);
        return card;
    }

    private ImageIcon createThumbnailIcon(String path, int width, int height) {
        ImageIcon icon = new ImageIcon(path);
        Image image = icon.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
        return new ImageIcon(image);
    }

    private void showPreviewDialog(AlbumImageInfo imageInfo) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "图片预览：" + imageInfo.getFileName(), JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(760, 560);
        dialog.setLocationRelativeTo(this);

        JLabel imageLabel = new JLabel();
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);

        ImageIcon icon = new ImageIcon(imageInfo.getLocalFilePath());
        Image image = icon.getImage().getScaledInstance(700, 480, Image.SCALE_SMOOTH);
        imageLabel.setIcon(new ImageIcon(image));

        dialog.add(new JScrollPane(imageLabel), BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void deleteImage(AlbumImageInfo imageInfo) {
        int result = JOptionPane.showConfirmDialog(this, "确定删除这张图片吗？", "删除图片", JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION && clientNetwork != null) {
            clientNetwork.deleteAlbumImage(imageInfo);
        }
    }

    @Override
    public void onAlbumUploadResult(final boolean success, final String message) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JOptionPane.showMessageDialog(AlbumPanel.this, message);
                if (success) {
                    refreshAlbum();
                }
            }
        });
    }

    @Override
    public void onAlbumDeleteResult(final boolean success, final String message) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JOptionPane.showMessageDialog(AlbumPanel.this, message);
                if (success) {
                    refreshAlbum();
                }
            }
        });
    }
}
