package yousef.cordshud;

import java.util.regex.Pattern;
import org.geysermc.geyser.session.GeyserSession;
import yousef.hudshare.HudShare;

/** Puts one player's coordinates in the message all HUD mods share. Only touched on the player's Geyser thread. */
final class Channel {
    private static final Pattern TOKEN = Pattern.compile("[A-Z0-9]");

    final GeyserSession session;
    private boolean started;
    private String last = "";
    private String tokens = "";

    Channel(GeyserSession session) {
        this.session = session;
    }

    /** What the FPS mod shows, "off" if its line is hidden. */
    String fpsLine() {
        String line = HudShare.raw(session, "fpshud");
        return line.isEmpty() ? "off" : line;
    }

    /** 'L' or 'R' for the side the minimap is on, or 0 if it's off or not there. */
    char minimapSide() {
        String map = HudShare.raw(session, "minimap");
        return map.startsWith("m1") && map.length() > 6 ? map.charAt(6) : 0;
    }

    /**
     * Every tick, with whether Bedrock's own coordinates are saved as on. Puts that in place after joining, and from
     * then on returns what the player has now, which Geyser's own settings menu can change too.
     */
    boolean bedrocks(boolean saved) {
        if (!started) {
            if (!session.isSpawned()) {
                return saved;
            }
            started = true;
            showBedrocks(saved);
        }
        return session.getPreferencesCache().isPrefersShowCoordinates();
    }

    void showBedrocks(boolean show) {
        if (session.getPreferencesCache().isPrefersShowCoordinates() != show) {
            session.getPreferencesCache().setPrefersShowCoordinates(show);
            session.getPreferencesCache().updateShowCoordinates();
        }
    }

    /** Every tick, with what to show. */
    void tick(String text) {
        if (text.equals(CordsText.NOTHING)) {
            HudShare.small(session, "cordshud", text, "", "");
            return;
        }
        String places = text.substring(0, CordsText.HEADER);
        if (!places.equals(last)) {
            last = places;
            tokens = TOKEN.matcher(places.replace(".", "")).replaceAll("y$0");
        }
        HudShare.small(session, "cordshud", text, tokens, text.substring(CordsText.HEADER));
    }
}
