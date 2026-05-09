package ui;

import client.ClientFileListener;
import client.ClientNetwork;
import client.TransferProgressListener;
import model.SharedFileInfo;
import util.ModernUI;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件共享页面。
 * 支持上传文件、刷新文件列表、搜索文件和下载文件。
 */
public class FilePanel extends JPanel implements ClientFileListener {

    private ClientNetwork clientNetwork;
    private JTextField searchField;
    private JTable fileTable;
    private FileTableModel tableModel;
    private JProgressBar progressBar;
    private List<SharedFileInfo> allFileList;

    public FilePanel(ClientNetwork clientNetwork) {
        this.clientNetwork = clientNetwork;
        this.allFileList = new ArrayList<SharedFileInfo>();

        setLayout(new BorderLayout(0, 12));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        initView();

        if (clientNetwork != null) {
            clientNetwork.setFileListener(this);
            clientNetwork.requestFileList();
        }
    }

    private void initView() {
        JLabel titleLabel = new JLabel("文件共享");
        titleLabel.setFont(ModernUI.font(Font.BOLD, 24));
        titleLabel.setForeground(ModernUI.TEXT);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));

        JPanel northPanel = new JPanel(new BorderLayout());
        northPanel.setOpaque(false);
        northPanel.add(titleLabel, BorderLayout.NORTH);
        northPanel.add(createTopPanel(), BorderLayout.CENTER);

        add(northPanel, BorderLayout.NORTH);
        add(createTablePanel(), BorderLayout.CENTER);
        add(createBottomPanel(), BorderLayout.SOUTH);
    }

    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setOpaque(false);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonPanel.setOpaque(false);

        JButton uploadButton = new ModernUI.RoundedButton("上传文件", ModernUI.PRIMARY, Color.WHITE);
        uploadButton.setPreferredSize(new Dimension(120, 42));
        uploadButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chooseAndUploadFile();
            }
        });

        JButton refreshButton = new JButton("刷新列表");
        ModernUI.styleSecondaryButton(refreshButton);
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshFileList();
            }
        });

        buttonPanel.add(uploadButton);
        buttonPanel.add(refreshButton);

        searchField = new JTextField();
        searchField.setPreferredSize(new Dimension(280, 42));
        ModernUI.styleTextField(searchField);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filterFileList();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filterFileList();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filterFileList();
            }
        });

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchPanel.setOpaque(false);
        JLabel searchLabel = new JLabel("搜索");
        searchLabel.setFont(ModernUI.font(Font.PLAIN, 14));
        searchLabel.setForeground(ModernUI.SUB_TEXT);
        searchPanel.add(searchLabel);
        searchPanel.add(searchField);

        panel.add(buttonPanel, BorderLayout.WEST);
        panel.add(searchPanel, BorderLayout.EAST);
        return panel;
    }

    private JScrollPane createTablePanel() {
        tableModel = new FileTableModel();
        fileTable = new JTable(tableModel);
        ModernUI.styleTable(fileTable);
        fileTable.getColumn("下载").setCellRenderer(new ButtonRenderer());
        fileTable.getColumn("下载").setCellEditor(new DownloadButtonEditor());

        JScrollPane scrollPane = new JScrollPane(fileTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(ModernUI.BORDER));
        return scrollPane;
    }

    private JPanel createBottomPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setOpaque(false);

        panel.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        JLabel progressLabel = new JLabel("传输进度");
        progressLabel.setFont(ModernUI.font(Font.PLAIN, 13));
        progressLabel.setForeground(ModernUI.SUB_TEXT);

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setValue(0);

        panel.add(progressLabel, BorderLayout.WEST);
        panel.add(progressBar, BorderLayout.CENTER);
        return panel;
    }

    private void chooseAndUploadFile() {
        if (!checkConnected()) {
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        int result = fileChooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        final File file = fileChooser.getSelectedFile();
        progressBar.setValue(0);

        Thread uploadThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    clientNetwork.uploadFile(file, new TransferProgressListener() {
                        @Override
                        public void onProgress(final int percent) {
                            updateProgress(percent);
                        }
                    });
                } catch (final IOException e) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(FilePanel.this, "上传失败：" + e.getMessage());
                        }
                    });
                }
            }
        });
        uploadThread.start();
    }

    private void refreshFileList() {
        if (checkConnected()) {
            clientNetwork.requestFileList();
        }
    }

    private boolean checkConnected() {
        if (clientNetwork == null || !clientNetwork.isConnected()) {
            JOptionPane.showMessageDialog(this, "尚未连接服务端。");
            return false;
        }
        return true;
    }

    private void filterFileList() {
        String keyword = searchField.getText().trim().toLowerCase();
        List<SharedFileInfo> filteredList = new ArrayList<SharedFileInfo>();

        for (int i = 0; i < allFileList.size(); i++) {
            SharedFileInfo fileInfo = allFileList.get(i);
            if (keyword.length() == 0 || fileInfo.getFileName().toLowerCase().contains(keyword)) {
                filteredList.add(fileInfo);
            }
        }
        tableModel.setFileList(filteredList);
    }

    private void downloadFile(final SharedFileInfo fileInfo) {
        if (!checkConnected()) {
            return;
        }
        progressBar.setValue(0);
        Thread downloadThread = new Thread(new Runnable() {
            @Override
            public void run() {
                clientNetwork.downloadFile(fileInfo);
            }
        });
        downloadThread.start();
    }

    private void updateProgress(final int percent) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                progressBar.setValue(percent);
            }
        });
    }

    @Override
    public void onFileList(final List<SharedFileInfo> fileList) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                allFileList = fileList;
                filterFileList();
            }
        });
    }

    @Override
    public void onUploadResult(final boolean success, final String message) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                progressBar.setValue(success ? 100 : 0);
                JOptionPane.showMessageDialog(FilePanel.this, message);
                if (success) {
                    refreshFileList();
                }
            }
        });
    }

    @Override
    public void onDownloadProgress(final int percent) {
        updateProgress(percent);
    }

    @Override
    public void onDownloadResult(final boolean success, final String message, final File file) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                progressBar.setValue(success ? 100 : 0);
                if (success && file != null) {
                    JOptionPane.showMessageDialog(FilePanel.this, message + "\n保存位置：" + file.getAbsolutePath());
                } else {
                    JOptionPane.showMessageDialog(FilePanel.this, message);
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

    /**
     * 文件列表表格模型。
     */
    private class FileTableModel extends AbstractTableModel {
        private String[] columns = {"文件名", "大小", "上传者", "上传时间", "状态", "下载"};
        private List<SharedFileInfo> fileList = new ArrayList<SharedFileInfo>();

        public void setFileList(List<SharedFileInfo> fileList) {
            this.fileList = fileList;
            fireTableDataChanged();
        }

        public SharedFileInfo getFileAt(int row) {
            return fileList.get(row);
        }

        @Override
        public int getRowCount() {
            return fileList.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            SharedFileInfo fileInfo = fileList.get(rowIndex);
            if (columnIndex == 0) {
                return fileInfo.getFileName();
            }
            if (columnIndex == 1) {
                return formatSize(fileInfo.getSize());
            }
            if (columnIndex == 2) {
                return fileInfo.getUploader();
            }
            if (columnIndex == 3) {
                return fileInfo.getUploadTime();
            }
            if (columnIndex == 4) {
                return fileInfo.getStatus();
            }
            return "下载";
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 5;
        }
    }

    private static class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() {
            setText("下载");
            ModernUI.styleSecondaryButton(this);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            return this;
        }
    }

    private class DownloadButtonEditor extends javax.swing.DefaultCellEditor {
        private JButton button;
        private int row;

        public DownloadButtonEditor() {
            super(new JTextField());
            button = new JButton("下载");
            ModernUI.styleSecondaryButton(button);
            button.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    fireEditingStopped();
                    int modelRow = fileTable.convertRowIndexToModel(row);
                    downloadFile(tableModel.getFileAt(modelRow));
                }
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            this.row = row;
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            return "下载";
        }
    }
}
