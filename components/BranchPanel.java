package com.mycompany.smartgitassistant.components;

import com.mycompany.smartgitassistant.ui.Theme;
import com.mycompany.smartgitassistant.core.GitEngine;
import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Branch Manager - Create, switch, merge branches easily
 */
public class BranchPanel extends JPanel {

    private GitEngine engine;
    private DefaultListModel<String> branchModel;
    private JList<String> branchList;
    private GitComponents.TerminalOutput terminal;

    public BranchPanel(GitEngine engine) {
        this.engine = engine;
        setBackground(Theme.BG_DARK);
        setLayout(new BorderLayout(0, 0));
        buildUI();
    }

    private void buildUI() {
        add(new GitComponents.SectionHeader("🌿 Branch Manager", "Manage your branches"), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(8, 0));
        center.setBackground(Theme.BG_DARK);
        center.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // ── Branch List ──────────────────────────────────────────────────────
        JPanel listPanel = new JPanel(new BorderLayout(0, 6));
        listPanel.setBackground(Theme.BG_CARD);
        listPanel.setBorder(Theme.cardBorder());

        branchModel = new DefaultListModel<>();
        branchList = new JList<>(branchModel);
        branchList.setBackground(Theme.BG_DARKEST);
        branchList.setSelectionBackground(Theme.BG_SELECTED);
        branchList.setFont(Theme.FONT_CODE);
        branchList.setCellRenderer(new BranchCellRenderer(() -> engine.getCurrentBranch()));

        listPanel.add(new GitComponents.SectionHeader("All Branches", ""), BorderLayout.NORTH);
        listPanel.add(GitComponents.darkScroll(branchList), BorderLayout.CENTER);

        // ── Actions Panel ────────────────────────────────────────────────────
        JPanel actionsPanel = new JPanel(new BorderLayout(0, 8));
        actionsPanel.setBackground(Theme.BG_CARD);
        actionsPanel.setBorder(Theme.cardBorder());
        actionsPanel.setPreferredSize(new Dimension(260, 0));

        JPanel actionsContent = new JPanel();
        actionsContent.setBackground(Theme.BG_CARD);
        actionsContent.setLayout(new BoxLayout(actionsContent, BoxLayout.Y_AXIS));

        // Switch branch
        actionsContent.add(makeSectionLabel("Switch Branch"));
        GitComponents.GitButton switchBtn = makeWideBtn("⎇  Switch to Selected", GitComponents.GitButton.Style.PRIMARY);
        switchBtn.addActionListener(e -> {
            String sel = branchList.getSelectedValue();
            if (sel == null) { terminal.appendError("Select a branch first"); return; }
            sel = sel.replace("* ", "").trim();
            GitEngine.CommandResult r = engine.switchBranch(sel);
            logResult(r, "git checkout " + sel);
            refreshBranches();
        });
        actionsContent.add(switchBtn);
        actionsContent.add(Box.createRigidArea(new Dimension(0, 12)));

        // New branch
        actionsContent.add(makeSectionLabel("Create New Branch"));
        GitComponents.DarkTextField newBranchField = new GitComponents.DarkTextField("feature/my-branch");
        newBranchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        actionsContent.add(newBranchField);
        actionsContent.add(Box.createRigidArea(new Dimension(0, 6)));
        GitComponents.GitButton createBtn = makeWideBtn("+ Create & Switch", GitComponents.GitButton.Style.SUCCESS);
        createBtn.addActionListener(e -> {
            String name = newBranchField.getText().trim();
            if (name.isEmpty() || name.equals("feature/my-branch")) {
                terminal.appendError("Enter a branch name");
                return;
            }
            GitEngine.CommandResult r = engine.createBranch(name);
            logResult(r, "git checkout -b " + name);
            refreshBranches();
        });
        actionsContent.add(createBtn);
        actionsContent.add(Box.createRigidArea(new Dimension(0, 12)));

        // Merge
        actionsContent.add(makeSectionLabel("Merge Branch"));
        JLabel mergeHint = new JLabel("  Merges selected into current");
        mergeHint.setFont(Theme.FONT_SMALL);
        mergeHint.setForeground(Theme.TEXT_MUTED);
        actionsContent.add(mergeHint);
        actionsContent.add(Box.createRigidArea(new Dimension(0, 6)));
        GitComponents.GitButton mergeBtn = makeWideBtn("⇒  Merge Selected → Current", GitComponents.GitButton.Style.WARNING);
        mergeBtn.addActionListener(e -> {
            String sel = branchList.getSelectedValue();
            if (sel == null) { terminal.appendError("Select a branch to merge"); return; }
            sel = sel.replace("* ", "").trim();
            int confirm = JOptionPane.showConfirmDialog(this,
                "Merge '" + sel + "' into current branch?",
                "Confirm Merge", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                GitEngine.CommandResult r = engine.mergeBranch(sel);
                logResult(r, "git merge " + sel);
                refreshBranches();
            }
        });
        actionsContent.add(mergeBtn);
        actionsContent.add(Box.createRigidArea(new Dimension(0, 12)));

        // Stash
        actionsContent.add(makeSectionLabel("Stash"));
        JPanel stashRow = new JPanel(new GridLayout(1, 2, 4, 0));
        stashRow.setBackground(Theme.BG_CARD);
        stashRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        GitComponents.GitButton stashBtn = new GitComponents.GitButton("Stash", GitComponents.GitButton.Style.GHOST);
        GitComponents.GitButton popBtn   = new GitComponents.GitButton("Pop", GitComponents.GitButton.Style.GHOST);
        stashBtn.setFont(Theme.FONT_SMALL);
        popBtn.setFont(Theme.FONT_SMALL);
        stashBtn.addActionListener(e -> logResult(engine.stash(), "git stash"));
        popBtn.addActionListener(e -> logResult(engine.stashPop(), "git stash pop"));
        stashRow.add(stashBtn);
        stashRow.add(popBtn);
        actionsContent.add(stashRow);
        actionsContent.add(Box.createVerticalGlue());

        // Refresh button
        GitComponents.GitButton refreshBtn = makeWideBtn("↻  Refresh", GitComponents.GitButton.Style.GHOST);
        refreshBtn.addActionListener(e -> refreshBranches());
        actionsContent.add(refreshBtn);

        actionsPanel.add(new GitComponents.SectionHeader("Actions", ""), BorderLayout.NORTH);
        actionsPanel.add(actionsContent, BorderLayout.CENTER);

        center.add(listPanel, BorderLayout.CENTER);
        center.add(actionsPanel, BorderLayout.EAST);

        add(center, BorderLayout.CENTER);

        // Terminal
        terminal = new GitComponents.TerminalOutput();
        JScrollPane termScroll = GitComponents.darkScroll(terminal);
        termScroll.setPreferredSize(new Dimension(0, 90));
        add(termScroll, BorderLayout.SOUTH);
    }

    private JLabel makeSectionLabel(String text) {
        JLabel l = new JLabel("  " + text);
        l.setFont(Theme.FONT_SMALL);
        l.setForeground(Theme.TEXT_SECONDARY);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        return l;
    }

    private GitComponents.GitButton makeWideBtn(String text, GitComponents.GitButton.Style style) {
        GitComponents.GitButton btn = new GitComponents.GitButton(text, style);
        btn.setFont(Theme.FONT_SMALL);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        return btn;
    }

    public void refreshBranches() {
        branchModel.clear();
        String current = engine.getCurrentBranch();
        List<String> branches = engine.getAllBranches();
        for (String b : branches) {
            branchModel.addElement(b.equals(current) ? "* " + b : b);
        }
    }

    private void logResult(GitEngine.CommandResult r, String cmd) {
        terminal.appendCommand(cmd);
        if (r.success) terminal.appendSuccess(r.stdout.isEmpty() ? "Done" : r.stdout);
        else terminal.appendError(r.stderr.isEmpty() ? r.stdout : r.stderr);
    }

    private static class BranchCellRenderer extends DefaultListCellRenderer {
        private final java.util.function.Supplier<String> currentBranchSupplier;

        BranchCellRenderer(java.util.function.Supplier<String> supplier) {
            this.currentBranchSupplier = supplier;
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean selected, boolean hasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, hasFocus);
            String branch = value.toString();
            boolean isCurrent = branch.startsWith("* ");
            boolean isRemote = branch.contains("remotes/") || branch.contains("origin/");

            label.setFont(Theme.FONT_CODE);
            label.setBackground(selected ? Theme.BG_SELECTED : Theme.BG_DARKEST);
            label.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

            String icon = isCurrent ? "◉ " : isRemote ? "◈ " : "○ ";
            Color color = isCurrent ? Theme.ACCENT_GREEN : isRemote ? Theme.ACCENT_ORANGE : Theme.TEXT_SECONDARY;

            label.setForeground(selected ? Theme.TEXT_PRIMARY : color);
            label.setText(icon + branch.replace("* ", ""));
            return label;
        }
    }
}
