package com.mycompany.smartgitassistant.components;

import com.mycompany.smartgitassistant.ui.Theme;
import com.mycompany.smartgitassistant.core.GitEngine;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.List;
import java.util.ArrayList;

/**
 * Visual Git Branch Graph - draws a beautiful branch tree
 */
public class BranchVisualizer extends JPanel {

    private List<GitEngine.CommitInfo> commits = new ArrayList<>();
    private final int NODE_SIZE = 12;
    private final int ROW_HEIGHT = 44;
    private final int COL_WIDTH = 22;
    private final int LEFT_OFFSET = 30;

    // Color palette for branches
    private final Color[] BRANCH_COLORS = {
        Theme.ACCENT_BLUE,
        Theme.ACCENT_GREEN,
        Theme.ACCENT_PURPLE,
        Theme.ACCENT_ORANGE,
        Theme.ACCENT_CYAN,
        Theme.ACCENT_RED
    };

    public BranchVisualizer() {
        setBackground(Theme.BG_DARKEST);
        setPreferredSize(new Dimension(600, 400));
    }

    public void setCommits(List<GitEngine.CommitInfo> commits) {
        this.commits = commits;
        int preferredH = Math.max(400, commits.size() * ROW_HEIGHT + 40);
        setPreferredSize(new Dimension(600, preferredH));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (commits.isEmpty()) {
            drawEmptyState(g2);
            g2.dispose();
            return;
        }

        drawGrid(g2);

        for (int i = 0; i < commits.size(); i++) {
            GitEngine.CommitInfo ci = commits.get(i);
            int y = 30 + i * ROW_HEIGHT;
            int col = i % 3; // Simple column assignment
            int x = LEFT_OFFSET + col * COL_WIDTH;
            Color color = BRANCH_COLORS[col % BRANCH_COLORS.length];

            // Draw connector line to next commit
            if (i < commits.size() - 1) {
                int nextY = y + ROW_HEIGHT;
                int nextCol = (i + 1) % 3;
                int nextX = LEFT_OFFSET + nextCol * COL_WIDTH;

                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 150));

                if (col == nextCol) {
                    g2.drawLine(x, y + NODE_SIZE / 2, nextX, nextY - NODE_SIZE / 2);
                } else {
                    // Curved merge/branch line
                    CubicCurve2D curve = new CubicCurve2D.Float(
                        x, y + NODE_SIZE / 2,
                        x, y + ROW_HEIGHT / 2,
                        nextX, y + ROW_HEIGHT / 2,
                        nextX, nextY - NODE_SIZE / 2
                    );
                    g2.draw(curve);
                }
            }

            drawCommitNode(g2, x, y, color, ci, i == 0);
            drawCommitInfo(g2, ci, y);
        }

        g2.dispose();
    }

    private void drawCommitNode(Graphics2D g2, int x, int y, Color color, GitEngine.CommitInfo ci, boolean isHead) {
        int size = isHead ? NODE_SIZE + 4 : NODE_SIZE;
        int offset = isHead ? -2 : 0;

        // Glow effect for HEAD
        if (isHead) {
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40));
            g2.fillOval(x - size / 2 - 4, y - size / 2 - 4, size + 8, size + 8);
        }

        // Node shadow
        g2.setColor(new Color(0, 0, 0, 80));
        g2.fillOval(x - size / 2 + offset + 1, y - size / 2 + offset + 1, size, size);

        // Node fill
        GradientPaint gp = new GradientPaint(
            x - size / 2 + offset, y - size / 2 + offset, color.brighter(),
            x + size / 2 + offset, y + size / 2 + offset, color
        );
        g2.setPaint(gp);
        g2.fillOval(x - size / 2 + offset, y - size / 2 + offset, size, size);

        // Node border
        g2.setColor(color.brighter());
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawOval(x - size / 2 + offset, y - size / 2 + offset, size, size);
    }

    private void drawCommitInfo(Graphics2D g2, GitEngine.CommitInfo ci, int y) {
        int textX = LEFT_OFFSET + 4 * COL_WIDTH;

        // Hash tag
        g2.setFont(Theme.FONT_MONO_BOLD);
        g2.setColor(Theme.ACCENT_BLUE);
        g2.drawString(ci.hash, textX, y + 4);

        // Refs (branch tags)
        if (ci.refs != null && !ci.refs.trim().isEmpty()) {
            String refs = ci.refs.replaceAll("[\\(\\)]", "").trim();
            if (!refs.isEmpty()) {
                FontMetrics fm = g2.getFontMetrics();
                int hashWidth = fm.stringWidth(ci.hash) + 8;
                g2.setFont(Theme.FONT_SMALL);
                for (String ref : refs.split(",")) {
                    ref = ref.trim();
                    if (ref.isEmpty()) continue;
                    Color tagColor = ref.contains("HEAD") ? Theme.ACCENT_CYAN :
                                    ref.contains("origin") ? Theme.ACCENT_ORANGE : Theme.ACCENT_PURPLE;
                    FontMetrics fm2 = g2.getFontMetrics();
                    int tw = fm2.stringWidth(ref) + 8;
                    g2.setColor(new Color(tagColor.getRed(), tagColor.getGreen(), tagColor.getBlue(), 40));
                    g2.fillRoundRect(textX + hashWidth, y - 10, tw, 16, 4, 4);
                    g2.setColor(tagColor);
                    g2.drawRoundRect(textX + hashWidth, y - 10, tw, 16, 4, 4);
                    g2.drawString(ref, textX + hashWidth + 4, y + 2);
                    hashWidth += tw + 4;
                }
            }
        }

        // Commit message
        g2.setFont(Theme.FONT_BODY);
        g2.setColor(Theme.TEXT_PRIMARY);
        String msg = ci.message.length() > 55 ? ci.message.substring(0, 52) + "..." : ci.message;
        g2.drawString(msg, textX, y + 18);

        // Author + time
        g2.setFont(Theme.FONT_SMALL);
        g2.setColor(Theme.TEXT_MUTED);
        g2.drawString(ci.author + "  ·  " + ci.time, textX, y + 32);
    }

    private void drawGrid(Graphics2D g2) {
        g2.setColor(new Color(0xFF, 0xFF, 0xFF, 5));
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL,
                0, new float[]{4, 4}, 0));
        for (int i = 0; i < commits.size(); i++) {
            int y = 30 + i * ROW_HEIGHT;
            g2.drawLine(0, y, getWidth(), y);
        }
    }

    private void drawEmptyState(Graphics2D g2) {
        String msg = "No commits to display";
        String sub = "Open a repository to see the git graph";
        g2.setFont(Theme.FONT_HEADING);
        g2.setColor(Theme.TEXT_SECONDARY);
        FontMetrics fm = g2.getFontMetrics();
        int x = (getWidth() - fm.stringWidth(msg)) / 2;
        int y = getHeight() / 2 - 15;
        g2.drawString(msg, x, y);

        g2.setFont(Theme.FONT_SMALL);
        g2.setColor(Theme.TEXT_MUTED);
        FontMetrics fm2 = g2.getFontMetrics();
        g2.drawString(sub, (getWidth() - fm2.stringWidth(sub)) / 2, y + 20);
    }
}
