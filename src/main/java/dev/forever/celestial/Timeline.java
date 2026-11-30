package dev.forever.celestial;

import com.google.gson.Gson;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Set;

record Timeline(double duration, List<Cue> cues) {
    record Cue(double time, String type, String value) {}

    static Timeline load() throws IOException {
        var override = FMLPaths.CONFIGDIR.get().resolve("forever_celestial-timeline.json");
        try (Reader reader = Files.exists(override)
                ? Files.newBufferedReader(override)
                : new InputStreamReader(Timeline.class.getResourceAsStream(
                        "/assets/forever_celestial/timeline.json"), StandardCharsets.UTF_8)) {
            Timeline timeline = new Gson().fromJson(reader, Timeline.class);
            if (timeline == null || !(timeline.duration > 0 && timeline.duration <= 600)
                    || timeline.cues == null || timeline.cues.size() > 2048) {
                throw new IllegalArgumentException("Invalid timeline duration or cue count");
            }
            double previous = 0;
            for (Cue cue : timeline.cues) {
                if (cue == null || !(cue.time >= previous && cue.time < timeline.duration)
                        || cue.type == null || !Set.of("word", "form", "warn", "hit").contains(cue.type)
                        || cue.value == null || cue.value.isBlank() || cue.value.length() > 80
                        || ((cue.type.equals("warn") || cue.type.equals("hit"))
                            && !Set.of("sweep", "ring", "lunge").contains(cue.value))) {
                    throw new IllegalArgumentException("Invalid or unordered cue at " + previous);
                }
                previous = cue.time;
            }
            return new Timeline(timeline.duration, List.copyOf(timeline.cues));
        }
    }
}
