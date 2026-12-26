/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/5107
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.glassmenus

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterWithin
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.shared.drawable.drawableColorHookPatch
import app.morphe.patches.shared.glassmenus.GLASS_MENUS_EXTENSION_CLASS
import app.morphe.patches.shared.glassmenus.installGlassMenusHooks
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.resourceLiteral
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.GLASS_MENUS
import app.morphe.patches.youtube.utils.settings.ResourceUtils.addPreference
import app.morphe.patches.youtube.utils.settings.settingsPatch
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

private const val DRAWABLE = "Landroid/graphics/drawable/Drawable;"
private const val LIST_POPUP = "Landroid/widget/ListPopupWindow;"
private const val PROGRESS_DIALOG = "Landroid/app/ProgressDialog;"

internal object AddToPlaylistViewFingerprint : Fingerprint(
    returnType = "Landroid/view/View;",
    filters = listOf(
        resourceLiteral(ResourceType.LAYOUT, "playlist_add_to_fragment")
    )
)

internal object PopupWindowFlyoutsFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/widget/PopupWindow;",
            name = "setOnDismissListener"
        )
    )
)

internal object TouchFeedbackConstructorFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/libraries/youtube/rendering/ui/spec/motion/TouchFeedbackDrawable;",
    name = "<init>",
    parameters = listOf(DRAWABLE),
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_DIRECT,
            definingClass = DRAWABLE,
            name = "<init>"
        ),
        methodCall(
            definingClass = DRAWABLE,
            name = "setCallback",
            location = MatchAfterWithin(10)
        )
    )
)

internal object MenuListPopupsFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        methodCall(definingClass = LIST_POPUP, name = "setDropDownGravity", parameters = listOf("I")),
        methodCall(definingClass = LIST_POPUP, name = "setAnchorView", parameters = listOf("Landroid/view/View;"), location = MatchAfterWithin(5)),
        methodCall(definingClass = LIST_POPUP, name = "show", parameters = listOf(), location = MatchAfterWithin(5))
    )
)

internal object DownloadProgressDialogsFingerprint : Fingerprint(
    filters = listOf(
        resourceLiteral(ResourceType.STRING, "offline_stream_selection_waiting"),
        methodCall(definingClass = PROGRESS_DIALOG, name = "show", parameters = listOf())
    )
)

@Suppress("unused")
val glassMenusPatch = bytecodePatch(
    GLASS_MENUS.title,
    GLASS_MENUS.summary,
) {
    compatibleWith(COMPATIBILITY_YOUTUBE)
    dependsOn(sharedExtensionPatch, settingsPatch, resourceMappingPatch, drawableColorHookPatch)

    execute {
        installGlassMenusHooks()

        AddToPlaylistViewFingerprint.method.apply {
            val returnIndex = implementation!!.instructions.indexOfLast { it.opcode == Opcode.RETURN_OBJECT }
            val resultRegister = getInstruction<OneRegisterInstruction>(returnIndex).registerA
            addInstruction(
                returnIndex,
                "invoke-static { v$resultRegister }, $GLASS_MENUS_EXTENSION_CLASS->onAddToPlaylistView(Landroid/view/View;)V"
            )
        }

        PopupWindowFlyoutsFingerprint.matchAll().forEach { match ->
            val dismissIndex = match.instructionMatches.last().index
            val popupRegister = match.method.getInstruction<FiveRegisterInstruction>(dismissIndex).registerC
            match.method.addInstruction(
                dismissIndex,
                "invoke-static { v$popupRegister }, $GLASS_MENUS_EXTENSION_CLASS->onPopupWindow(Landroid/widget/PopupWindow;)V"
            )
        }

        TouchFeedbackConstructorFingerprint.matchAll().forEach { match ->
            val superInitIndex = match.instructionMatches.first().index
            match.method.addInstruction(
                superInitIndex + 1,
                "invoke-static { p0, p1 }, $GLASS_MENUS_EXTENSION_CLASS->onWrappedDrawable(Landroid/graphics/drawable/Drawable;Landroid/graphics/drawable/Drawable;)V"
            )
        }

        MenuListPopupsFingerprint.matchAll().forEach { match ->
            val showIndex = match.instructionMatches.last().index
            val popupRegister = match.method.getInstruction<FiveRegisterInstruction>(showIndex).registerC
            match.method.addInstruction(
                showIndex + 1,
                "invoke-static { v$popupRegister }, $GLASS_MENUS_EXTENSION_CLASS->onListPopupWindow(Landroid/widget/ListPopupWindow;)V"
            )
        }

        DownloadProgressDialogsFingerprint.matchAll().forEach { match ->
            val showIndex = match.instructionMatches.last().index
            val dialogRegister = match.method.getInstruction<FiveRegisterInstruction>(showIndex).registerC
            match.method.addInstruction(
                showIndex + 1,
                "invoke-static { v$dialogRegister }, $GLASS_MENUS_EXTENSION_CLASS->onProgressDialogShown(Landroid/app/Dialog;)V"
            )
        }

        addPreference(
            arrayOf("SETTINGS: GLASS_MENUS"),
            GLASS_MENUS
        )
    }
}
