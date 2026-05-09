package model;

import java.awt.Color;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

/**
 * 白板中的一个图形对象。
 * 自由画笔使用 points 保存轨迹，其他图形使用 startPoint 和 endPoint。
 */
public class DrawShape {

    public static final String PENCIL = "PENCIL";
    public static final String ERASER = "ERASER";
    public static final String LINE = "LINE";
    public static final String RECTANGLE = "RECTANGLE";
    public static final String OVAL = "OVAL";
    public static final String TEXT = "TEXT";

    private String type;
    private Color color;
    private int strokeWidth;
    private Point startPoint;
    private Point endPoint;
    private List<Point> points;
    private String text;

    public DrawShape(String type, Color color, int strokeWidth) {
        this.type = type;
        this.color = color;
        this.strokeWidth = strokeWidth;
        this.points = new ArrayList<Point>();
        this.text = "";
    }

    public String getType() {
        return type;
    }

    public Color getColor() {
        return color;
    }

    public int getStrokeWidth() {
        return strokeWidth;
    }

    public Point getStartPoint() {
        return startPoint;
    }

    public void setStartPoint(Point startPoint) {
        this.startPoint = startPoint;
    }

    public Point getEndPoint() {
        return endPoint;
    }

    public void setEndPoint(Point endPoint) {
        this.endPoint = endPoint;
    }

    public List<Point> getPoints() {
        return points;
    }

    public void addPoint(Point point) {
        points.add(point);
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
