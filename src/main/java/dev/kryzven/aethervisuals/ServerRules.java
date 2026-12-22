package dev.kryzven.aethervisuals;

import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** config/aethervisuals-server.json: what a server allows other players to see. */
public class ServerRules {
    public boolean allowTitles = true;
    public boolean allowCustomTitles = true;
    public List<String> blockedTitleWords = List.of("admin", "moderator", "owner", "staff");

    public static ServerRules load(Path file) {
        var gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(file)) {
                ServerRules r = gson.fromJson(Files.readString(file), ServerRules.class);
                if (r != null) return r;
            } else {
                Files.writeString(file, gson.toJson(new ServerRules()));
            }
        } catch (IOException | RuntimeException e) {
            AetherVisuals.LOG.warn("Could not read {}, custom titles are disabled", file, e);
            ServerRules r = new ServerRules();
            r.allowCustomTitles = false;
            return r;
        }
        return new ServerRules();
    }

    public void apply(Look look) {
        if (!allowTitles) look.title = false;
        if (look.titlePreset != Look.TitlePreset.CUSTOM) return;
        String t = look.customTitle.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
        boolean blocked = blockedTitleWords != null
            && blockedTitleWords.stream().anyMatch(w -> w != null && !w.isBlank() && t.contains(w.toLowerCase(Locale.ROOT)));
        if (!allowCustomTitles || blocked) {
            look.title = false;
            look.customTitle = "";
        }
    }
}
