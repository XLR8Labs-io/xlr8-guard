package io.xlr8labs.guard.ui;

import io.xlr8labs.guard.Common;
import io.xlr8labs.guard.R;

/**
 * The three ways of choosing apps to clean, in the order the mode menu lists them. The preference values are
 * the ones the hooks read, so they cannot change.
 */
public enum BlockingMode
{
    ALL(Common.VALUE_MODE_AUTO, R.string.mode_all, R.string.mode_all_hint),
    SELECTED(Common.VALUE_MODE_BLACKLIST, R.string.mode_selected, R.string.mode_selected_hint),
    ALL_EXCEPT_SELECTED(Common.VALUE_MODE_WHITELIST, R.string.mode_all_except_selected, R.string.mode_all_except_selected_hint);

    public final String prefValue;
    public final int label;
    public final int hint;

    BlockingMode(String prefValue, int label, int hint)
    {
        this.prefValue = prefValue;
        this.label = label;
        this.hint = hint;
    }

    public static BlockingMode fromPref(String value)
    {
        for (BlockingMode mode : values())
        {
            if (mode.prefValue.equals(value))
                return mode;
        }

        return SELECTED;
    }
}
