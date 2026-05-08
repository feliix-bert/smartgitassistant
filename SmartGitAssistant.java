package com.mycompany.smartgitassistant;

import com.mycompany.smartgitassistant.ui.MainFrame;
import javax.swing.UIManager;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Smart Git Assistant - Main Entry Point
 * Git operations made easy and interactive
 * @author SmartGitAssistant
 */
public class SmartGitAssistant {

    private static final Logger logger = Logger.getLogger(SmartGitAssistant.class.getName());

    public static void main(String[] args) {
        // Set FlatLaf or Nimbus look and feel
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(Level.SEVERE, "Could not set look and feel", ex);
        }

        java.awt.EventQueue.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
