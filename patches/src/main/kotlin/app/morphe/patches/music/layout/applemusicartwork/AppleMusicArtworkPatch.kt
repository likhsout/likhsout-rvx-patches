/*
 * Copyright 2026 Morphe.
 * Adapted from the Morphe implementation by Arch and LisoUseInAIKyrios for RVX.
 * https://github.com/MorpheApp/morphe-patches/pull/5082
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.layout.applemusicartwork

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterWithin
import app.morphe.patcher.checkCast
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.patch.PatchList.APPLE_MUSIC_ANIMATED_ARTWORK
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.addSwitchPreference
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.resourceLiteral
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.shared.misc.media.MediaSessionSetMetadataFingerprint
import app.morphe.patches.shared.misc.media.MediaSessionSetPlaybackStateFingerprint
import app.morphe.patches.shared.misc.media.hookMediaSessionArgument
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction

private const val EXTENSION_CLASS =
    "Lapp/morphe/extension/music/patches/applemusicartwork/AppleMusicArtworkPatch;"

private const val AUTO_CROP_IMAGE_VIEW =
    "Lcom/google/android/apps/youtube/music/ui/image/AutoCropImageView;"

internal object PlayerThumbnailConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "player_thumbnail"),
        checkCast(AUTO_CROP_IMAGE_VIEW),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            type = AUTO_CROP_IMAGE_VIEW,
            location = MatchAfterWithin(10)
        )
    )
)

@Suppress("unused")
val appleMusicArtworkPatch = bytecodePatch(
    APPLE_MUSIC_ANIMATED_ARTWORK.title,
    APPLE_MUSIC_ANIMATED_ARTWORK.summary,
    default = false,
) {
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)
    dependsOn(sharedExtensionPatch, settingsPatch, resourceMappingPatch)

    execute {
        PlayerThumbnailConstructorFingerprint.let {
            val index = it.instructionMatches.last().index
            it.method.apply {
                val register = getInstruction<TwoRegisterInstruction>(index).registerA
                addInstruction(
                    index + 1,
                    "invoke-static { v$register }, $EXTENSION_CLASS->setPlayerThumbnail(Landroid/widget/ImageView;)V"
                )
            }
        }

        MediaSessionSetMetadataFingerprint.hookMediaSessionArgument(
            "$EXTENSION_CLASS->onSetMetadata(Landroid/media/MediaMetadata;)V"
        )
        MediaSessionSetPlaybackStateFingerprint.hookMediaSessionArgument(
            "$EXTENSION_CLASS->onSetPlaybackState(Landroid/media/session/PlaybackState;)V"
        )

        addSwitchPreference(
            CategoryType.PLAYER,
            "revanced_apple_music_artwork",
            "false"
        )
        APPLE_MUSIC_ANIMATED_ARTWORK.included = true
    }
}
