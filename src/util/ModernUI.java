package util;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 统一的现代化界面样式工具。
 */
public class ModernUI {

    public static final Color PAGE_BACKGROUND = new Color(244, 249, 255);
    public static final Color SIDE_BACKGROUND = new Color(239, 248, 255);
    public static final Color CARD_BACKGROUND = Color.WHITE;
    public static final Color PRIMARY = new Color(40, 124, 246);
    public static final Color PRIMARY_LIGHT = new Color(226, 240, 255);
    public static final Color BORDER = new Color(219, 230, 242);
    public static final Color TEXT = new Color(25, 37, 58);
    public static final Color SUB_TEXT = new Color(100, 116, 139);
    public static final Color GREEN = new Color(22, 178, 118);

    public static Font font(int style, int size) {
        return new Font("微软雅黑", style, size);
    }

    public static void stylePrimaryButton(JButton button) {
        button.setFont(font(Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(PRIMARY);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    public static void styleSecondaryButton(JButton button) {
        button.setFont(font(Font.BOLD, 14));
        button.setForeground(PRIMARY);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    public static void styleTextField(JTextField textField) {
        textField.setFont(font(Font.PLAIN, 14));
        textField.setForeground(TEXT);
        textField.setBackground(Color.WHITE);
        textField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)
        ));
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(48);
        table.setFont(font(Font.PLAIN, 13));
        table.getTableHeader().setFont(font(Font.BOLD, 13));
        table.getTableHeader().setBackground(new Color(248, 251, 255));
        table.getTableHeader().setForeground(SUB_TEXT);
        table.setForeground(TEXT);
        table.setGridColor(new Color(235, 241, 248));
        table.setSelectionBackground(PRIMARY_LIGHT);
        table.setSelectionForeground(TEXT);
        table.setShowVerticalLines(false);
    }

    public static class RoundedPanel extends JPanel {
        private int arc;
        private Color color;

        public RoundedPanel(int arc, Color color) {
            this.arc = arc;
            this.color = color;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class RoundedButton extends JButton {
        private Color backgroundColor;
        private Color textColor;

        public RoundedButton(String text, Color backgroundColor, Color textColor) {
            super(text);
            this.backgroundColor = backgroundColor;
            this.textColor = textColor;
            setFont(font(Font.BOLD, 14));
            setForeground(textColor);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(backgroundColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
