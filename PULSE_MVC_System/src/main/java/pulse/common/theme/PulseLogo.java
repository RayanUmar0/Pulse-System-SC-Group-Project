package pulse.common.theme;

import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;

/** The PULSE mark: a rounded PRIMARY square with a white heartbeat line. Drawn in code, no image file. */
public class PulseLogo extends JComponent {
    private final int size;

    public PulseLogo(int size) {
        this.size = size;
        Dimension d = new Dimension(size, size);
        setPreferredSize(d);
        setMinimumSize(d);
        setMaximumSize(d);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Theme.PRIMARY);
        g.fillRoundRect(0, 0, size, size, size / 3, size / 3);
        g.setColor(Theme.TEXT_ON_DARK);
        g.setStroke(new BasicStroke(Math.max(2f, size / 14f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        float s = size;
        int[] x = { (int) (s * .16), (int) (s * .36), (int) (s * .45), (int) (s * .56), (int) (s * .65), (int) (s * .84) };
        int[] y = { (int) (s * .54), (int) (s * .54), (int) (s * .28), (int) (s * .76), (int) (s * .54), (int) (s * .54) };
        g.drawPolyline(x, y, x.length);
        g.dispose();
    }
}
