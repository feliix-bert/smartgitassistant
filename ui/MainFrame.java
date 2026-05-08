package com.mycompany.smartgitassistant.ui;

import com.mycompany.smartgitassistant.components.*;
import com.mycompany.smartgitassistant.components.SidebarNav;
import com.mycompany.smartgitassistant.core.GitEngine;
import javax.swing.*;
import javax.swing.filechooser.FileSystemView;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.logging.Logger;

/**
 * Main Application Window - Smart Git Assistant
 * NetBeans-compatible JFrame
 * @author SmartGitAssistant
 */
public class MainFrame extends javax.swing.JFrame {

    private static final Logger logger = Logger.getLogger(MainFrame.class.getName());

    private GitEngine engine;
    private CardLayout cardLayout;
    private JPanel contentPanel;

    // Panels
    private OperationsPanel operationsPanel;
    private BranchVisualizer branchVisualizer;
    private BranchPanel branchPanel;
    private ConflictHelper conflictHelper;

    // Status bar
    private JLabel statusLabel;
    private JLabel repoPathLabel;
    private SidebarNav sidebar;

    /**
     * Creates new MainFrame
     */
    public MainFrame() {
        engine = new GitEngine("");
        initComponents();
        customizeWindow();
    }

    /**
     * NetBeans-style initComponents
     * WARNING: Core structure — safe to read, extended for customization
     */
    @SuppressWarnings("unchecked")
    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Smart Git Assistant");
        setMinimumSize(new Dimension(1100, 700));
        setPreferredSize(new Dimension(1280, 800));

        // ── Main layout ──────────────────────────────────────────────────────
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(Theme.BG_DARK);
        setContentPane(root);

        // ── Title Bar ────────────────────────────────────────────────────────
        root.add(buildTitleBar(), BorderLayout.NORTH);

        // ── Sidebar ──────────────────────────────────────────────────────────
        sidebar = new SidebarNav();
        sidebar.addNav("📂", "Open Repository", 0);
        sidebar.addNav("⚡", "Changes & Commit", 1);
        sidebar.addNav("🌿", "Branch Manager", 2);
        sidebar.addNav("📊", "Commit History", 3);
        sidebar.addNav("⚙", "Conflict Resolver", 4);
        sidebar.setSelected(1);
        sidebar.setOnSelect(this::switchPanel);
        root.add(sidebar, BorderLayout.WEST);

        // ── Content Cards ────────────────────────────────────────────────────
        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(Theme.BG_DARK);

        // Initialize all panels
        operationsPanel = new OperationsPanel(engine);
        branchPanel = new BranchPanel(engine);
        conflictHelper = new ConflictHelper(engine);

        // Commit History panel (wrapped visualizer)
        JPanel historyPanel = buildHistoryPanel();

        // Welcome panel
        JPanel welcomePanel = buildWelcomePanel();

        contentPanel.add(welcomePanel, "welcome");
        contentPanel.add(operationsPanel, "operations");
        contentPanel.add(branchPanel, "branches");
        contentPanel.add(historyPanel, "history");
        contentPanel.add(conflictHelper, "conflicts");

        root.add(contentPanel, BorderLayout.CENTER);

        // ── Status Bar ───────────────────────────────────────────────────────
        root.add(buildStatusBar(), BorderLayout.SOUTH);

        // Cross-panel callbacks
        operationsPanel.setOnRefreshTree(v -> refreshHistory());
        conflictHelper.setOnResolved(file -> operationsPanel.refreshStatus());

        cardLayout.show(contentPanel, "operations");

        pack();
        setLocationRelativeTo(null);
    }

    private JPanel buildTitleBar() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setBackground(Theme.BG_DARKEST);
        bar.setPreferredSize(new Dimension(0, 52));
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
            BorderFactory.createEmptyBorder(0, 16, 0, 12)
        ));

        // Logo + Title
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setBackground(Theme.BG_DARKEST);

        JLabel logo = new JLabel("⎇");
        logo.setFont(new Font("Segoe UI Emoji", Font.BOLD, 24));
        logo.setForeground(Theme.ACCENT_BLUE);

        JLabel title = new JLabel("Smart Git Assistant");
        title.setFont(new Font("JetBrains Mono", Font.BOLD, 16));
        title.setForeground(Theme.TEXT_PRIMARY);

        JLabel sub = new JLabel("Git made easy");
        sub.setFont(Theme.FONT_SMALL);
        sub.setForeground(Theme.TEXT_MUTED);

        left.add(logo);
        left.add(title);
        left.add(sub);

        // Repo selector
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setBackground(Theme.BG_DARKEST);

        repoPathLabel = new JLabel("No repository open");
        repoPathLabel.setFont(Theme.FONT_SMALL);
        repoPathLabel.setForeground(Theme.TEXT_MUTED);

        GitComponents.GitButton openBtn  = new GitComponents.GitButton("📂 Open Repo", GitComponents.GitButton.Style.GHOST);
        GitComponents.GitButton initBtn  = new GitComponents.GitButton("+ Init Repo", GitComponents.GitButton.Style.PRIMARY);
        GitComponents.GitButton cloneBtn = new GitComponents.GitButton("⎘ Clone", GitComponents.GitButton.Style.GHOST);

        openBtn.setFont(Theme.FONT_SMALL);
        initBtn.setFont(Theme.FONT_SMALL);
        cloneBtn.setFont(Theme.FONT_SMALL);

        openBtn.addActionListener(e -> openRepository());
        initBtn.addActionListener(e -> initRepository());
        cloneBtn.addActionListener(e -> cloneRepository());

        right.add(repoPathLabel);
        right.add(cloneBtn);
        right.add(initBtn);
        right.add(openBtn);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.BG_DARK);
        panel.add(new GitComponents.SectionHeader("📊 Commit History", "Visual branch graph"), BorderLayout.NORTH);

        branchVisualizer = new BranchVisualizer();
        JScrollPane scroll = GitComponents.darkScroll(branchVisualizer);
        panel.add(scroll, BorderLayout.CENTER);

        GitComponents.GitButton refreshBtn = new GitComponents.GitButton("↻ Refresh Graph", GitComponents.GitButton.Style.GHOST);
        refreshBtn.addActionListener(e -> refreshHistory());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        south.setBackground(Theme.BG_ELEVATED);
        south.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));
        south.add(refreshBtn);
        panel.add(south, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildWelcomePanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Theme.BG_DARK);

        JPanel card = new JPanel();
        card.setBackground(Theme.BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1),
            BorderFactory.createEmptyBorder(40, 50, 40, 50)
        ));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel icon = new JLabel("⎇", JLabel.CENTER);
        icon.setFont(new Font("Segoe UI Emoji", Font.BOLD, 64));
        icon.setForeground(Theme.ACCENT_BLUE);
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Smart Git Assistant", JLabel.CENTER);
        title.setFont(new Font("JetBrains Mono", Font.BOLD, 24));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Git operations made simple and visual", JLabel.CENTER);
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(icon);
        card.add(Box.createRigidArea(new Dimension(0, 12)));
        card.add(title);
        card.add(Box.createRigidArea(new Dimension(0, 6)));
        card.add(subtitle);
        card.add(Box.createRigidArea(new Dimension(0, 24)));

        // Quick start buttons
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        btns.setBackground(Theme.BG_CARD);
        GitComponents.GitButton openBtn  = new GitComponents.GitButton("📂 Open Repository", GitComponents.GitButton.Style.PRIMARY);
        GitComponents.GitButton initBtn  = new GitComponents.GitButton("+ Init New Repo", GitComponents.GitButton.Style.SUCCESS);
        GitComponents.GitButton cloneBtn = new GitComponents.GitButton("⎘ Clone Repository", GitComponents.GitButton.Style.GHOST);
        openBtn.addActionListener(e -> openRepository());
        initBtn.addActionListener(e -> initRepository());
        cloneBtn.addActionListener(e -> cloneRepository());
        btns.add(openBtn);
        btns.add(initBtn);
        btns.add(cloneBtn);
        btns.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(btns);

        p.add(card);
        return p;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.BG_DARKEST);
        bar.setPreferredSize(new Dimension(0, 28));
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
            BorderFactory.createEmptyBorder(0, 12, 0, 12)
        ));

        statusLabel = new JLabel("Ready");
        statusLabel.setFont(Theme.FONT_SMALL);
        statusLabel.setForeground(Theme.ACCENT_GREEN);

        JLabel version = new JLabel("Smart Git Assistant v1.0");
        version.setFont(Theme.FONT_SMALL);
        version.setForeground(Theme.TEXT_MUTED);

        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(version, BorderLayout.EAST);
        return bar;
    }

    // ─── Navigation ──────────────────────────────────────────────────────────

    private void switchPanel(int index) {
        sidebar.setSelected(index);
        switch (index) {
            case 0 -> openRepository();
            case 1 -> { cardLayout.show(contentPanel, "operations"); operationsPanel.refreshStatus(); }
            case 2 -> { cardLayout.show(contentPanel, "branches"); branchPanel.refreshBranches(); }
            case 3 -> { cardLayout.show(contentPanel, "history"); refreshHistory(); }
            case 4 -> { cardLayout.show(contentPanel, "conflicts"); conflictHelper.refreshConflicts(); }
        }
    }

    // ─── Repository Actions ──────────────────────────────────────────────────

    private void openRepository() {
        JFileChooser chooser = new JFileChooser(FileSystemView.getFileSystemView().getHomeDirectory());
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle("Select Git Repository");

        // Dark theme attempt
        UIManager.put("FileChooser.background", Theme.BG_DARK);

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File dir = chooser.getSelectedFile();
            engine.setRepoPath(dir.getAbsolutePath());
            if (engine.isValidRepo()) {
                updateRepoUI(dir.getAbsolutePath());
                setStatus("Opened: " + dir.getName(), Theme.ACCENT_GREEN);
            } else {
                setStatus("Not a git repository!", Theme.ACCENT_RED);
                JOptionPane.showMessageDialog(this,
                    "The selected folder is not a git repository.\nPlease select a folder that contains a .git directory.",
                    "Not a Git Repository", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void initRepository() {
        JFileChooser chooser = new JFileChooser(FileSystemView.getFileSystemView().getHomeDirectory());
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle("Select Folder to Initialize Git Repository");
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File dir = chooser.getSelectedFile();
            GitEngine.CommandResult r = engine.init(dir.getAbsolutePath());
            if (r.success) {
                updateRepoUI(dir.getAbsolutePath());
                setStatus("Initialized repo: " + dir.getName(), Theme.ACCENT_GREEN);
            } else {
                setStatus("Init failed: " + r.stderr, Theme.ACCENT_RED);
            }
        }
    }

    private void cloneRepository() {
        JPanel panel = new JPanel(new GridLayout(2, 2, 8, 8));
        panel.setBackground(Theme.BG_DARK);
        panel.add(new JLabel("Repository URL:"));
        JTextField urlField = new JTextField("https://github.com/user/repo.git");
        panel.add(urlField);
        panel.add(new JLabel("Local Directory:"));
        JTextField dirField = new JTextField(System.getProperty("user.home"));
        panel.add(dirField);

        int result = JOptionPane.showConfirmDialog(this, panel, "Clone Repository",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            String url = urlField.getText().trim();
            String dir = dirField.getText().trim();
            setStatus("Cloning... please wait", Theme.ACCENT_ORANGE);
            SwingWorker<GitEngine.CommandResult, Void> worker = new SwingWorker<>() {
                protected GitEngine.CommandResult doInBackground() {
                    return engine.cloneRepo(url, dir);
                }
                protected void done() {
                    try {
                        GitEngine.CommandResult r = get();
                        if (r.success) {
                            updateRepoUI(dir);
                            setStatus("Cloned successfully!", Theme.ACCENT_GREEN);
                        } else {
                            setStatus("Clone failed", Theme.ACCENT_RED);
                            JOptionPane.showMessageDialog(MainFrame.this, r.stderr,
                                "Clone Failed", JOptionPane.ERROR_MESSAGE);
                        }
                    } catch (Exception e) {
                        setStatus("Clone error: " + e.getMessage(), Theme.ACCENT_RED);
                    }
                }
            };
            worker.execute();
        }
    }

    private void updateRepoUI(String path) {
        String name = new File(path).getName();
        repoPathLabel.setText("  📁 " + name);
        repoPathLabel.setForeground(Theme.TEXT_SECONDARY);
        operationsPanel.refreshStatus();
        branchPanel.refreshBranches();
        refreshHistory();
        cardLayout.show(contentPanel, "operations");
        sidebar.setSelected(1);
    }

    private void refreshHistory() {
        if (engine.isValidRepo()) {
            branchVisualizer.setCommits(engine.getLog(50));
        }
    }

    private void setStatus(String msg, Color color) {
        statusLabel.setText(msg);
        statusLabel.setForeground(color);
    }

    // ─── Window Customization ────────────────────────────────────────────────

    private void customizeWindow() {
        // Try to set window icon
        try {
            ImageIcon icon = createGitIcon();
            setIconImage(icon.getImage());
        } catch (Exception e) {
            logger.info("Could not set window icon");
        }
    }

    private ImageIcon createGitIcon() {
        // Generate a simple programmatic icon
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(32, 32,
            java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(0x21, 0x26, 0x2C));
        g2.fillRoundRect(0, 0, 32, 32, 8, 8);
        g2.setColor(new Color(0x58, 0xA6, 0xFF));
        g2.setFont(new Font("Segoe UI Emoji", Font.BOLD, 20));
        g2.drawString("⎇", 4, 24);
        g2.dispose();
        return new ImageIcon(img);
    }

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }

        java.awt.EventQueue.invokeLater(() -> new MainFrame().setVisible(true));
    }

    // Variables declaration - do not modify
    // End of variables declaration
}
