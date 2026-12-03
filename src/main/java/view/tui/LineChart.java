package view.tui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JPanel;

/**
 * A price chart in the terminal style: dotted gridlines, a line with a faint fill under it, a
 * price axis on the right, dates underneath, and optional peak and dip markers, a dashed second
 * series, dashed reference lines and a labelled target line.
 *
 * <p>It only draws the numbers it is given; it does no calculation beyond scaling them to fit.
 */
public class LineChart extends JPanel {

  private static final int AXIS_WIDTH = 64;
  private static final int DATE_HEIGHT = 22;
  private static final int PAD = 18;

  private List<Double> values = new ArrayList<>();
  private List<Double> second = new ArrayList<>();
  private List<String> dateLabels = new ArrayList<>();
  private Color lineColor = Theme.ACCENT;
  private Color secondColor = Theme.MUTED;
  private List<Double> referenceLines = new ArrayList<>();
  private Double targetLine;
  private String targetLabel = "";
  private int cursor = -1;
  private String cursorLabel = "";
  private Color cursorColor = Theme.ACCENT;
  private boolean fillArea = true;
  private boolean markExtremes;
  private final String emptyMessage;

  /**
   * Creates an empty chart.
   *
   * @param emptyMessage the text shown while there is nothing to draw
   */
  public LineChart(String emptyMessage) {
    this.emptyMessage = emptyMessage;
    setPreferredSize(new Dimension(600, 300));
    setOpaque(false);
    setFont(Theme.font(11f, false));
  }

  /**
   * Shows one series.
   *
   * @param dateLabels the date of each value as text, oldest first; may be empty
   * @param values the values, the same length as {@code dateLabels}
   * @param color the line colour
   */
  public void setSeries(List<String> dateLabels, List<Double> values, Color color) {
    this.dateLabels = new ArrayList<>(dateLabels);
    this.values = new ArrayList<>(values);
    this.second = new ArrayList<>();
    this.lineColor = color;
    repaint();
  }

  /**
   * Adds a dashed second series drawn over the first, e.g. a benchmark.
   *
   * @param values the values, the same length as the first series
   */
  public void setSecondSeries(List<Double> values) {
    this.second = new ArrayList<>(values);
    repaint();
  }

  /**
   * Changes the colour of the dashed second series.
   *
   * @param secondColor the colour; the default is the muted text colour
   */
  public void setSecondColor(Color secondColor) {
    this.secondColor = secondColor;
    repaint();
  }

  /**
   * Draws a dashed horizontal line at each value, e.g. 0 and ±2 on a z-score chart. The value
   * axis always stretches to include them.
   *
   * @param values where to draw the lines
   */
  public void setReferenceLines(List<Double> values) {
    this.referenceLines = new ArrayList<>(values);
    repaint();
  }

  /**
   * Draws a dashed accent line at a price with a tag naming it, e.g. a price alert's target. The
   * value axis stretches to include it.
   *
   * @param value where to draw the line, or null for none
   * @param label the tag's text, e.g. "TARGET $85.00"
   */
  public void setTargetLine(Double value, String label) {
    this.targetLine = value;
    this.targetLabel = label == null ? "" : label;
    repaint();
  }

  /**
   * Marks one point of the series with a dot and a tag, e.g. the day a replay is on. The line
   * after it is drawn greyed out, as not reached yet.
   *
   * @param index the point to mark, or -1 for none
   * @param label the tag's text, e.g. "DAY 53 $83.28"
   * @param color the dot and tag colour
   */
  public void setCursor(int index, String label, Color color) {
    this.cursor = index;
    this.cursorLabel = label == null ? "" : label;
    this.cursorColor = color;
    repaint();
  }

  /**
   * Turns the faint fill under the main line on or off.
   *
   * @param fillArea true to fill under the line (the default)
   */
  public void setFillArea(boolean fillArea) {
    this.fillArea = fillArea;
    repaint();
  }

  /**
   * Turns the peak and dip markers on or off.
   *
   * @param markExtremes true to label the highest and lowest values
   */
  public void setMarkExtremes(boolean markExtremes) {
    this.markExtremes = markExtremes;
    repaint();
  }

  @Override
  protected void paintComponent(Graphics graphics) {
    final Graphics2D g = (Graphics2D) graphics.create();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(
        RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setFont(getFont());
    final int plotW = getWidth() - AXIS_WIDTH;
    final int plotH = getHeight() - DATE_HEIGHT;

    g.setStroke(
        new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f,
            new float[] {2f, 5f}, 0f));
    g.setColor(Theme.GRID);
    for (int i = 0; i < 4; i++) {
      final int y = PAD + i * (plotH - 2 * PAD) / 3;
      g.drawLine(0, y, plotW, y);
    }

    if (values.size() < 2) {
      g.setColor(Theme.MUTED);
      final FontMetrics fm = g.getFontMetrics();
      final String text = emptyMessage == null ? "" : emptyMessage;
      g.drawString(text, (plotW - fm.stringWidth(text)) / 2, plotH / 2);
      g.dispose();
      return;
    }

    double min = Double.MAX_VALUE;
    double max = -Double.MAX_VALUE;
    for (List<Double> series : List.of(values, second, referenceLines)) {
      for (double v : series) {
        min = Math.min(min, v);
        max = Math.max(max, v);
      }
    }
    double axisMin = min;
    double axisMax = max;
    if (targetLine != null) {
      axisMin = Math.min(axisMin, targetLine);
      axisMax = Math.max(axisMax, targetLine);
    }
    final double margin = (axisMax - axisMin) * 0.08 + 1e-9;
    final double lo = axisMin - margin;
    final double hi = axisMax + margin;

    g.setStroke(
        new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f,
            new float[] {4f, 4f}, 0f));
    g.setColor(Theme.DISABLED);
    for (double reference : referenceLines) {
      final int y = (int) Math.round(toY(reference, plotH, lo, hi));
      g.drawLine(0, y, plotW, y);
    }

    // With a cursor, only the part up to it is drawn in colour; the rest is greyed out.
    final boolean hasCursor = cursor >= 0 && cursor < values.size();
    final int reached = hasCursor ? cursor : values.size() - 1;
    final Path2D.Double line = path(values, 0, reached, plotW, plotH, lo, hi);
    if (fillArea) {
      final Path2D.Double area = (Path2D.Double) line.clone();
      area.lineTo(toX(reached, plotW), plotH);
      area.lineTo(0, plotH);
      area.closePath();
      g.setColor(Theme.alpha(lineColor, 26));
      g.fill(area);
    }
    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    if (hasCursor && reached < values.size() - 1) {
      g.setColor(Theme.DISABLED);
      g.draw(path(values, reached, values.size() - 1, plotW, plotH, lo, hi));
    }
    g.setColor(lineColor);
    g.draw(line);

    if (second.size() == values.size()) {
      g.setStroke(
          new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f,
              new float[] {6f, 4f}, 0f));
      g.setColor(secondColor);
      g.draw(path(second, 0, second.size() - 1, plotW, plotH, lo, hi));
    }

    g.setColor(Theme.MUTED);
    final FontMetrics fm = g.getFontMetrics();
    for (int i = 0; i < 4; i++) {
      final int y = PAD + i * (plotH - 2 * PAD) / 3;
      final double price = hi - (hi - lo) * i / 3.0;
      final String text = String.format(Locale.US, "%.2f", price);
      g.drawString(text, getWidth() - fm.stringWidth(text), y + fm.getAscent() / 2);
    }
    if (dateLabels.size() == values.size()) {
      final String first = dateLabels.get(0);
      final String mid = dateLabels.get(dateLabels.size() / 2);
      final String last = dateLabels.get(dateLabels.size() - 1);
      final int baseline = getHeight() - 4;
      g.drawString(first, 0, baseline);
      g.drawString(mid, (plotW - fm.stringWidth(mid)) / 2, baseline);
      g.drawString(last, plotW - fm.stringWidth(last), baseline);
    }

    if (markExtremes) {
      final int peak = values.indexOf(max);
      final int dip = values.indexOf(min);
      if (peak >= 0) {
        marker(g, toX(peak, plotW), toY(max, plotH, lo, hi), "PEAK", max, Theme.UP, true);
      }
      if (dip >= 0) {
        marker(g, toX(dip, plotW), toY(min, plotH, lo, hi), "DIP", min, Theme.DOWN, false);
      }
    }
    if (targetLine != null) {
      drawTargetLine(g, plotW, (int) Math.round(toY(targetLine, plotH, lo, hi)));
    }
    if (hasCursor) {
      drawCursor(g, toX(cursor, plotW), toY(values.get(cursor), plotH, lo, hi), plotH);
    }
    g.dispose();
  }

  /** Draws the target line across the plot, with its tag at the left end. */
  private void drawTargetLine(Graphics2D g, int plotW, int y) {
    g.setStroke(
        new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f,
            new float[] {6f, 4f}, 0f));
    g.setColor(Theme.ACCENT);
    g.drawLine(0, y, plotW, y);
    if (targetLabel.isEmpty()) {
      return;
    }
    final FontMetrics fm = g.getFontMetrics();
    final int padX = 6;
    final int tagW = fm.stringWidth(targetLabel) + 2 * padX;
    final int tagH = fm.getHeight() + 4;
    final int tagX = 8;
    final int tagY = y - tagH / 2;
    g.setColor(Theme.BG);
    g.fillRect(tagX, tagY, tagW, tagH);
    g.setStroke(new BasicStroke(1f));
    g.setColor(Theme.ACCENT);
    g.drawRect(tagX, tagY, tagW, tagH);
    g.drawString(targetLabel, tagX + padX, tagY + 2 + fm.getAscent());
  }

  /** Draws a faint vertical guide, a filled dot on the line, and the cursor's tag above it. */
  private void drawCursor(Graphics2D g, double x, double y, int plotH) {
    final int cx = (int) Math.round(x);
    final int cy = (int) Math.round(y);
    g.setStroke(new BasicStroke(1f));
    g.setColor(Theme.alpha(cursorColor, 90));
    g.drawLine(cx, PAD, cx, plotH);
    g.setColor(Theme.alpha(cursorColor, 60));
    g.fillOval(cx - 10, cy - 10, 20, 20);
    g.setColor(cursorColor);
    g.fillOval(cx - 5, cy - 5, 10, 10);
    g.setColor(Theme.BG);
    g.setStroke(new BasicStroke(2f));
    g.drawOval(cx - 5, cy - 5, 10, 10);
    if (cursorLabel.isEmpty()) {
      return;
    }
    final FontMetrics fm = g.getFontMetrics();
    final int w = fm.stringWidth(cursorLabel) + 12;
    final int h = fm.getHeight() + 4;
    final int left = Math.max(0, Math.min(cx - w / 2, getWidth() - AXIS_WIDTH - w));
    final int top = Math.max(0, cy - 16 - h);
    g.setColor(cursorColor);
    g.fillRect(left, top, w, h);
    g.setColor(Theme.BG);
    g.drawString(cursorLabel, left + 6, top + fm.getAscent() + 2);
  }

  /** Builds the line through points {@code from} to {@code to} of a series, inclusive. */
  private Path2D.Double path(
      List<Double> series, int from, int to, int plotW, int plotH, double lo, double hi) {
    final Path2D.Double path = new Path2D.Double();
    for (int i = from; i <= to; i++) {
      final double x = toX(i, plotW);
      final double y = toY(series.get(i), plotH, lo, hi);
      if (i == from) {
        path.moveTo(x, y);
      } else {
        path.lineTo(x, y);
      }
    }
    return path;
  }

  private double toX(int index, int plotW) {
    return index * (double) plotW / (values.size() - 1);
  }

  private double toY(double value, int plotH, double lo, double hi) {
    return PAD + (1 - (value - lo) / (hi - lo)) * (plotH - 2 * PAD);
  }

  private void marker(
      Graphics2D g, double x, double y, String name, double value, Color ring, boolean above) {
    g.setStroke(new BasicStroke(2f));
    g.setColor(Theme.BG);
    g.fillOval((int) x - 5, (int) y - 5, 10, 10);
    g.setColor(ring);
    g.drawOval((int) x - 5, (int) y - 5, 10, 10);

    final String text = String.format(Locale.US, "%s $%.2f", name, value);
    final FontMetrics fm = g.getFontMetrics();
    final int w = fm.stringWidth(text) + 12;
    final int h = fm.getHeight() + 4;
    int left = (int) x - w / 2;
    left = Math.max(0, Math.min(left, getWidth() - AXIS_WIDTH - w));
    final int top = above ? (int) y - 10 - h : (int) y + 10;
    g.setColor(Theme.PANEL_HOVER);
    g.fillRect(left, top, w, h);
    g.setStroke(new BasicStroke(1f));
    g.setColor(Theme.BORDER);
    g.drawRect(left, top, w, h);
    g.setColor(Theme.TEXT);
    g.drawString(text, left + 6, top + fm.getAscent() + 2);
  }
}
