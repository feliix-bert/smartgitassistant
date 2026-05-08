package com.mycompany.smartgitassistant.ui;

import java.awt.*;
import javax.swing.BorderFactory;
import javax.swing.border.Border;

/**
 * Dark Theme constants for Smart Git Assistant
 * Inspired by VS Code / GitHub dark theme
 */
public class Theme {

    // ─── Core Colors ─────────────────────────────────────────────────────────
    public static final Color BG_DARKEST      = new Color(0x0D, 0x11, 0x17);  // deepest bg
    public static final Color BG_DARK         = new Color(0x16, 0x1B, 0x22);  // main bg
    public static final Color BG_CARD         = new Color(0x1C, 0x22, 0x2B);  // card / panel
    public static final Color BG_ELEVATED     = new Color(0x22, 0x2A, 0x35);  // elevated elements
    public static final Color BG_HOVER        = new Color(0x2A, 0x33, 0x41);  // hover state
    public static final Color BG_SELECTED     = new Color(0x1F, 0x3A, 0x5F);  // selected state

    // ─── Accent Colors ───────────────────────────────────────────────────────
    public static final Color ACCENT_BLUE     = new Color(0x58, 0xA6, 0xFF);  // primary accent
    public static final Color ACCENT_GREEN    = new Color(0x3F, 0xB9, 0x50);  // success / added
    public static final Color ACCENT_RED      = new Color(0xF8, 0x51, 0x49);  // danger / deleted
    public static final Color ACCENT_ORANGE   = new Color(0xE3, 0xB3, 0x41);  // warning / modified
    public static final Color ACCENT_PURPLE   = new Color(0xBC, 0x8C, 0xFF);  // branch / special
    public static final Color ACCENT_CYAN     = new Color(0x39, 0xC5, 0xCF);  // info / tags

    // ─── Text Colors ─────────────────────────────────────────────────────────
    public static final Color TEXT_PRIMARY    = new Color(0xE6, 0xED, 0xF3);  // main text
    public static final Color TEXT_SECONDARY  = new Color(0x89, 0x95, 0xA4);  // secondary text
    public static final Color TEXT_MUTED      = new Color(0x4A, 0x54, 0x63);  // muted / disabled
    public static final Color TEXT_LINK       = new Color(0x58, 0xA6, 0xFF);  // links

    // ─── Border Colors ───────────────────────────────────────────────────────
    public static final Color BORDER          = new Color(0x30, 0x38, 0x46);
    public static final Color BORDER_FOCUS    = new Color(0x58, 0xA6, 0xFF);

    // ─── Fonts ───────────────────────────────────────────────────────────────
    public static final Font FONT_TITLE       = new Font("JetBrains Mono", Font.BOLD, 20);
    public static final Font FONT_HEADING     = new Font("JetBrains Mono", Font.BOLD, 14);
    public static final Font FONT_BODY        = new Font("JetBrains Mono", Font.PLAIN, 12);
    public static final Font FONT_SMALL       = new Font("JetBrains Mono", Font.PLAIN, 11);
    public static final Font FONT_CODE        = new Font("JetBrains Mono", Font.PLAIN, 12);
    public static final Font FONT_MONO_BOLD   = new Font("JetBrains Mono", Font.BOLD, 12);

    // ─── Borders ─────────────────────────────────────────────────────────────
    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            BorderFactory.createEmptyBorder(12, 12, 12, 12)
        );
    }

    public static Border sectionBorder(String title) {
        return BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            " " + title + " ",
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            FONT_SMALL,
            TEXT_SECONDARY
        );
    }

    public static Border paddingBorder(int v, int h) {
        return BorderFactory.createEmptyBorder(v, h, v, h);
    }

    // ─── Status Colors ───────────────────────────────────────────────────────
    public static Color getStatusColor(String code) {
        return switch (code) {
            case "M"  -> ACCENT_ORANGE;
            case "A"  -> ACCENT_GREEN;
            case "D"  -> ACCENT_RED;
            case "R"  -> ACCENT_CYAN;
            case "??" -> TEXT_SECONDARY;
            case "UU", "AA", "DD" -> ACCENT_RED;
            default   -> TEXT_PRIMARY;
        };
    }
}
