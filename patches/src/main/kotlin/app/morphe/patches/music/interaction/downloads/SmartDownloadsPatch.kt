package app.morphe.patches.music.interaction.downloads

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.UNLOCK_SMART_DOWNLOADS
import app.morphe.patches.music.utils.playservice.is_7_25_or_greater
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.addListPreference
import app.morphe.patches.music.utils.settings.addSwitchPreference
import app.morphe.patches.music.video.information.videoIdHook
import app.morphe.patches.music.video.information.videoInformationPatch
import app.morphe.patches.shared.misc.fix.proto.parseByteArrayWithRegistryMethodRef
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter

private const val EXTENSION_CLASS =
    "Lapp/morphe/extension/music/patches/downloads/SmartDownloads;"

@Suppress("unused")
val unlockSmartDownloadsPatch = bytecodePatch(
    UNLOCK_SMART_DOWNLOADS.title,
    UNLOCK_SMART_DOWNLOADS.summary,
) {
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)
    dependsOn(downloadsPatch, videoInformationPatch)

    execute {
        if (!is_7_25_or_greater) return@execute

        val resolver = ResolveCommandFingerprint.method
        val commandType = resolver.parameterTypes.first().toString()
        val defaultCommand = protoDefaultInstance(commandType)
        val runnerClass = ResolveCommandFingerprint.classDef

        runnerClass.interfaces.add("Lapp/morphe/extension/music/patches/downloads/SmartDownloads\$Runner;")

        val requestMethod = ImmutableMethod(
            runnerClass.type,
            "rvxRequestDownload",
            listOf(
                ImmutableMethodParameter("[B", null, null),
                ImmutableMethodParameter("Ljava/util/Map;", null, null),
            ),
            "V",
            AccessFlags.PUBLIC.value,
            null,
            null,
            MutableMethodImplementation(5),
        ).toMutable().apply {
            addInstructions(
                0,
                """
                    sget-object v0, $defaultCommand
                    invoke-static { }, $GET_GENERATED_REGISTRY
                    move-result-object v1
                    invoke-static { v0, p1, v1 }, ${parseByteArrayWithRegistryMethodRef.get()!!}
                    move-result-object v0
                    check-cast v0, $commandType
                    invoke-virtual { p0, v0, p2 }, $resolver
                    return-void
                """
            )
        }
        runnerClass.methods.add(requestMethod)

        resolver.addInstruction(
            0,
            "invoke-static { p0 }, $EXTENSION_CLASS->onRunner(Ljava/lang/Object;)V"
        )

        videoIdHook("$EXTENSION_CLASS->onSongPlayed(Ljava/lang/String;)V")

        addSwitchPreference(
            CategoryType.MISC,
            "revanced_smart_downloads_listened",
            "false"
        )
        addListPreference(
            CategoryType.MISC,
            "revanced_smart_downloads_limit",
            "revanced_smart_downloads_listened"
        )
        UNLOCK_SMART_DOWNLOADS.included = true
    }
}
