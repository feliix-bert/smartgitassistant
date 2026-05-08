package com.mycompany.smartgitassistant.components;

import com.mycompany.smartgitassistant.ui.Theme;
import com.mycompany.smartgitassistant.core.GitEngine;
import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Git Operations Panel - Stage, Commit, Push, Pull, Branch management
 */
public class OperationsPanel extends JPanel {

    private GitEngine engine;
    private DefaultListModel<GitEngine.FileStatus> changedModel;
    private DefaultListModel<GitEngine.FileStatus> stagedModel;
    private JList<GitEngine.FileStatus> changedList;
    private JList<GitEngine.FileStatus> stagedList;
    private GitComponents.DarkTextArea commitMsgArea;
    private GitComponents.TerminalOutput terminal;
    private JLabel branchLabel;
    private Consumer<Void> onRefreshTree;

    public OperationsPanel(GitEngine engine) {
        this.engine = engine;
        setBackground(Theme.BG_DARK);
        setLayout(new BorderLayout(0, 0));
        buildUI();
    }

    private void buildUI() {
        // ── Top status bar ───────────────────────────────────────────────────
        JPanel topBar = new JPanel(new BorderLayout(10, 0));
        topBar.setBackground(Theme.BG_ELEVATED);
        topBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        branchLabel = new JLabel("◉  main");
        branchLabel.setFont(Theme.FONT_MONO_BOLD);
        branchLabel.setForeground(Theme.ACCENT_GREEN);

        GitComponents.GitButton refreshBtn = new GitComponents.GitButton("↻", GitComponents.GitButton.Style.GHOST);
        refreshBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        refreshBtn.setPreferredSize(new Dimension(36, 28));
        refreshBtn.addActionListener(e -> refreshStatus());

        topBar.add(branchLabel, BorderLayout.WEST);
        topBar.add(refreshBtn, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // ── Center split layout ──────────────────────────────────────────────
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setDividerSize(4);
        split.setResizeWeight(0.7);

        split.setTopComponent(buildWorkArea());
        split.setBottomComponent(buildTerminalArea());

        add(split, BorderLayout.CENTER);
    }

    private JPanel buildWorkArea() {
        JPanel panel = new JPanel(new GridLayout(1, 3, 4, 0));
        panel.setBackground(Theme.BG_DARK);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        panel.add(buildChangedPanel());
        panel.add(buildStagedPanel());
        panel.add(buildCommitPanel());

        return panel;
    }

    private JPanel buildChangedPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(Theme.BG_CARD);
        p.setBorder(Theme.cardBorder());

        p.add(new GitComponents.SectionHeader("📄 Changed Files", ""), BorderLayout.NORTH);

        changedModel = new DefaultListModel<>();
        changedList = new JList<>(changedModel);
        changedList.setBackground(Theme.BG_DARKEST);
        changedList.setSelectionBackground(Theme.BG_SELECTED);
        changedList.setCellRenderer(new FileStatusRenderer());
        p.add(GitComponents.darkScroll(changedList), BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new GridLayout(1, 2, 4, 0));
        btnRow.setBackground(Theme.BG_CARD);
        GitComponents.GitButton stageOne = new GitComponents.GitButton("Stage →", GitComponents.GitButton.Style.PRIMARY);
        GitComponents.GitButton stageAll = new GitComponents.GitButton("Stage All →", GitComponents.GitButton.Style.GHOST);
        stageOne.setFont(Theme.FONT_SMALL);
        stageAll.setFont(Theme.FONT_SMALL);

        stageOne.addActionListener(e -> {
            GitEngine.FileStatus sel = changedList.getSelectedValue();
            if (sel != null) {
                GitEngine.CommandResult r = engine.stageFile(sel.filePath);
                logResult(r, "git add " + sel.filePath);
                refreshStatus();
            }
        });
        stageAll.addActionListener(e -> {
            GitEngine.CommandResult r = engine.stageAll();
            logResult(r, "git add .");
            refreshStatus();
        });

        btnRow.add(stageOne);
        btnRow.add(stageAll);
        p.add(btnRow, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildStagedPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(Theme.BG_CARD);
        p.setBorder(Theme.cardBorder());

        p.add(new GitComponents.SectionHeader("✅ Staged Files", ""), BorderLayout.NORTH);

        stagedModel = new DefaultListModel<>();
        stagedList = new JList<>(stagedModel);
        stagedList.setBackground(Theme.BG_DARKEST);
        stagedList.setSelectionBackground(Theme.BG_SELECTED);
        stagedList.setCellRenderer(new FileStatusRenderer());
        p.add(GitComponents.darkScroll(stagedList), BorderLayout.CENTER);

        GitComponents.GitButton unstage = new GitComponents.GitButton("← Unstage", GitComponents.GitButton.Style.DANGER);
        unstage.setFont(Theme.FONT_SMALL);
        unstage.addActionListener(e -> {
            GitEngine.FileStatus sel = stagedList.getSelectedValue();
            if (sel != null) {
                GitEngine.CommandResult r = engine.unstageFile(sel.filePath);
                logResult(r, "git restore --staged " + sel.filePath);
                refreshStatus();
            }
        });

        JPanel south = new JPanel(new BorderLayout());
        south.setBackground(Theme.BG_CARD);
        south.add(unstage);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildCommitPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(Theme.BG_CARD);
        p.setBorder(Theme.cardBorder());

        p.add(new GitComponents.SectionHeader("💬 Commit", ""), BorderLayout.NORTH);

        commitMsgArea = new GitComponents.DarkTextArea();
        commitMsgArea.setText("feat: describe your changes here");
        commitMsgArea.setForeground(Theme.TEXT_MUTED);
        commitMsgArea.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent e) {
                if (commitMsgArea.getText().startsWith("feat:")) {
                    commitMsgArea.setText("");
                    commitMsgArea.setForeground(Theme.TEXT_PRIMARY);
                }
            }
        });

        JScrollPane msgScroll = GitComponents.darkScroll(commitMsgArea);
        p.add(msgScroll, BorderLayout.CENTER);

        // Commit buttons + quick actions
        JPanel actions = new JPanel(new GridLayout(3, 1, 0, 4));
        actions.setBackground(Theme.BG_CARD);

        GitComponents.GitButton commitBtn = new GitComponents.GitButton("✓ Commit", GitComponents.GitButton.Style.SUCCESS);
        GitComponents.GitButton pushBtn   = new GitComponents.GitButton("↑ Push", GitComponents.GitButton.Style.PRIMARY);
        GitComponents.GitButton pullBtn   = new GitComponents.GitButton("↓ Pull", GitComponents.GitButton.Style.GHOST);

        commitBtn.addActionListener(e -> {
            String msg = commitMsgArea.getText().trim();
            if (msg.isEmpty()) {
                terminal.appendError("Commit message cannot be empty!");
                return;
            }
            GitEngine.CommandResult r = engine.commit(msg);
            logResult(r, "git commit -m \"" + msg + "\"");
            if (r.success) {
                commitMsgArea.setText("");
                refreshStatus();
                if (onRefreshTree != null) onRefreshTree.accept(null);
            }
        });

        pushBtn.addActionListener(e -> {
            terminal.appendCommand("git push");
            SwingWorker<GitEngine.CommandResult, Void> worker = new SwingWorker<>() {
                protected GitEngine.CommandResult doInBackground() { return engine.push(); }
                protected void done() {
                    try { logResult(get(), "git push"); } catch (Exception ex) { terminal.appendError(ex.getMessage()); }
                }
            };
            worker.execute();
        });

        pullBtn.addActionListener(e -> {
            terminal.appendCommand("git pull");
            SwingWorker<GitEngine.CommandResult, Void> worker = new SwingWorker<>() {
                protected GitEngine.CommandResult doInBackground() { return engine.pull(); }
                protected void done() {
                    try { logResult(get(), "git pull"); refreshStatus(); } catch (Exception ex) { terminal.appendError(ex.getMessage()); }
                }
            };
            worker.execute();
        });

        actions.add(commitBtn);
        actions.add(pushBtn);
        actions.add(pullBtn);
        p.add(actions, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildTerminalArea() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Theme.BG_DARKEST);

        terminal = new GitComponents.TerminalOutput();
        terminal.appendInfo("Smart Git Assistant ready.");
        terminal.appendInfo("Open a repository to get started.");

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        header.setBackground(Theme.BG_ELEVATED);
        header.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, Theme.BORDER));

        JLabel title = new JLabel("  Terminal Output");
        title.setFont(Theme.FONT_SMALL);
        title.setForeground(Theme.TEXT_SECONDARY);
        header.add(title);

        GitComponents.GitButton clearBtn = new GitComponents.GitButton("Clear", GitComponents.GitButton.Style.GHOST);
        clearBtn.setFont(Theme.FONT_SMALL);
        clearBtn.addActionListener(e -> terminal.setText(""));
        header.add(clearBtn);

        p.add(header, BorderLayout.NORTH);
        p.add(GitComponents.darkScroll(terminal), BorderLayout.CENTER);
        return p;
    }

    // ─── Logic ───────────────────────────────────────────────────────────────

    public void refreshStatus() {
        if (!engine.isValidRepo()) return;

        branchLabel.setText("◉  " + engine.getCurrentBranch());
        branchLabel.setForeground(Theme.ACCENT_GREEN);

        List<GitEngine.FileStatus> files = engine.getStatus();
        changedModel.clear();
        stagedModel.clear();

        for (GitEngine.FileStatus fs : files) {
            if (fs.staged) stagedModel.addElement(fs);
            else changedModel.addElement(fs);
        }
    }

    private void logResult(GitEngine.CommandResult r, String cmd) {
        terminal.appendCommand(cmd);
        if (r.success) {
            if (!r.stdout.isEmpty()) terminal.appendSuccess(r.stdout);
            else terminal.appendSuccess("Done");
        } else {
            terminal.appendError(r.stderr.isEmpty() ? r.stdout : r.stderr);
        }
    }

    public GitComponents.TerminalOutput getTerminal() { return terminal; }
    public void setOnRefreshTree(Consumer<Void> cb) { this.onRefreshTree = cb; }

    // ─── Cell Renderer ───────────────────────────────────────────────────────

    private static class FileStatusRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean selected, boolean hasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, hasFocus);
            if (value instanceof GitEngine.FileStatus fs) {
                Color statusColor = Theme.getStatusColor(fs.statusCode);
                label.setFont(Theme.FONT_SMALL);
                label.setForeground(selected ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
                label.setBackground(selected ? Theme.BG_SELECTED : Theme.BG_DARKEST);
                label.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

                String icon = switch (fs.statusCode) {
                    case "M"  -> "●";
                    case "A"  -> "+";
                    case "D"  -> "−";
                    case "R"  -> "→";
                    case "??" -> "?";
                    default   -> "·";
                };

                label.setText(String.format(
                    "<html><font color='%s'>%s</font> <font color='#89959e'>%s</font></html>",
                    String.format("#%02x%02x%02x", statusColor.getRed(), statusColor.getGreen(), statusColor.getBlue()),
                    icon,
                    fs.filePath
                ));
            }
            return label;
        }
    }
}
