package net.adeptstack.client.doorSound;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import dev.architectury.registry.ReloadListenerRegistry;
import net.adeptstack.Main;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client side registry of all door sounds, loaded from {@code assets/<namespace>/train_door_sounds/<name>.json}
 * in the mod and in resource packs. Resource packs add their own definitions next to the built in ones.
 * <p>
 * Format, every field except one of the sounds is optional:
 * <pre>
 * {
 *   "name": "translation.key.or.plain.text",
 *   "icon": "namespace:textures/item/some_icon.png",
 *   "open": "namespace:some_sound_event",
 *   "close": "namespace:some_sound_event",
 *   "open_duration": 40,
 *   "close_duration": 40,
 *   "sort": 100
 * }
 * </pre>
 * A definition without "open" and "close" counts as "no sound". The durations are the lengths of the door
 * animations in ticks, without them the length of the sound file is used.
 */
public class DoorSoundRegistry extends SimpleJsonResourceReloadListener {

    public static final String DIRECTORY = "train_door_sounds";

    private static final Gson GSON = new GsonBuilder().create();
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int DEFAULT_SORT = 1000;

    // has to come after GSON: static fields are initialized in order, and the constructor passes GSON on
    public static final DoorSoundRegistry INSTANCE = new DoorSoundRegistry();

    private Map<ResourceLocation, DoorSoundDefinition> definitions = Map.of();
    private List<DoorSoundDefinition> sorted = List.of();

    private DoorSoundRegistry() {
        super(GSON, DIRECTORY);
    }

    public static void register() {
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, INSTANCE, Main.asResource("door_sounds"));
    }

    @Nullable
    public DoorSoundDefinition get(ResourceLocation id) {
        return definitions.get(id);
    }

    /** @return all definitions, in the order they are shown in the screen */
    public List<DoorSoundDefinition> all() {
        return sorted;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> jsons, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, DoorSoundDefinition> loaded = new HashMap<>();
        jsons.forEach((id, json) -> {
            try {
                loaded.put(id, parse(id, GsonHelper.convertToJsonObject(json, "door sound")));
            } catch (Exception e) {
                LOGGER.error("Skipping invalid door sound definition {}: {}", id, e.getMessage());
            }
        });

        // packs may have replaced sound files, measure them again
        SoundLengths.clear();
        definitions = Map.copyOf(loaded);
        sorted = loaded.values()
                .stream()
                .sorted(Comparator.comparingInt(DoorSoundDefinition::sort)
                        .thenComparing(definition -> definition.id().toString()))
                .toList();
        LOGGER.info("Loaded {} door sounds", sorted.size());
    }

    private static DoorSoundDefinition parse(ResourceLocation id, JsonObject json) {
        String name = GsonHelper.getAsString(json, "name", id.toString());
        return new DoorSoundDefinition(id,
                // plain text works as well, it is shown as is when there is no translation for it
                Component.translatableWithFallback(name, name),
                optionalLocation(json, "icon"),
                optionalLocation(json, "open"),
                optionalLocation(json, "close"),
                optionalInt(json, "open_duration"),
                optionalInt(json, "close_duration"),
                optionalLocation(json, "warning"),
                optionalInt(json, "warning_duration"),
                GsonHelper.getAsInt(json, "sort", DEFAULT_SORT));
    }

    @Nullable
    private static Integer optionalInt(JsonObject json, String key) {
        return json.has(key) ? GsonHelper.getAsInt(json, key) : null;
    }

    @Nullable
    private static ResourceLocation optionalLocation(JsonObject json, String key) {
        if (!json.has(key))
            return null;
        return ResourceLocation.parse(GsonHelper.getAsString(json, key));
    }
}
