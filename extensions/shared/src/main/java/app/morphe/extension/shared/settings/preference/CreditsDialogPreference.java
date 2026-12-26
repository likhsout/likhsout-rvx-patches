/*
 * Copyright (C) 2026 likhsout
 *
 * This file is part of the likhsout-rvx-patches project:
 * https://github.com/likhsout/likhsout-rvx-patches
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * Preserves the verbatim Morphe NOTICE and upstream open-source attributions
 * inside the patched application UI in accordance with GPLv3 Sections 5(d) and 7.
 */

package app.morphe.extension.shared.settings.preference;

import android.app.AlertDialog;
import android.content.Context;
import android.preference.Preference;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Displays an in-app Open-source licenses & Credits dialog containing the verbatim Morphe NOTICE,
 * accurate upstream attributions, and GPLv3 license information.
 */
@SuppressWarnings({"unused", "deprecation"})
public class CreditsDialogPreference extends Preference {

    private static final String DIALOG_TITLE = "Open-source licenses & credits";

    private static final String DIALOG_CONTENT =
            "ABOUT LIKHSOUT RVX PATCHES\n" +
            "━━━━━━━━━━━━━━━━━━━━━━\n" +
            "Likhsout RVX Patches (https://github.com/likhsout/likhsout-rvx-patches) is an " +
            "independent, community-maintained derivative patch bundle licensed under the " +
            "GNU General Public License v3.0.\n\n" +
            "This project is modified by likhsout and is NOT affiliated with, endorsed by, " +
            "or officially supported by Morphe, ReVanced, anddea, inotia00, microG, or Google.\n\n" +

            "UPSTREAM CREDITS & ATTRIBUTION\n" +
            "━━━━━━━━━━━━━━━━━━━━━━\n" +
            "• Morphe\n" +
            "  https://github.com/MorpheApp/morphe-patches\n" +
            "  https://github.com/MorpheApp/morphe-patcher\n" +
            "  Morphe patcher framework, extension architecture, GmsCore support, " +
            "spoof/playback, lyrics, animated artwork, and original Morphe patches.\n\n" +
            "• ReVanced\n" +
            "  https://github.com/ReVanced/revanced-patches\n" +
            "  Original ReVanced patches, bytecode hooks, and open-source foundations.\n\n" +
            "• anddea (RVX)\n" +
            "  https://github.com/anddea/revanced-patches\n" +
            "  RVX patches, UI/layout customizations, and extensions.\n\n" +
            "• inotia00\n" +
            "  https://github.com/inotia00/revanced-patches\n" +
            "  ReVanced Extended foundations and patches.\n\n" +
            "• microG & Morphe MicroG-RE\n" +
            "  https://github.com/microg/GmsCore\n" +
            "  https://github.com/MorpheApp/MicroG-RE\n" +
            "  Open-source Google Play Services re-implementation.\n\n" +
            "• Community & Third-Party Libraries\n" +
            "  SponsorBlock, Return YouTube Dislike, DeArrow, OkHttp, Gson, " +
            "Android Hidden API Bypass, AndroidX, Protocol Buffers, QuackJS, " +
            "Lucide / Google Material / Fluent UI / Phosphor / Tabler Icons, " +
            "and Lyrics reading dictionaries (CLDR, Kuromoji/SudachiDict, " +
            "pinyin-pro-data, rime-cantonese, Unihan).\n\n" +

            "MORPHE NOTICE (VERBATIM)\n" +
            "━━━━━━━━━━━━━━━━━━━━━━\n" +
            "Morphe NOTICE\n\n" +
            "https://github.com/MorpheApp/morphe-patches\n\n" +
            "=============\n\n" +
            "GPLv3 Section 7b: Preservation of User Notices\n\n" +
            "All derivative works (source code and binaries) must include this\n" +
            "NOTICE text and provide it to the software user.\n\n" +
            "Portions of this software are provided \"AS IS\" by the Morphe software project.\n" +
            "Any express or implied warranties, including the implied warranties of\n" +
            "merchantability and fitness for a particular purpose, are disclaimed.\n\n\n" +
            "GPLv3 Section 7c: Prohibiting Misrepresentation of Origin\n\n" +
            "You are prohibited from misrepresenting the origin of the Program,\n" +
            "and modified versions of the Program must be identified and marked in\n" +
            "reasonable ways as different from the original version so as not to cause\n" +
            "confusion regarding their origin.\n\n\n" +
            "GPLv3 Section 7e: Declining Grant of Trademark Rights\n\n" +
            "This License does not grant any rights or permission under trademark law\n" +
            "to use the name \"Morphe\" or any of the Program's trade names, trademarks,\n" +
            "service marks, or logos.\n\n" +

            "GNU GENERAL PUBLIC LICENSE v3.0\n" +
            "━━━━━━━━━━━━━━━━━━━━━━\n" +
            "https://www.gnu.org/licenses/gpl-3.0.html\n\n" +
            "This program is free software: you can redistribute it and/or modify it " +
            "under the terms of the GNU General Public License as published by the " +
            "Free Software Foundation, version 3 of the License.";

    {
        setOnPreferenceClickListener(pref -> {
            showDialog(pref.getContext());
            return true;
        });
    }

    public CreditsDialogPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public CreditsDialogPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public CreditsDialogPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public CreditsDialogPreference(Context context) {
        super(context);
    }

    private static void showDialog(Context context) {
        int paddingPx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 20, context.getResources().getDisplayMetrics()
        );

        TextView textView = new TextView(context);
        textView.setText(DIALOG_CONTENT);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        textView.setPadding(paddingPx, paddingPx / 2, paddingPx, paddingPx);
        textView.setTextIsSelectable(true);
        Linkify.addLinks(textView, Linkify.WEB_URLS);
        textView.setMovementMethod(LinkMovementMethod.getInstance());

        ScrollView scrollView = new ScrollView(context);
        scrollView.addView(textView);

        new AlertDialog.Builder(context)
                .setTitle(DIALOG_TITLE)
                .setView(scrollView)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }
}
