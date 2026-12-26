/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/5107
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.glassmenus

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterWithin
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.shared.drawable.addDrawableColorObserver
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.resourceLiteral
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod

internal const val GLASS_MENUS_EXTENSION_CLASS =
    "Lapp/morphe/extension/shared/patches/glassmenus/GlassMenusPatch;"

internal object BottomSheetLayoutFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.LAYOUT, "design_bottom_sheet_dialog")
    )
)

internal object FragmentDialogStartFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/app/Dialog;",
            name = "show",
            parameters = listOf(),
            returnType = "V"
        ),
        methodCall(
            definingClass = "Landroid/app/Dialog;",
            name = "getWindow",
            location = MatchAfterWithin(5)
        ),
        methodCall(
            definingClass = "Landroid/view/Window;",
            name = "getDecorView",
            location = MatchAfterWithin(5)
        )
    )
)

internal object GlassMenusIsPatchIncludedFingerprint : Fingerprint(
    definingClass = GLASS_MENUS_EXTENSION_CLASS,
    name = "isPatchIncluded",
    returnType = "Z",
    parameters = listOf(),
)

context(_: BytecodePatchContext)
internal fun installGlassMenusHooks() {
    val bottomSheetClass = BottomSheetLayoutFingerprint.classDef
    val existingOnAttached = bottomSheetClass.methods.firstOrNull {
        it.name == "onAttachedToWindow" && it.parameters.isEmpty() && it.returnType == "V"
    }
    if (existingOnAttached != null) {
        existingOnAttached.addInstruction(
            0,
            "invoke-static { p0 }, $GLASS_MENUS_EXTENSION_CLASS->onBottomSheetDialog(Landroid/app/Dialog;)V"
        )
    } else {
        val superClass = bottomSheetClass.superclass ?: "Landroid/app/Dialog;"
        val onAttached = ImmutableMethod(
            bottomSheetClass.type,
            "onAttachedToWindow",
            emptyList(),
            "V",
            AccessFlags.PUBLIC.value,
            null,
            null,
            MutableMethodImplementation(2),
        ).toMutable().apply {
            addInstruction(
                0,
                "invoke-static { p0 }, $GLASS_MENUS_EXTENSION_CLASS->onBottomSheetDialog(Landroid/app/Dialog;)V"
            )
            addInstruction(
                1,
                "invoke-super { p0 }, $superClass->onAttachedToWindow()V"
            )
            addInstruction(2, "return-void")
        }
        bottomSheetClass.methods.add(onAttached)
    }

    FragmentDialogStartFingerprint.let { match ->
        val showIndex = match.instructionMatches.first().index
        val dialogRegister = match.method.getInstruction<FiveRegisterInstruction>(showIndex).registerC
        match.method.addInstruction(
            showIndex + 1,
            "invoke-static { v$dialogRegister }, $GLASS_MENUS_EXTENSION_CLASS->onDialogShown(Landroid/app/Dialog;)V"
        )
    }

    addDrawableColorObserver(
        "$GLASS_MENUS_EXTENSION_CLASS->onLithoBackgroundColor(Landroid/graphics/drawable/Drawable;I)V"
    )

    GlassMenusIsPatchIncludedFingerprint.method.returnEarly(true)
}
