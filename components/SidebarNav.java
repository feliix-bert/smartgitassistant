package com.mycompany.smartgitassistant.components;

import com.mycompany.smartgitassistant.ui.Theme;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Sidebar navigation component
 */
public class SidebarNav extends JPanel {

    private int selected = 0;
    private Consumer<Integer> onSelect;
    private final List<SideNavBtn> btns = new ArrayList<>();

    public SidebarNav() {
        setBackground(Theme.BG_DARKEST);
        setPreferredSize(new Dimension(72, 0));
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        buildHeader();
    }

    private void buildHeader() {
        JPanel hdr = new JPanel();
        hdr.setBackground(Theme.BG_DARKEST);
        hdr.setPreferredSize(new Dimension(72, 56));
        hdr.setMaximumSize(new Dimension(72, 56));
        hdr.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        hdr.setLayout(new GridBagLayout());
        JLabel logo = new JLabel("⎇");
        logo.setFont(new Font("Segoe UI Emoji", Font.BOLD, 24));
        logo.setForeground(Theme.ACCENT_BLUE);
        hdr.add(logo);
        add(hdr);
        add(Box.createRigidArea(new Dimension(0, 6)));
    }

    public void addNav(String emoji, String tooltip, int index) {
        SideNavBtn btn = new SideNavBtn(emoji, tooltip, index);
        btns.add(btn);
        add(btn);
        add(Box.createRigidArea(new Dimension(0, 4)));
    }

    public void setOnSelect(Consumer<Integer> cb) {
        this.onSelect = cb;
    }

    public void setSelected(int idx) {
        selected = idx;
        for (SideNavBtn b : btns) b.repaint();
    }

    private class SideNavBtn extends JPanel {
        private final int index;
        private final String emoji;
        private boolean hovered;

        SideNavBtn(String emoji, String tooltip, int index) {
            this.emoji = emoji;
            this.index = index;
            setBackground(Theme.BG_DARKEST);
            setPreferredSize(new Dimension(72, 56));
            setMaximumSize(new Dimension(72, 56));
            setToolTipText(tooltip);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
                public void mouseClicked(MouseEvent e) {
                    selected = index;
                    if (onSelect != null) onSelect.accept(index);
                    for (SideNavBtn b : btns) b.repaint();
                }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            boolean isSelected = selected == index;

            if (isSelected) {
                g2.setColor(Theme.ACCENT_BLUE);
                g2.fillRect(0, 10, 3, getHeight() - 20);
                g2.setColor(new Color(0x58, 0xA6, 0xFF, 20));
                g2.fillRoundRect(6, 6, getWidth() - 12, getHeight() - 12, 10, 10);
            } else if (hovered) {
                g2.setColor(Theme.BG_HOVER);
                g2.fillRoundRect(6, 6, getWidth() - 12, getHeight() - 12, 10, 10);
            }

            g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
            FontMetrics fm = g2.getFontMetrics();
            int ex = (getWidth() - fm.stringWidth(emoji)) / 2;
            int ey = getHeight() / 2 - fm.getHeight() / 2 + fm.getAscent();
            g2.setColor(isSelected ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
            g2.drawString(emoji, ex, ey - 6);
            g2.dispose();
        }
    }
}
