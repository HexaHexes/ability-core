//? if forge {
/*
package org.bitwisemadness.abilitycore.sync;

import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;
import org.bitwisemadness.abilitycore.registry.DefinitionOverlay;
import org.bitwisemadness.abilitycore.registry.DefinitionOverlays;
import org.slf4j.Logger;

/^*
 * The definition-overlay sync (this line's replacement for NeoForge's
 * {@code .synced(CODEC, false)} data-map registration): the server's full
 * overlay map pushed to one client - on login and after every datapack
 * reload - so menus render the same merged definitions the server charges
 * against.
 *
 * <p>Each entry is its ability id plus the overlay rendered through the
 * same codec the datapack files parse with ({@code docs/datapack-
 * overrides.md}), so the wire carries exactly the JSON shape. A malformed
 * entry from a future server is dropped with a log, never a disconnect -
 * the pane simply shows the base definition for that id.</p>
 *
 * @param overlays the server's overlay map (unmodifiable)
 ^/
public record DefinitionOverlaySync(Map<ResourceLocation, DefinitionOverlay> overlays) {

    private static final Logger LOGGER = LogUtils.getLogger();

    /^* Wire bound: overlays are datapack-authored, never near this many. ^/
    private static final int MAX_ENTRIES = 4096;

    /^* Writes the wire form: count, then id + codec-rendered overlay. ^/
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(overlays.size());
        overlays.forEach((id, overlay) -> {
            buffer.writeUtf(id.toString());
            buffer.writeJsonWithCodec(DefinitionOverlay.CODEC, overlay);
        });
    }

    /^*
     * Reads what {@link #encode} wrote. An entry that fails its codec is
     * dropped with a log; the read itself is length-prefixed, so the buffer
     * stays aligned for the entries after it.
     ^/
    public static DefinitionOverlaySync decode(FriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_ENTRIES) {
            throw new IllegalArgumentException(
                    "corrupt definition overlay sync entry count: " + count);
        }
        Map<ResourceLocation, DefinitionOverlay> loaded = new HashMap<>(count);
        for (int i = 0; i < count; i++) {
            String id = buffer.readUtf();
            DefinitionOverlay overlay;
            try {
                overlay = buffer.readJsonWithCodec(DefinitionOverlay.CODEC);
            } catch (RuntimeException e) {
                LOGGER.warn("Dropping undecodable definition overlay for {}: {}",
                        id, e.getMessage());
                continue;
            }
            try {
                loaded.put(new ResourceLocation(id), overlay);
            } catch (RuntimeException e) {
                LOGGER.warn("Dropping definition overlay with bad id '{}': {}", id, e.getMessage());
            }
        }
        return new DefinitionOverlaySync(Map.copyOf(loaded));
    }

    /^* Client-side: install the pushed map (already on the main thread). ^/
    public static void handle(DefinitionOverlaySync payload,
            Supplier<NetworkEvent.Context> context) {
        DefinitionOverlays.installSynced(payload.overlays());
    }
}

*/
//?}
