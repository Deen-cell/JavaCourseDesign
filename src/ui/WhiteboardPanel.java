package ui;

import model.DrawShape;
import util.ModernUI;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 绘图白板页面。
 * 支持画笔、颜色、粗细、橡皮擦、撤销、清空、形状、文字和保存 PNG。
 */
public class WhiteboardPanel extends JPanel {

    private DrawingCanvas canvas;
    private Color currentColor;
    private int currentStrokeWidth;
    private String currentTool;
    private JButton colorButton;
    private JLabel strokeLabel;

    public WhiteboardPanel() {
        currentColor = Color.BLACK;
        currentStrokeWidth = 3;
        currentTool = DrawShape.PENCIL;

        setLayout(new BorderLayout(0, 10));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(22, 22, 22, 22));

        canvas = new DrawingCanvas();
        JPanel northPanel = new JPanel(new BorderLayout(0, 14));
        northPanel.setOpaque(false);
        JLabel titleLabel = new JLabel("白板");
        titleLabel.setFont(ModernUI.font(Font.BOLD, 24));
        titleLabel.setForeground(ModernUI.TEXT);
        northPanel.add(titleLabel, BorderLayout.NORTH);
        northPanel.add(createToolPanel(), BorderLayout.CENTER);
        add(northPanel, BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
    }

    private JPanel createToolPanel() {
        ModernUI.RoundedPanel panel = new ModernUI.RoundedPanel(16, new Color(248, 251, 255));
        panel.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

        panel.add(createToolButton("画笔", DrawShape.PENCIL));
        panel.add(createToolButton("橡皮擦", DrawShape.ERASER));
        panel.add(createToolButton("直线", DrawShape.LINE));
        panel.add(createToolButton("矩形", DrawShape.RECTANGLE));
        panel.add(createToolButton("圆形", DrawShape.OVAL));
        panel.add(createToolButton("文字", DrawShape.TEXT));

        colorButton = new JButton("颜色");
        colorButton.setFont(ModernUI.font(Font.PLAIN, 13));
        colorButton.setBackground(currentColor);
        colorButton.setForeground(Color.WHITE);
        colorButton.setFocusPainted(false);
        colorButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chooseColor();
            }
        });
        panel.add(colorButton);

        strokeLabel = new JLabel("粗细: " + currentStrokeWidth);
        strokeLabel.setFont(ModernUI.font(Font.PLAIN, 13));
        strokeLabel.setForeground(ModernUI.SUB_TEXT);
        panel.add(strokeLabel);

        JSlider strokeSlider = new JSlider(1, 20, currentStrokeWidth);
        strokeSlider.setPreferredSize(new Dimension(120, 36));
        strokeSlider.setOpaque(false);
        strokeSlider.addChangeListener(e -> {
            currentStrokeWidth = strokeSlider.getValue();
            strokeLabel.setText("粗细: " + currentStrokeWidth);
        });
        panel.add(strokeSlider);

        JButton undoButton = new JButton("撤销");
        ModernUI.styleSecondaryButton(undoButton);
        undoButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                canvas.undo();
            }
        });
        panel.add(undoButton);

        JButton clearButton = new JButton("清空");
        ModernUI.styleSecondaryButton(clearButton);
        clearButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                canvas.clear();
            }
        });
        panel.add(clearButton);

        JButton saveButton = new ModernUI.RoundedButton("保存PNG", ModernUI.PRIMARY, Color.WHITE);
        saveButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                saveAsPng();
            }
        });
        panel.add(saveButton);

        return panel;
    }

    private JButton createToolButton(String text, final String tool) {
        JButton button = new JButton(text);
        ModernUI.styleSecondaryButton(button);
        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                currentTool = tool;
                canvas.setCursor(new Cursor(DrawShape.TEXT.equals(tool) ? Cursor.TEXT_CURSOR : Cursor.CROSSHAIR_CURSOR));
            }
        });
        return button;
    }

    private void chooseColor() {
        Color selectedColor = JColorChooser.showDialog(this, "选择画笔颜色", currentColor);
        if (selectedColor != null) {
            currentColor = selectedColor;
            colorButton.setBackground(currentColor);
            colorButton.setForeground(isDarkColor(currentColor) ? Color.WHITE : Color.BLACK);
        }
    }

    private boolean isDarkColor(Color color) {
        int value = color.getRed() + color.getGreen() + color.getBlue();
        return value < 380;
    }

    private void saveAsPng() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter("PNG 图片", "png"));
        int result = fileChooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = fileChooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".png")) {
            file = new File(file.getParentFile(), file.getName() + ".png");
        }

        try {
            BufferedImage image = new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            canvas.paint(g2);
            g2.dispose();
            ImageIO.write(image, "png", file);
            JOptionPane.showMessageDialog(this, "保存成功：" + file.getAbsolutePath());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "保存失败：" + e.getMessage());
        }
    }

    /**
     * 自定义绘图画布。
     */
    private class DrawingCanvas extends JPanel {
        private List<DrawShape> shapeList;
        private DrawShape currentShape;

        public DrawingCanvas() {
            shapeList = new ArrayList<DrawShape>();
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createLineBorder(ModernUI.BORDER));
            setCursor(new Cursor(Cursor.CROSSHAIR_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    handleMousePressed(e);
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    handleMouseReleased(e);
                }
            });

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) {
                    handleMouseDragged(e);
                }
            });
        }

        private void handleMousePressed(MouseEvent e) {
            if (DrawShape.TEXT.equals(currentTool)) {
                addText(e.getPoint());
                return;
            }

            Color drawColor = DrawShape.ERASER.equals(currentTool) ? Color.WHITE : currentColor;
            currentShape = new DrawShape(currentTool, drawColor, currentStrokeWidth);
            currentShape.setStartPoint(e.getPoint());
            currentShape.setEndPoint(e.getPoint());
            currentShape.addPoint(e.getPoint());
            shapeList.add(currentShape);
            repaint();
        }

        private void handleMouseDragged(MouseEvent e) {
            if (currentShape == null) {
                return;
            }

            if (DrawShape.PENCIL.equals(currentShape.getType()) || DrawShape.ERASER.equals(currentShape.getType())) {
                currentShape.addPoint(e.getPoint());
            } else {
                currentShape.setEndPoint(e.getPoint());
            }
            repaint();
        }

        private void handleMouseReleased(MouseEvent e) {
            if (currentShape != null) {
                currentShape.setEndPoint(e.getPoint());
                currentShape = null;
                repaint();
            }
        }

        private void addText(Point point) {
            JTextField textField = new JTextField();
            textField.setHorizontalAlignment(SwingConstants.LEFT);
            int result = JOptionPane.showConfirmDialog(this, textField, "输入文字", JOptionPane.OK_CANCEL_OPTION);
            if (result == JOptionPane.OK_OPTION) {
                String text = textField.getText();
                if (text != null && text.trim().length() > 0) {
                    DrawShape textShape = new DrawShape(DrawShape.TEXT, currentColor, currentStrokeWidth);
                    textShape.setStartPoint(point);
                    textShape.setText(text.trim());
                    shapeList.add(textShape);
                    repaint();
                }
            }
        }

        public void undo() {
            if (shapeList.size() > 0) {
                shapeList.remove(shapeList.size() - 1);
                repaint();
            }
        }

        public void clear() {
            int result = JOptionPane.showConfirmDialog(this, "确定要清空画布吗？", "清空画布", JOptionPane.YES_NO_OPTION);
            if (result == JOptionPane.YES_OPTION) {
                shapeList.clear();
                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            for (int i = 0; i < shapeList.size(); i++) {
                drawShape(g2, shapeList.get(i));
            }

            g2.dispose();
        }

        private void drawShape(Graphics2D g2, DrawShape shape) {
            g2.setColor(shape.getColor());
            g2.setStroke(new BasicStroke(shape.getStrokeWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            if (DrawShape.PENCIL.equals(shape.getType()) || DrawShape.ERASER.equals(shape.getType())) {
                drawFreeLine(g2, shape);
                return;
            }

            if (DrawShape.LINE.equals(shape.getType())) {
                drawLine(g2, shape);
                return;
            }

            if (DrawShape.RECTANGLE.equals(shape.getType())) {
                drawRectangle(g2, shape);
                return;
            }

            if (DrawShape.OVAL.equals(shape.getType())) {
                drawOval(g2, shape);
                return;
            }

            if (DrawShape.TEXT.equals(shape.getType())) {
                drawText(g2, shape);
            }
        }

        private void drawFreeLine(Graphics2D g2, DrawShape shape) {
            List<Point> points = shape.getPoints();
            for (int i = 1; i < points.size(); i++) {
                Point p1 = points.get(i - 1);
                Point p2 = points.get(i);
                g2.drawLine(p1.x, p1.y, p2.x, p2.y);
            }
        }

        private void drawLine(Graphics2D g2, DrawShape shape) {
            Point start = shape.getStartPoint();
            Point end = shape.getEndPoint();
            if (start != null && end != null) {
                g2.drawLine(start.x, start.y, end.x, end.y);
            }
        }

        private void drawRectangle(Graphics2D g2, DrawShape shape) {
            Point start = shape.getStartPoint();
            Point end = shape.getEndPoint();
            if (start != null && end != null) {
                int x = Math.min(start.x, end.x);
                int y = Math.min(start.y, end.y);
                int width = Math.abs(start.x - end.x);
                int height = Math.abs(start.y - end.y);
                g2.drawRect(x, y, width, height);
            }
        }

        private void drawOval(Graphics2D g2, DrawShape shape) {
            Point start = shape.getStartPoint();
            Point end = shape.getEndPoint();
            if (start != null && end != null) {
                int x = Math.min(start.x, end.x);
                int y = Math.min(start.y, end.y);
                int width = Math.abs(start.x - end.x);
                int height = Math.abs(start.y - end.y);
                g2.drawOval(x, y, width, height);
            }
        }

        private void drawText(Graphics2D g2, DrawShape shape) {
            Point start = shape.getStartPoint();
            if (start != null) {
                g2.setFont(new Font("微软雅黑", Font.BOLD, Math.max(12, shape.getStrokeWidth() + 12)));
                g2.drawString(shape.getText(), start.x, start.y);
            }
        }
    }
}
