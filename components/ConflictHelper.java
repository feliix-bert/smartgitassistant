package com.mycompany.smartgitassistant.components;

import com.mycompany.smartgitassistant.ui.Theme;
import com.mycompany.smartgitassistant.core.GitEngine;
import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.util.List;
import java.util.ArrayList;
import java.util.function.Consumer;

/**
 * Conflict Helper - Visual conflict resolution tool
 */
public class ConflictHelper extends JPanel {

    private GitEngine engine;
    private JList<String> conflictFileList;
    private DefaultListModel<String> listModel;
    private JTextPane oursPane;
    private JTextPane theirsPane;
    private JTextPane mergedPane;
    private GitComponents.TerminalOutput logOutput;
    private Consumer<String> onResolved;

    private String currentFile;
    private String oursContent = "";
    private String theirsContent = "";

    public ConflictHelper(GitEngine engine) {
        this.engine = engine;
        setBackground(Theme.BG_DARK);
        setLayout(new BorderLayout(0, 0));
        buildUI();
    }

    private void buildUI() {
        // ── Top Bar ──────────────────────────────────────────────────────────
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Theme.BG_ELEVATED);
        topBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        topBar.add(new GitComponents.SectionHeader("⚡ Conflict Resolver",
                "Resolve merge conflicts visually"), BorderLayout.CENTER);

        // Abort button
        GitComponents.GitButton abortBtn = new GitComponents.GitButton("Abort Merge", GitComponents.GitButton.Style.DANGER);
        abortBtn.addActionListener(e -> abortMerge());
        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        topRight.setBackground(Theme.BG_ELEVATED);
        topRight.add(abortBtn);
        topBar.add(topRight, BorderLayout.EAST);

        add(topBar, BorderLayout.NORTH);

        // ── Main Split ───────────────────────────────────────────────────────
        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplit.setDividerSize(4);
        mainSplit.setBackground(Theme.BORDER);
        mainSplit.setDividerLocation(200);

        // Left: file list
        mainSplit.setLeftComponent(buildFileList());

        // Right: diff panels
        mainSplit.setRightComponent(buildDiffArea());

        add(mainSplit, BorderLayout.CENTER);

        // ── Log ──────────────────────────────────────────────────────────────
        logOutput = new GitComponents.TerminalOutput();
        JScrollPane logScroll = GitComponents.darkScroll(logOutput);
        logScroll.setPreferredSize(new Dimension(0, 80));
        add(logScroll, BorderLayout.SOUTH);
    }

    private JPanel buildFileList() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.BG_CARD);
        panel.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));

        JLabel header = new JLabel("  Conflicted Files");
        header.setFont(Theme.FONT_HEADING);
        header.setForeground(Theme.TEXT_SECONDARY);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
            BorderFactory.createEmptyBorder(10, 8, 10, 8)
        ));
        header.setOpaque(true);
        header.setBackground(Theme.BG_ELEVATED);
        panel.add(header, BorderLayout.NORTH);

        listModel = new DefaultListModel<>();
        conflictFileList = new JList<>(listModel);
        conflictFileList.setBackground(Theme.BG_CARD);
        conflictFileList.setForeground(Theme.TEXT_PRIMARY);
        conflictFileList.setFont(Theme.FONT_SMALL);
        conflictFileList.setSelectionBackground(Theme.BG_SELECTED);
        conflictFileList.setSelectionForeground(Theme.TEXT_PRIMARY);
        conflictFileList.setCellRenderer(new ConflictFileCellRenderer());
        conflictFileList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && conflictFileList.getSelectedValue() != null) {
                loadConflictFile(conflictFileList.getSelectedValue());
            }
        });

        panel.add(GitComponents.darkScroll(conflictFileList), BorderLayout.CENTER);

        GitComponents.GitButton refreshBtn = new GitComponents.GitButton("↻ Refresh", GitComponents.GitButton.Style.GHOST);
        refreshBtn.setFont(Theme.FONT_SMALL);
        refreshBtn.addActionListener(e -> refreshConflicts());
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(Theme.BG_CARD);
        bottom.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        bottom.add(refreshBtn);
        panel.add(bottom, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildDiffArea() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.BG_DARK);

        // Column headers
        JPanel headers = new JPanel(new GridLayout(1, 3, 2, 0));
        headers.setBackground(Theme.BG_DARK);
        headers.add(makeColumnHeader("⬅  OURS (current branch)", Theme.ACCENT_BLUE));
        headers.add(makeColumnHeader("★  MERGED RESULT", Theme.ACCENT_GREEN));
        headers.add(makeColumnHeader("THEIRS (incoming)  ➡", Theme.ACCENT_ORANGE));
        panel.add(headers, BorderLayout.NORTH);

        // Three-way diff
        oursPane = makeDiffPane(Theme.BG_DARKEST, Theme.ACCENT_BLUE);
        theirsPane = makeDiffPane(Theme.BG_DARKEST, Theme.ACCENT_ORANGE);
        mergedPane = makeDiffPane(new Color(0x0A, 0x14, 0x0A), Theme.ACCENT_GREEN);
        mergedPane.setEditable(true);

        JSplitPane left = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
            GitComponents.darkScroll(oursPane),
            GitComponents.darkScroll(mergedPane));
        left.setResizeWeight(0.5);
        left.setDividerSize(3);

        JSplitPane both = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
            left,
            GitComponents.darkScroll(theirsPane));
        both.setResizeWeight(0.67);
        both.setDividerSize(3);

        panel.add(both, BorderLayout.CENTER);

        // Action buttons
        panel.add(buildActionBar(), BorderLayout.SOUTH);

        return panel;
    }

    private JPanel makeColumnHeader(String title, Color color) {
        JLabel label = new JLabel("  " + title, JLabel.CENTER);
        label.setFont(Theme.FONT_SMALL);
        label.setForeground(color);
        label.setOpaque(true);
        label.setBackground(new Color(color.getRed(), color.getGreen(), color.getBlue(), 20));
        label.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(color.getRed(), color.getGreen(), color.getBlue(), 60)),
            BorderFactory.createEmptyBorder(8, 4, 8, 4)
        ));
        JPanel p = new JPanel(new BorderLayout());
        p.add(label);
        return p;
    }

    private JTextPane makeDiffPane(Color bg, Color fg) {
        JTextPane pane = new JTextPane();
        pane.setFont(Theme.FONT_CODE);
        pane.setBackground(bg);
        pane.setForeground(fg);
        pane.setEditable(false);
        pane.setCaretColor(Theme.ACCENT_BLUE);
        pane.setSelectionColor(Theme.BG_SELECTED);
        pane.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        return pane;
    }

    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        bar.setBackground(Theme.BG_ELEVATED);
        bar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));

        GitComponents.GitButton useOurs = new GitComponents.GitButton("← Use Ours", GitComponents.GitButton.Style.PRIMARY);
        GitComponents.GitButton useTheirs = new GitComponents.GitButton("Use Theirs →", GitComponents.GitButton.Style.WARNING);
        GitComponents.GitButton saveResolved = new GitComponents.GitButton("✓ Mark Resolved", GitComponents.GitButton.Style.SUCCESS);

        useOurs.setFont(Theme.FONT_SMALL);
        useTheirs.setFont(Theme.FONT_SMALL);
        saveResolved.setFont(Theme.FONT_SMALL);

        useOurs.addActionListener(e -> {
            mergedPane.setText(oursContent);
            logOutput.appendInfo("Using OUR version of " + currentFile);
        });
        useTheirs.addActionListener(e -> {
            mergedPane.setText(theirsContent);
            logOutput.appendInfo("Using THEIR version of " + currentFile);
        });
        saveResolved.addActionListener(e -> saveResolution());

        JLabel hint = new JLabel("  You can also edit the merged result directly");
        hint.setFont(Theme.FONT_SMALL);
        hint.setForeground(Theme.TEXT_MUTED);

        bar.add(useOurs);
        bar.add(useTheirs);
        bar.add(saveResolved);
        bar.add(hint);

        return bar;
    }

    // ─── Logic ───────────────────────────────────────────────────────────────

    public void refreshConflicts() {
        listModel.clear();
        List<String> files = engine.getConflictedFiles();
        if (files.isEmpty()) {
            logOutput.appendSuccess("No conflicts detected!");
        } else {
            for (String f : files) listModel.addElement(f);
            logOutput.appendInfo(files.size() + " conflicted file(s) found");
        }
    }

    private void loadConflictFile(String filePath) {
        currentFile = filePath;
        String content = engine.getConflictContent(filePath);

        oursContent = extractSection(content, "ours");
        theirsContent = extractSection(content, "theirs");
        String merged = buildAutoMerged(content);

        setColoredText(oursPane, oursContent, Theme.ACCENT_BLUE);
        setColoredText(theirsPane, theirsContent, Theme.ACCENT_ORANGE);
        setColoredText(mergedPane, merged, Theme.ACCENT_GREEN);

        logOutput.appendInfo("Loaded conflict: " + filePath);
    }

    private String extractSection(String content, String side) {
        StringBuilder sb = new StringBuilder();
        boolean inOurs = false, inTheirs = false;
        for (String line : content.split("\n")) {
            if (line.startsWith("<<<<<<<")) { inOurs = true; continue; }
            if (line.startsWith("=======")) { inOurs = false; inTheirs = true; continue; }
            if (line.startsWith(">>>>>>>")) { inTheirs = false; continue; }
            if (side.equals("ours") && inOurs) sb.append(line).append("\n");
            if (side.equals("theirs") && inTheirs) sb.append(line).append("\n");
            if (!inOurs && !inTheirs && line.indexOf('<') != 0) sb.append(line).append("\n");
        }
        return sb.toString();
    }

    private String buildAutoMerged(String content) {
        // For auto-merge, show clean content without conflict markers
        StringBuilder sb = new StringBuilder();
        boolean inConflict = false;
        for (String line : content.split("\n")) {
            if (line.startsWith("<<<<<<<") || line.startsWith("=======") || line.startsWith(">>>>>>>")) {
                if (line.startsWith("<<<<<<<")) {
                    inConflict = true;
                    sb.append("// <<<< CONFLICT: Choose one version >>>>\n");
                }
                if (line.startsWith(">>>>>>>")) inConflict = false;
                continue;
            }
            sb.append(line).append("\n");
        }
        return sb.toString();
    }

    private void setColoredText(JTextPane pane, String text, Color color) {
        StyledDocument doc = pane.getStyledDocument();
        SimpleAttributeSet attrs = new SimpleAttributeSet();
        StyleConstants.setForeground(attrs, color);
        try {
            doc.remove(0, doc.getLength());
            doc.insertString(0, text, attrs);
        } catch (BadLocationException e) {
            pane.setText(text);
        }
    }

    private void saveResolution() {
        if (currentFile == null) {
            logOutput.appendError("No file selected");
            return;
        }
        String resolved = mergedPane.getText();
        if (resolved.contains("<<<<<<<") || resolved.contains("=======") || resolved.contains(">>>>>>>")) {
            logOutput.appendError("File still contains conflict markers! Remove them before resolving.");
            return;
        }
        GitEngine.CommandResult result = engine.resolveConflict(currentFile, resolved);
        if (result.success) {
            logOutput.appendSuccess("Resolved: " + currentFile);
            refreshConflicts();
            if (onResolved != null) onResolved.accept(currentFile);
        } else {
            logOutput.appendError("Failed to save: " + result.stderr);
        }
    }

    private void abortMerge() {
        int confirm = JOptionPane.showConfirmDialog(this,
            "Abort the merge? All conflict changes will be lost.",
            "Abort Merge", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            GitEngine.CommandResult result = engine.abortMerge();
            if (result.success) {
                logOutput.appendSuccess("Merge aborted successfully");
                refreshConflicts();
            } else {
                logOutput.appendError(result.stderr);
            }
        }
    }

    public void setOnResolved(Consumer<String> callback) {
        this.onResolved = callback;
    }

    // ─── Cell Renderer ───────────────────────────────────────────────────────

    private static class ConflictFileCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean selected, boolean hasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, hasFocus);
            label.setFont(Theme.FONT_SMALL);
            label.setText("⚡ " + value.toString());
            label.setForeground(selected ? Theme.TEXT_PRIMARY : Theme.ACCENT_RED);
            label.setBackground(selected ? Theme.BG_SELECTED : Theme.BG_CARD);
            label.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            return label;
        }
    }
}
