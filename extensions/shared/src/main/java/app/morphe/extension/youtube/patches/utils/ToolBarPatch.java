package app.morphe.extension.youtube.patches.utils;

import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.settings.Settings;

@SuppressWarnings("unused")
public class ToolBarPatch {

    private static boolean shouldHideMessages(Enum<?> icon) {
        return icon != null && "MESSAGE_BUBBLE_OVERLAP".equals(icon.name())
                && Settings.HIDE_TOOLBAR_MESSAGES_BUTTON.get();
    }

    public static void hideToolbarMessagesButton(Enum<?> icon, MenuItem item) {
        if (item != null && shouldHideMessages(icon)) {
            item.setVisible(false);
        }
    }

    public static void hookToolBar(Enum<?> buttonEnum, ImageView imageView) {
        final String enumString = buttonEnum.name();
        if (enumString.isEmpty() ||
                imageView == null ||
                !(imageView.getParent() instanceof View view)) {
            return;
        }

        Logger.printDebug(() -> "enumString: " + enumString);

        Utils.hideViewUnderCondition(shouldHideMessages(buttonEnum), view);

        hookToolBar(enumString, view);
        hookToolBarWithImageView(enumString, view, imageView);
    }

    private static void hookToolBar(String enumString, View parentView) {
    }

    private static void hookToolBarWithImageView(
            String enumString, View parentView, ImageView imageView) {
    }
}
