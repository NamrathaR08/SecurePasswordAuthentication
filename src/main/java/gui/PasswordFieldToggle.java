package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Path2D;

final class PasswordFieldToggle {
    private PasswordFieldToggle() {}

    static JPanel wrap(JPasswordField passwordField) {
        JPanel panel = new JPanel(new BorderLayout(4, 0));
        char echoChar = passwordField.getEchoChar();
        JToggleButton toggle = new JToggleButton(new EyeIcon());
        toggle.setMargin(new Insets(2, 4, 2, 4));
        toggle.setBorder(new EmptyBorder(2, 4, 2, 4));
        toggle.setToolTipText("Show password");
        toggle.getAccessibleContext().setAccessibleName("Show password");
        toggle.addActionListener(event -> {
            boolean visible = toggle.isSelected();
            passwordField.setEchoChar(visible ? (char) 0 : echoChar);
            String description = visible ? "Hide password" : "Show password";
            toggle.setToolTipText(description);
            toggle.getAccessibleContext().setAccessibleName(description);
        });
        panel.add(passwordField, BorderLayout.CENTER);
        panel.add(toggle, BorderLayout.EAST);
        return panel;
    }

    private static final class EyeIcon implements Icon {
        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(component.getForeground());
            g.setStroke(new BasicStroke(1.3f));
            Path2D eye = new Path2D.Double();
            eye.moveTo(1, 7);
            eye.curveTo(4, 2, 12, 2, 15, 7);
            eye.curveTo(12, 12, 4, 12, 1, 7);
            g.draw(eye);
            g.fillOval(6, 5, 4, 4);
            g.dispose();
        }
    }
}
