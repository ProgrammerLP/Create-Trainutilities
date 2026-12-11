package net.adeptstack.client.doorSound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.RandomSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Measures how long a sound event plays, by reading the length of its Ogg Vorbis file. Uses the file that is
 * actually loaded, so a sound replaced by a resource pack is measured as well. Client only.
 */
public class SoundLengths {

    private static final byte[] VORBIS_IDENTIFICATION = "\u0001vorbis".getBytes(StandardCharsets.ISO_8859_1);
    private static final byte[] OGG_PAGE = "OggS".getBytes(StandardCharsets.ISO_8859_1);
    private static final Map<ResourceLocation, Integer> CACHE = new ConcurrentHashMap<>();

    /** Called on resource reloads, packs may have replaced sounds. */
    public static void clear() {
        CACHE.clear();
    }

    /** @return the length of the sound event in ticks, or -1 if it cannot be measured */
    public static int ticks(ResourceLocation soundEvent) {
        return CACHE.computeIfAbsent(soundEvent, SoundLengths::measure);
    }

    private static int measure(ResourceLocation soundEvent) {
        Minecraft minecraft = Minecraft.getInstance();
        WeighedSoundEvents events = minecraft.getSoundManager().getSoundEvent(soundEvent);
        if (events == null)
            return -1;
        // events with several variants are measured by one of them
        Sound sound = events.getSound(RandomSource.create());
        if (sound == null || sound == SoundManager.EMPTY_SOUND || sound == SoundManager.INTENTIONALLY_EMPTY_SOUND)
            return -1;

        Optional<Resource> resource = minecraft.getResourceManager().getResource(sound.getPath());
        if (resource.isEmpty())
            return -1;
        try (InputStream in = resource.get().open()) {
            double seconds = oggSeconds(in.readAllBytes());
            return seconds > 0 ? (int) Math.round(seconds * 20) : -1;
        } catch (IOException | RuntimeException e) {
            return -1;
        }
    }

    /** Length of an Ogg Vorbis file: granule position of the last page divided by the sample rate. */
    static double oggSeconds(byte[] data) {
        int header = indexOf(data, VORBIS_IDENTIFICATION, 0);
        if (header < 0 || header + 16 > data.length)
            return -1;
        long sampleRate = readLittleEndian(data, header + 12, 4);

        int lastPage = -1;
        for (int i = indexOf(data, OGG_PAGE, 0); i >= 0; i = indexOf(data, OGG_PAGE, i + 1))
            lastPage = i;
        if (lastPage < 0 || lastPage + 14 > data.length || sampleRate <= 0)
            return -1;
        long granule = readLittleEndian(data, lastPage + 6, 8);
        return granule / (double) sampleRate;
    }

    private static long readLittleEndian(byte[] data, int offset, int bytes) {
        long value = 0;
        for (int i = bytes - 1; i >= 0; i--)
            value = (value << 8) | (data[offset + i] & 0xFF);
        return value;
    }

    private static int indexOf(byte[] data, byte[] pattern, int from) {
        outer:
        for (int i = from; i <= data.length - pattern.length; i++) {
            for (int j = 0; j < pattern.length; j++)
                if (data[i + j] != pattern[j])
                    continue outer;
            return i;
        }
        return -1;
    }
}
