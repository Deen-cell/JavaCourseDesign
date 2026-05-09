package ui;

import client.ClientAdminListener;
import client.ClientNetwork;
import model.AlbumImageInfo;
import model.SharedFileInfo;
import util.ModernUI;
import util.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

/**
 * 管理员后台页面。
 * 管理员可以查看在线用户、强制下线、查看日志、删除共享文件和相册图片。
 */
public class AdminPanel extends JPanel implements ClientAdminListener {

    private ClientNetwork clientNetwork;
    private JList<String> onlineUserList;
    private javax.swing.DefaultListModel<String> onlineUserModel;
    private JTextArea logTextArea;
    private JTable fileTable;
    private JTable albumTable;
    private DefaultTableModel fileTableModel;
    private DefaultTableModel albumTableModel;
    private List<SharedFileInfo> fileList;
    private List<AlbumImageInfo> albumImageList;

    public AdminPanel(ClientNetwork clientNetwork) {
        this.clientNetwork = clientNetwork;
        this.fileList = new ArrayList<SharedFileInfo>();
        this.albumImageList = new ArrayList<AlbumImageInfo>();

        setLayout(new BorderLayout(0, 12));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(22, 22, 22, 22));

        initView();

        if (clientNetwork != null) {
            clientNetwork.setAdminListener(this);
            refreshAll();
        }
    }

    private void initView() {
        JLabel titleLabel = new JLabel("管理员后台");
        titleLabel.setFont(ModernUI.font(Font.BOLD, 24));
        titleLabel.setForeground(ModernUI.TEXT);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(ModernUI.font(Font.PLAIN, 14));
        tabbedPane.addTab("在线用户", createOnlineUserPanel());
        tabbedPane.addTab("系统日志", createLogPanel());
        tabbedPane.addTab("共享文件", createFilePanel());
        tabbedPane.addTab("相册图片", createAlbumPanel());

        add(titleLabel, BorderLayout.NORTH);
        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createOnlineUserPanel() {
        JPanel panel = createBasePanel();

        onlineUserModel = new javax.swing.DefaultListModel<String>();
        onlineUserList = new JList<String>(onlineUserModel);
        onlineUserList.setFont(new Font("微软雅黑", Font.PLAIN, 15));
        onlineUserList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane scrollPane = new JScrollPane(onlineUserList);
        scrollPane.setBorder(BorderFactory.createLineBorder(ModernUI.BORDER));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonPanel.setOpaque(false);

        JButton refreshButton = createButton("刷新在线用户");
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clientNetwork.adminRequestOnlineUsers();
            }
        });

        JButton kickButton = createButton("强制下线");
        kickButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                kickSelectedUser();
            }
        });

        buttonPanel.add(refreshButton);
        buttonPanel.add(kickButton);

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createLogPanel() {
        JPanel panel = createBasePanel();

        logTextArea = new JTextArea();
        logTextArea.setEditable(false);
        logTextArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        logTextArea.setLineWrap(true);
        logTextArea.setWrapStyleWord(true);
        logTextArea.setBackground(Color.WHITE);
        logTextArea.setForeground(new Color(40, 50, 60));

        JScrollPane scrollPane = new JScrollPane(logTextArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(ModernUI.BORDER));

        JButton refreshButton = createButton("刷新日志");
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clientNetwork.adminRequestLog();
            }
        });

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.add(refreshButton);

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createFilePanel() {
        JPanel panel = createBasePanel();

        fileTableModel = new DefaultTableModel(new String[]{"文件名", "大小", "上传者", "上传时间", "状态"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        fileTable = createTable(fileTableModel);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonPanel.setOpaque(false);

        JButton refreshButton = createButton("刷新文件");
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clientNetwork.adminRequestFiles();
            }
        });

        JButton deleteButton = createButton("删除文件");
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteSelectedFile();
            }
        });

        buttonPanel.add(refreshButton);
        buttonPanel.add(deleteButton);

        panel.add(new JScrollPane(fileTable), BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createAlbumPanel() {
        JPanel panel = createBasePanel();

        albumTableModel = new DefaultTableModel(new String[]{"图片名", "上传者", "上传时间"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        albumTable = createTable(albumTableModel);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonPanel.setOpaque(false);

        JButton refreshButton = createButton("刷新相册");
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clientNetwork.adminRequestAlbumImages();
            }
        });

        JButton deleteButton = createButton("删除图片");
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteSelectedAlbumImage();
            }
        });

        buttonPanel.add(refreshButton);
        buttonPanel.add(deleteButton);

        panel.add(new JScrollPane(albumTable), BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createBasePanel() {
        ModernUI.RoundedPanel panel = new ModernUI.RoundedPanel(16, Color.WHITE);
        panel.setLayout(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        return panel;
    }

    private JTable createTable(DefaultTableModel tableModel) {
        JTable table = new JTable(tableModel);
        ModernUI.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return table;
    }

    private JButton createButton(String text) {
        JButton button = new JButton(text);
        ModernUI.stylePrimaryButton(button);
        return button;
    }

    private void refreshAll() {
        clientNetwork.adminRequestOnlineUsers();
        clientNetwork.adminRequestLog();
        clientNetwork.adminRequestFiles();
        clientNetwork.adminRequestAlbumImages();
    }

    private void kickSelectedUser() {
        String selectedUser = onlineUserList.getSelectedValue();
        if (selectedUser == null || selectedUser.trim().length() == 0) {
            JOptionPane.showMessageDialog(this, "请选择要下线的用户");
            return;
        }
        clientNetwork.adminKickUser(selectedUser);
    }

    private void deleteSelectedFile() {
        int row = fileTable.getSelectedRow();
        if (row < 0 || row >= fileList.size()) {
            JOptionPane.showMessageDialog(this, "请选择要删除的文件");
            return;
        }
        SharedFileInfo fileInfo = fileList.get(row);
        clientNetwork.adminDeleteFile(fileInfo.getServerFileName());
    }

    private void deleteSelectedAlbumImage() {
        int row = albumTable.getSelectedRow();
        if (row < 0 || row >= albumImageList.size()) {
            JOptionPane.showMessageDialog(this, "请选择要删除的图片");
            return;
        }
        AlbumImageInfo imageInfo = albumImageList.get(row);
        clientNetwork.adminDeleteAlbumImage(imageInfo.getServerFileName());
    }

    @Override
    public void onAdminOnlineUsers(final List<String> onlineUsers) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                onlineUserModel.clear();
                for (int i = 0; i < onlineUsers.size(); i++) {
                    onlineUserModel.addElement(onlineUsers.get(i));
                }
            }
        });
    }

    @Override
    public void onAdminLog(final String logText) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                logTextArea.setText(logText);
                logTextArea.setCaretPosition(logTextArea.getDocument().getLength());
            }
        });
    }

    @Override
    public void onAdminFiles(final List<SharedFileInfo> newFileList) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                fileList = new ArrayList<SharedFileInfo>(newFileList);
                fileTableModel.setRowCount(0);
                for (int i = 0; i < fileList.size(); i++) {
                    SharedFileInfo info = fileList.get(i);
                    fileTableModel.addRow(new Object[]{
                            info.getFileName(),
                            formatSize(info.getSize()),
                            info.getUploader(),
                            info.getUploadTime(),
                            info.getStatus()
                    });
                }
            }
        });
    }

    @Override
    public void onAdminAlbumImages(final List<AlbumImageInfo> newImageList) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                albumImageList = new ArrayList<AlbumImageInfo>(newImageList);
                albumTableModel.setRowCount(0);
                for (int i = 0; i < albumImageList.size(); i++) {
                    AlbumImageInfo info = albumImageList.get(i);
                    albumTableModel.addRow(new Object[]{
                            info.getFileName(),
                            info.getUploader(),
                            info.getUploadTime()
                    });
                }
            }
        });
    }

    @Override
    public void onAdminResult(final boolean success, final String message) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JOptionPane.showMessageDialog(AdminPanel.this, message);
                if (success) {
                    refreshAll();
                }
            }
        });
    }

    private String formatSize(long size) {
        if (size < 1024) {
            return size + " B";
        }
        if (size < 1024 * 1024) {
            return (size / 1024) + " KB";
        }
        return (size / 1024 / 1024) + " MB";
    }
}
