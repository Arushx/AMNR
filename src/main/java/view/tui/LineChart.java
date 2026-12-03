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
 * series and dashed reference lines.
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
    final double margin = (max - min) * 0.08 + 1e-9;
    final double lo = min - margin;
    final double hi = max + margin;

    g.setStroke(
        new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f,
            new float[] {4f, 4f}, 0f));
    g.setColor(Theme.DISABLED);
    for (double reference : referenceLines) {
      final int y = (int) Math.round(toY(reference, plotH, lo, hi));
      g.drawLine(0, y, plotW, y);
    }

    final Path2D.Double line = path(values, plotW, plotH, lo, hi);
    if (fillArea) {
      final Path2D.Double area = (Path2D.Double) line.clone();
      area.lineTo(plotW, plotH);
      area.lineTo(0, plotH);
      area.closePath();
      g.setColor(Theme.alpha(lineColor, 26));
      g.fill(area);
    }
    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    g.setColor(lineColor);
    g.draw(line);

    if (second.size() == values.size()) {
      g.setStroke(
          new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f,
              new float[] {6f, 4f}, 0f));
      g.setColor(secondColor);
      g.draw(path(second, plotW, plotH, lo, hi));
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
    g.dispose();
  }

  private Path2D.Double path(List<Double> series, int plotW, int plotH, double lo, double hi) {
    final Path2D.Double path = new Path2D.Double();
    for (int i = 0; i < series.size(); i++) {
      final double x = toX(i, plotW);
      final double y = toY(series.get(i), plotH, lo, hi);
      if (i == 0) {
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
