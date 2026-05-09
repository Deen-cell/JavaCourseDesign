package util;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;

/**
 * 主题颜色管理器。
 * 所有主题颜色统一放在这里。
 */
public class ThemeManager {

    public static final String LIGHT = "浅色主题";
    public static final String DARK = "深色主题";
    public static final String BLUE = "蓝色主题";
    public static final String WECHAT = "微信绿色主题";

    private static String currentTheme = LIGHT;
    private static Color backgroundColor = new Color(226, 242, 255);
    private static Color panelColor = Color.WHITE;
    private static Color cardColor = Color.WHITE;
    private static Color buttonColor = new Color(82, 158, 222);
    private static Color textColor = new Color(31, 45, 60);

    public static void setTheme(String themeName) {
        currentTheme = themeName;

        if (DARK.equals(themeName)) {
            backgroundColor = new Color(43, 48, 56);
            panelColor = new Color(55, 61, 70);
            cardColor = new Color(64, 71, 82);
            buttonColor = new Color(96, 125, 139);
            textColor = new Color(238, 242, 245);
        } else if (BLUE.equals(themeName)) {
            backgroundColor = new Color(219, 238, 255);
            panelColor = new Color(235, 247, 255);
            cardColor = Color.WHITE;
            buttonColor = new Color(60, 145, 220);
            textColor = new Color(20, 70, 120);
        } else if (WECHAT.equals(themeName)) {
            backgroundColor = new Color(226, 246, 232);
            panelColor = new Color(242, 252, 245);
            cardColor = Color.WHITE;
            buttonColor = new Color(26, 173, 25);
            textColor = new Color(30, 75, 45);
        } else {
            backgroundColor = new Color(226, 242, 255);
            panelColor = new Color(241, 248, 255);
            cardColor = Color.WHITE;
            buttonColor = new Color(82, 158, 222);
            textColor = new Color(31, 92, 145);
        }
    }

    public static String getCurrentTheme() {
        return currentTheme;
    }

    public static Color getBackgroundColor() {
        return backgroundColor;
    }

    public static Color getPanelColor() {
        return panelColor;
    }

    public static Color getCardColor() {
        return cardColor;
    }

    public static Color getButtonColor() {
        return buttonColor;
    }

    public static Color getTextColor() {
        return textColor;
    }

    public static void applyTheme(Component component) {
        if (component == null) {
            return;
        }

        if (component instanceof JButton) {
            JButton button = (JButton) component;
            button.setBackground(buttonColor);
            button.setForeground(Color.WHITE);
        } else if (component instanceof JTextField) {
            component.setBackground(cardColor);
            component.setForeground(textColor);
        } else if (component instanceof JTable) {
            component.setBackground(cardColor);
            component.setForeground(textColor);
        } else if (component instanceof JLabel) {
            component.setForeground(textColor);
        } else if (component instanceof JScrollPane) {
            component.setBackground(backgroundColor);
        } else if (component instanceof JPanel) {
            component.setBackground(panelColor);
        } else {
            component.setBackground(backgroundColor);
        }

        if (component instanceof Container) {
            Component[] children = ((Container) component).getComponents();
            for (int i = 0; i < children.length; i++) {
                applyTheme(children[i]);
            }
        }
    }
}
