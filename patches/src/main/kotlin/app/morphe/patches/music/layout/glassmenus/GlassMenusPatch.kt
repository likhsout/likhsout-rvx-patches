/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/5123
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.layout.glassmenus

import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.patch.PatchList.GLASS_MENUS
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.addSwitchPreference
import app.morphe.patches.music.utils.settings.addTextPreference
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.drawable.drawableColorHookPatch
import app.morphe.patches.shared.glassmenus.installGlassMenusHooks
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.shared.misc.settings.preference.InputType

@Suppress("unused")
val glassMenusPatch = bytecodePatch(
    GLASS_MENUS.title,
    GLASS_MENUS.summary,
) {
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)
    dependsOn(sharedExtensionPatch, settingsPatch, resourceMappingPatch, drawableColorHookPatch)

    execute {
        installGlassMenusHooks()

        addSwitchPreference(CategoryType.GENERAL, "morphe_glass_menus", "false")
        addTextPreference(CategoryType.GENERAL, "morphe_glass_menus_opacity", "morphe_glass_menus", true, InputType.NUMBER)
        addTextPreference(CategoryType.GENERAL, "morphe_glass_menus_blur", "morphe_glass_menus", true, InputType.NUMBER)
        addTextPreference(CategoryType.GENERAL, "morphe_glass_menus_dim", "morphe_glass_menus", true, InputType.NUMBER)

        GLASS_MENUS.included = true
    }
}
