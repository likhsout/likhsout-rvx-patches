package app.morphe.extension.music.patches.misc;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.GuardedBy;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

import app.morphe.extension.music.patches.lyrics.LyricsManager;
import app.morphe.extension.music.patches.misc.requests.PlaylistRequest;
import app.morphe.extension.music.settings.Settings;
import app.morphe.extension.music.shared.VideoInformation;
import app.morphe.extension.music.utils.VideoUtils;
import app.morphe.extension.shared.utils.Logger;

@SuppressWarnings("unused")
public class AlbumMusicVideoPatch {

    public enum RedirectType {
        REDIRECT,
        ON_CLICK,
        ON_LONG_CLICK
    }

    private static final RedirectType REDIRECT_TYPE =
            Settings.DISABLE_MUSIC_VIDEO_IN_ALBUM_REDIRECT_TYPE.get();

    private static final boolean DISABLE_MUSIC_VIDEO_IN_ALBUM =
            Settings.DISABLE_MUSIC_VIDEO_IN_ALBUM.get();

    private static final String YOUTUBE_MUSIC_ALBUM_PREFIX = "OLAK";

    private static volatile boolean isVideoLaunched = false;

    @NonNull
    private static volatile String playerResponseVideoId = "";

    @NonNull
    private static volatile String currentVideoId = "";
    private static volatile boolean automaticRedirectLaunched;

    @Nullable
    private static volatile PendingRedirect pendingRedirect;

    /** Album metadata keyed by the music-video id the player exposes. */
    @GuardedBy("itself")
    private static final Map<String, PlaylistRequest.Song> lastSongs = new LinkedHashMap<>() {
        private static final int NUMBER_OF_LAST_VIDEO_IDS_TO_TRACK = 10;

        @Override
        protected boolean removeEldestEntry(Map.Entry eldest) {
            return size() > NUMBER_OF_LAST_VIDEO_IDS_TO_TRACK;
        }
    };

    private static boolean isEnabled() {
        return DISABLE_MUSIC_VIDEO_IN_ALBUM;
    }

    private static RedirectType redirectType() {
        return REDIRECT_TYPE;
    }

    /**
     * Injection point.
     */
    public static void newPlayerResponse(@NonNull String videoId, @NonNull String playlistId, final int playlistIndex) {
        if (!isEnabled()) {
            return;
        }
        if (!playlistId.startsWith(YOUTUBE_MUSIC_ALBUM_PREFIX)) {
            return;
        }
        if (playlistIndex < 0) {
            return;
        }
        if (playerResponseVideoId.equals(videoId)) {
            return;
        }
        playerResponseVideoId = videoId;

        // Fetch.
        PlaylistRequest.fetchRequestIfNeeded(videoId, playlistId, playlistIndex);
    }

    /**
     * Injection point.
     */
    public static void newVideoLoaded(@NonNull String videoId) {
        if (!isEnabled()) {
            return;
        }
        if (currentVideoId.equals(videoId)) {
            return;
        }
        pendingRedirect = null;
        automaticRedirectLaunched = false;
        currentVideoId = videoId;
        checkVideo(videoId);
    }

    private static void checkVideo(@NonNull String videoId) {
        try {
            PlaylistRequest request = PlaylistRequest.getRequestForVideoId(videoId);
            if (request == null) {
                return;
            }
            PlaylistRequest.Song song = request.getSong();
            if (song == null || song.getVideoId().isEmpty()) {
                Logger.printDebug(() -> "Official song not found, videoId: " + videoId);
                return;
            }
            String songId = song.getVideoId();
            boolean firstSeen;
            synchronized (lastSongs) {
                firstSeen = lastSongs.put(videoId, song) == null;
            }
            LyricsManager.onAlbumSongResolved(videoId);
            if (firstSeen) {
                Logger.printDebug(() -> "Official song found, videoId: " + videoId + ", songId: " + songId);
                if (redirectType() == RedirectType.REDIRECT) {
                    openMusic(videoId, songId, RedirectType.REDIRECT);
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "check failure", ex);
        }
    }

    /**
     * Returns album metadata already resolved for a music-video id.
     *
     * <p>The lyrics manager uses this non-blocking accessor on the main thread. The request itself
     * is resolved by {@link #checkVideo(String)} before this method is called.
     */
    @Nullable
    public static PlaylistRequest.Song getSong(@NonNull String videoId) {
        synchronized (lastSongs) {
            return lastSongs.get(videoId);
        }
    }

    // A tap can arrive while the album lookup is still running. Keep one gesture
    // for this playback and fall back to the native tap if no recording matches.
    private static final class PendingRedirect {
        final String videoId;
        final RedirectType trigger;
        final Runnable fallback;

        PendingRedirect(String videoId, RedirectType trigger, Runnable fallback) {
            this.videoId = videoId;
            this.trigger = trigger;
            this.fallback = fallback;
        }

        void complete(@Nullable PlaylistRequest.Song song) {
            if (pendingRedirect != this) return;
            pendingRedirect = null;
            if (!shouldRedirect(videoId, trigger)) return;
            if (song == null) fallback.run();
            else openMusic(videoId, song.getVideoId(), trigger);
        }
    }

    private static boolean shouldRedirect(@NonNull String sourceVideoId, @NonNull RedirectType trigger) {
        return isEnabled() && redirectType() == trigger && sourceVideoId.equals(VideoInformation.getVideoId());
    }

    /**
     * Injection point.
     */
    public static boolean openMusic() {
        return openMusic(RedirectType.ON_CLICK, () -> {});
    }

    private static boolean openMusic(RedirectType trigger, Runnable fallback) {
        try {
            String videoId = VideoInformation.getVideoId();
            if (!shouldRedirect(videoId, trigger)) return false;

            PlaylistRequest request = PlaylistRequest.getRequestForVideoId(videoId);
            PlaylistRequest.Song song = getSong(videoId);
            if (song != null && !song.getVideoId().isEmpty()) {
                pendingRedirect = null;
                openMusic(videoId, song.getVideoId(), trigger);
                return true;
            }
            if (request == null) return false;
            PendingRedirect existing = pendingRedirect;
            if (existing != null && existing.videoId.equals(videoId) && existing.trigger == trigger) return true;

            PendingRedirect pending = new PendingRedirect(videoId, trigger, fallback);
            pendingRedirect = pending;
            VideoUtils.runOnBackgroundThread(() -> {
                PlaylistRequest.Song resolved = request.getSong();
                VideoUtils.runOnMainThread(() -> {
                    if (PlaylistRequest.getRequestForVideoId(videoId) == request) pending.complete(resolved);
                    else if (pendingRedirect == pending) pendingRedirect = null;
                });
            });
            return true;
        } catch (Exception ex) {
            Logger.printException(() -> "openMusic failure", ex);
            return false;
        }
    }

    private static void openMusic(@NonNull String sourceVideoId, @NonNull String songId, @NonNull RedirectType trigger) {
        try {
            VideoUtils.runOnMainThreadDelayed(() -> {
                // A lookup or tap can complete after the user has moved to another track or mode.
                if (!shouldRedirect(sourceVideoId, trigger)) return;
                if (trigger == RedirectType.REDIRECT) {
                    if (automaticRedirectLaunched) return;
                    automaticRedirectLaunched = true;
                }
                isVideoLaunched = true;
                // Only newVideoLoaded can confirm that playback actually changed.
                VideoUtils.openInYouTubeMusic(songId);
                VideoUtils.runOnMainThreadDelayed(() -> isVideoLaunched = false, 3000);
            }, trigger == RedirectType.REDIRECT ? 1500 : 0);

        } catch (Exception ex) {
            Logger.printException(() -> "openMusic failure", ex);
        }
    }

    /**
     * Injection point.
     */
    public static void setAudioVideoSwitchToggleOnLongClickListener(View view) {
        if (!isEnabled() || redirectType() != RedirectType.ON_LONG_CLICK) return;
        view.setOnLongClickListener(v -> openMusic(RedirectType.ON_LONG_CLICK, () -> {}));
        view.setOnTouchListener(new SwitchTouchListener(view,
                () -> isEnabled() && redirectType() == RedirectType.ON_LONG_CLICK));
    }

    // The draggable switch handles DOWN itself and calls performClick on UP (9.45).
    // Let it handle taps and drags, but consume the rest of a successful hold.
    static final class SwitchTouchListener implements View.OnTouchListener, Runnable {
        private final View view;
        private final BooleanSupplier enabled;
        private float startX, startY;
        private int slop;
        private boolean handled;

        SwitchTouchListener(View view, BooleanSupplier enabled) {
            this.enabled = enabled;
            this.view = view;
        }

        @Override
        public void run() {
            if (view.isEnabled() && view.isShown()) {
                view.cancelLongPress();
                handled = view.performLongClick();
            }
        }

        @Override
        public boolean onTouch(View v, MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                handled = false;
                view.removeCallbacks(this);
                if (enabled.getAsBoolean()) {
                    startX = event.getX();
                    startY = event.getY();
                    slop = ViewConfiguration.get(v.getContext()).getScaledTouchSlop();
                    view.postDelayed(this, ViewConfiguration.getLongPressTimeout());
                }
            } else if (action != MotionEvent.ACTION_MOVE
                    || Math.abs(event.getX() - startX) > slop
                    || Math.abs(event.getY() - startY) > slop) {
                view.removeCallbacks(this);
            }
            if (handled && (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)) {
                view.setPressed(false);
            }
            return handled;
        }
    }

    /**
     * Injection point.
     */
    public static boolean hideSnackBar() {
        return isEnabled() && isVideoLaunched;
    }

}
