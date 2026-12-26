package app.morphe.extension.youtube.settings.preference;

import android.content.Context;
import android.util.AttributeSet;

import app.morphe.extension.shared.settings.preference.CreditsDialogPreference;

/**
 * Displays the in-app Open-source licenses & Credits dialog in YouTube settings.
 */
@SuppressWarnings({"unused", "deprecation"})
public class CreditsPreference extends CreditsDialogPreference {

    public CreditsPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public CreditsPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public CreditsPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public CreditsPreference(Context context) {
        super(context);
    }
}
