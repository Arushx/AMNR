package view.tui;

import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.List;
import java.util.Locale;
import javax.swing.JPanel;

/**
 * A scatter chart of two equally long series in the terminal style: axes through zero, one dot per
 * pair of values, and a best-fit line. Both axes use the same symmetric scale, so a 45° fit line
 * means the two series move one for one.
 *
 * <p>It only draws the numbers it is given; the best-fit line is the only thing it calculates, and
 * only to draw it. The scale and the line are worked out once per data set, not on every repaint.
 */
public class ScatterChart extends JPanel {

  private static final int PAD = 16;
  private static final double DOT = 5;

  private double[] xs = new double[0];
  private double[] ys = new double[0];
  private double halfRange;
  private double slope;
  private double intercept;
  private boolean hasFit;
  private final String emptyMessage;

  /**
   * Creates an empty chart.
   *
   * @param emptyMessage the text shown while there is nothing to draw
   */
  public ScatterChart(String emptyMessage) {
    this.emptyMessage = emptyMessage;
    setPreferredSize(new Dimension(320, 320));
    setOpaque(false);
    setFont(Theme.font(11f, false));
  }

  /**
   * Shows the points (x[i], y[i]). Lists of different lengths are cut to the shorter one.
   *
   * @param x the horizontal values, e.g. the first stock's daily returns
   * @param y the vertical values, e.g. the second stock's daily returns
   */
  public void setPoints(List<Double> x, List<Double> y) {
    final int n = Math.min(x.size(), y.size());
    xs = new double[n];
    ys = new double[n];
    double extent = 1e-9;
    for (int i = 0; i < n; i++) {
      xs[i] = x.get(i);
      ys[i] = y.get(i);
      extent = Math.max(extent, Math.max(Math.abs(xs[i]), Math.abs(ys[i])));
    }
    halfRange = extent * 1.1;
    fitLine();
    repaint();
  }

  @Override
  protected void paintComponent(Graphics graphics) {
    final Graphics2D g = (Graphics2D) graphics.create();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(
        RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setFont(getFont());

    final int side = Math.max(1, Math.min(getWidth(), getHeight()) - 2 * PAD);
    final int left = (getWidth() - side) / 2;
    final int top = (getHeight() - side) / 2;
    final double centerX = left + side / 2.0;
    final double centerY = top + side / 2.0;

    g.setColor(Theme.alpha(Theme.BG, 255));
    g.fillRect(left, top, side, side);
    g.setStroke(new BasicStroke(1f));
    g.setColor(Theme.BORDER);
    g.drawRect(left, top, side, side);
    g.setColor(Theme.GRID);
    g.draw(new Line2D.Double(centerX, top, centerX, top + side));
    g.draw(new Line2D.Double(left, centerY, left + side, centerY));

    if (xs.length < 2) {
      g.setColor(Theme.MUTED);
      final FontMetrics fm = g.getFontMetrics();
      final String text = emptyMessage == null ? "" : emptyMessage;
      g.drawString(text, (getWidth() - fm.stringWidth(text)) / 2, (int) centerY - 8);
      g.dispose();
      return;
    }

    final double scale = side / 2.0 / halfRange;

    g.setColor(Theme.alpha(Theme.ACCENT, 110));
    final Ellipse2D.Double dot = new Ellipse2D.Double(0, 0, DOT, DOT);
    for (int i = 0; i < xs.length; i++) {
      dot.x = centerX + xs[i] * scale - DOT / 2;
      dot.y = centerY - ys[i] * scale - DOT / 2;
      g.fill(dot);
    }

    if (hasFit) {
      final Graphics2D clipped = (Graphics2D) g.create();
      clipped.clipRect(left, top, side, side);
      clipped.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      clipped.setColor(Theme.SERIES_B);
      clipped.draw(new Line2D.Double(
          centerX - halfRange * scale, centerY - (intercept - slope * halfRange) * scale,
          centerX + halfRange * scale, centerY - (intercept + slope * halfRange) * scale));
      clipped.dispose();
    }

    g.setColor(Theme.MUTED);
    final String label = String.format(Locale.US, "±%.1f%%", halfRange * 100);
    g.drawString(label, left + 4, top + g.getFontMetrics().getAscent() + 2);
    g.dispose();
  }

  /** Works out the least-squares line y = intercept + slope·x through the points. */
  private void fitLine() {
    final int n = xs.length;
    hasFit = false;
    if (n < 2) {
      return;
    }
    double meanX = 0;
    double meanY = 0;
    for (int i = 0; i < n; i++) {
      meanX += xs[i];
      meanY += ys[i];
    }
    meanX /= n;
    meanY /= n;
    double sxy = 0;
    double sxx = 0;
    for (int i = 0; i < n; i++) {
      sxy += (xs[i] - meanX) * (ys[i] - meanY);
      sxx += (xs[i] - meanX) * (xs[i] - meanX);
    }
    if (sxx == 0) {
      return;
    }
    slope = sxy / sxx;
    intercept = meanY - slope * meanX;
    hasFit = true;
  }
}
