package com.example.stepmarket;

import java.util.Locale;

/**
 * The 16 market colors. The market moves colors, not individual blocks:
 * every block belongs to exactly one color (see {@link ColorMapper}).
 */
public enum MarketColor {
    WHITE("White", 0xF9FFFE),
    ORANGE("Orange", 0xF9801D),
    MAGENTA("Magenta", 0xC74EBD),
    LIGHT_BLUE("Light Blue", 0x3AB3DA),
    YELLOW("Yellow", 0xFED83D),
    LIME("Lime", 0x80C71F),
    PINK("Pink", 0xF38BAA),
    GRAY("Gray", 0x474F52),
    LIGHT_GRAY("Light Gray", 0x9D9D97),
    CYAN("Cyan", 0x169C9C),
    PURPLE("Purple", 0x8932B8),
    BLUE("Blue", 0x3C44AA),
    BROWN("Brown", 0x835432),
    GREEN("Green", 0x5E7C16),
    RED("Red", 0xB02E26),
    BLACK("Black", 0x1D1D21);

    public static final MarketColor[] VALUES = values();

    public final String displayName;
    public final int rgb;
    /** Lowercase id such as "light_blue", used to match block names like light_blue_wool. */
    public final String key;

    MarketColor(String displayName, int rgb) {
        this.displayName = displayName;
        this.rgb = rgb;
        this.key = name().toLowerCase(Locale.ROOT);
    }
}
