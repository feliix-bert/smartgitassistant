package com.mycompany.smartgitassistant.components;

import com.mycompany.smartgitassistant.ui.Theme;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Custom styled components for Smart Git Assistant
 */
public class GitComponents {

    // ─── Styled Button ───────────────────────────────────────────────────────

    public static class GitButton extends JButton {
        private Color baseColor;
        private Color hoverColor;
        private boolean isHovered = false;
        private int arc = 8;

        public enum Style { PRIMARY, DANGER, SUCCESS, GHOST, WARNING }

        public GitButton(String text, Style style) {
            super(text);
            applyStyle(style);
            setFont(Theme.FONT_BODY);
            setForeground(Theme.TEXT_PRIMARY);
            setBorderPainted(false);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(8, 16, 8, 16));

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) {
                    isHovered = true; repaint();
                }
                @Override public void mouseExited(MouseEvent e) {
                    isHovered = false; repaint();
                }
            });
        }

        private void applyStyle(Style style) {
            switch (style) {
                case PRIMARY -> { baseColor = Theme.ACCENT_BLUE; hoverColor = new Color(0x79, 0xB8, 0xFF); }
                case DANGER  -> { baseColor = Theme.ACCENT_RED; hoverColor = new Color(0xFF, 0x7B, 0x72); }
                case SUCCESS -> { baseColor = Theme.ACCENT_GREEN; hoverColor = new Color(0x56, 0xD3, 0x64); }
                case WARNING -> { baseColor = Theme.ACCENT_ORANGE; hoverColor = new Color(0xFF, 0xD1, 0x66); }
                case GHOST   -> { baseColor = Theme.BG_ELEVATED; hoverColor = Theme.BG_HOVER; }
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg = isHovered ? hoverColor : baseColor;
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), arc, arc));
            g2.setColor(new Color(255, 255, 255, 30));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, arc, arc));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ─── Status Badge ────────────────────────────────────────────────────────

    public static class StatusBadge extends JLabel {
        public StatusBadge(String text, Color color) {
            super(text);
            setFont(Theme.FONT_SMALL);
            setForeground(color);
            setOpaque(true);
            setBackground(new Color(color.getRed(), color.getGreen(), color.getBlue(), 30));
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(color.getRed(), color.getGreen(), color.getBlue(), 80), 1),
                BorderFactory.createEmptyBorder(2, 8, 2, 8)
            ));
        }
    }

    // ─── Dark Text Field ─────────────────────────────────────────────────────

    public static class DarkTextField extends JTextField {
        public DarkTextField(String placeholder) {
            setFont(Theme.FONT_CODE);
            setForeground(Theme.TEXT_PRIMARY);
            setBackground(Theme.BG_DARKEST);
            setCaretColor(Theme.ACCENT_BLUE);
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
            ));
            if (placeholder != null && !placeholder.isEmpty()) {
                setText(placeholder);
                setForeground(Theme.TEXT_MUTED);
                addFocusListener(new FocusAdapter() {
                    @Override public void focusGained(FocusEvent e) {
                        if (getText().equals(placeholder)) {
                            setText("");
                            setForeground(Theme.TEXT_PRIMARY);
                        }
                    }
                    @Override public void focusLost(FocusEvent e) {
                        if (getText().isEmpty()) {
                            setText(placeholder);
                            setForeground(Theme.TEXT_MUTED);
                        }
                    }
                });
            }
        }
    }

    // ─── Dark Text Area ──────────────────────────────────────────────────────

    public static class DarkTextArea extends JTextArea {
        public DarkTextArea() {
            setFont(Theme.FONT_CODE);
            setForeground(Theme.TEXT_PRIMARY);
            setBackground(Theme.BG_DARKEST);
            setCaretColor(Theme.ACCENT_BLUE);
            setLineWrap(true);
            setWrapStyleWord(true);
            setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            setSelectionColor(Theme.BG_SELECTED);
        }
    }

    // ─── Branch Chip ─────────────────────────────────────────────────────────

    public static class BranchChip extends JPanel {
        public BranchChip(String branchName, boolean isCurrent) {
            setLayout(new FlowLayout(FlowLayout.LEFT, 4, 0));
            setOpaque(false);

            JLabel icon = new JLabel(isCurrent ? "◉" : "○");
            icon.setFont(Theme.FONT_SMALL);
            icon.setForeground(isCurrent ? Theme.ACCENT_GREEN : Theme.TEXT_MUTED);

            JLabel name = new JLabel(branchName);
            name.setFont(Theme.FONT_SMALL);
            name.setForeground(isCurrent ? Theme.ACCENT_GREEN : Theme.TEXT_SECONDARY);

            add(icon);
            add(name);
        }
    }

    // ─── Section Header ──────────────────────────────────────────────────────

    public static class SectionHeader extends JPanel {
        public SectionHeader(String title, String subtitle) {
            setLayout(new BorderLayout(8, 0));
            setBackground(Theme.BG_ELEVATED);
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
            ));

            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(Theme.FONT_HEADING);
            titleLabel.setForeground(Theme.TEXT_PRIMARY);

            add(titleLabel, BorderLayout.WEST);

            if (subtitle != null && !subtitle.isEmpty()) {
                JLabel sub = new JLabel(subtitle);
                sub.setFont(Theme.FONT_SMALL);
                sub.setForeground(Theme.TEXT_SECONDARY);
                add(sub, BorderLayout.EAST);
            }
        }
    }

    // ─── Terminal Output Panel ───────────────────────────────────────────────

    public static class TerminalOutput extends JTextPane {
        public TerminalOutput() {
            setFont(Theme.FONT_CODE);
            setBackground(Theme.BG_DARKEST);
            setForeground(Theme.ACCENT_GREEN);
            setEditable(false);
            setCaretColor(Theme.ACCENT_GREEN);
            setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        }

        public void appendLine(String text, Color color) {
            javax.swing.text.StyledDocument doc = getStyledDocument();
            javax.swing.text.SimpleAttributeSet attrs = new javax.swing.text.SimpleAttributeSet();
            javax.swing.text.StyleConstants.setForeground(attrs, color);
            try {
                doc.insertString(doc.getLength(), text + "\n", attrs);
            } catch (javax.swing.text.BadLocationException e) {
                // ignore
            }
            setCaretPosition(doc.getLength());
        }

        public void appendSuccess(String text) { appendLine("✓ " + text, Theme.ACCENT_GREEN); }
        public void appendError(String text)   { appendLine("✗ " + text, Theme.ACCENT_RED); }
        public void appendInfo(String text)    { appendLine("ℹ " + text, Theme.ACCENT_BLUE); }
        public void appendCommand(String text) { appendLine("$ " + text, Theme.ACCENT_PURPLE); }
    }

    // ─── Scrollpane Dark ─────────────────────────────────────────────────────

    public static JScrollPane darkScroll(Component comp) {
        JScrollPane sp = new JScrollPane(comp);
        sp.setBackground(Theme.BG_DARK);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1));
        sp.getViewport().setBackground(Theme.BG_DARKEST);
        sp.getVerticalScrollBar().setBackground(Theme.BG_DARK);
        sp.getHorizontalScrollBar().setBackground(Theme.BG_DARK);
        return sp;
    }
}
