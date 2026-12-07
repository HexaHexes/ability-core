//? if neoforge {
package org.bitwisemadness.abilitycore.mastery;

import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.bitwisemadness.abilitycore.AbilityCore;

/**
 * The per-player mastery attachment (REQ-CORE-12): persisted with death
 * copy-on-death (progression survives), registered through a deferred
 * register on the mod bus exactly like hotbar's bar-state attachment.
 * Server-authoritative; clients read it only through the explicit query
 * payload pair, never a push.
 */
public final class MasteryAttachments {

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, AbilityCore.MOD_ID);

    /**
     * The mastery XP store: per-player, persisted, copied on death.
     * Schema v1, flat key/xp pairs (see {@link MasteryData}).
     */
    public static final Supplier<AttachmentType<MasteryData>> MASTERY =
            ATTACHMENT_TYPES.register("mastery", () -> AttachmentType.builder(MasteryData::new)
                    .serialize(new MasteryDataSerializer())
                    .copyOnDeath()
                    .build());

    /** Call from the mod constructor to register on the mod bus. */
    public static void register(IEventBus modBus) {
        ATTACHMENT_TYPES.register(modBus);
    }

    /** The player's store (creates the attachment on first read). */
    public static MasteryData data(ServerPlayer player) {
        return player.getData(MASTERY);
    }

    /** NBT bridge: {@link MasteryData#save()} / {@link MasteryData#load}. */
    private static final class MasteryDataSerializer
            implements IAttachmentSerializer<CompoundTag, MasteryData> {

        @Override
        public MasteryData read(IAttachmentHolder holder, CompoundTag tag,
                HolderLookup.Provider provider) {
            return MasteryData.load(tag);
        }

        @Override
        public CompoundTag write(MasteryData attachment, HolderLookup.Provider provider) {
            return attachment.save();
        }
    }

    private MasteryAttachments() {
    }
}

//?} elif forge {
/*
package org.bitwisemadness.abilitycore.mastery;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import org.bitwisemadness.abilitycore.AbilityCore;
import org.jetbrains.annotations.Nullable;

/^*
 * The per-player mastery attachment (REQ-CORE-12): persisted with death
 * copy-on-death (progression survives), registered through the mod bus.
 * Server-authoritative; clients read it only through the explicit query
 * payload pair, never a push.
 *
 * <p>The forge-1.20.1 carrier for what the neoforge line stores as an
 * attachment type: a capability attached to every player, serialized with
 * the entity's ForgeCaps NBT through the same {@link MasteryData} schema-v1
 * save/load (untouched), and copied across {@link PlayerEvent.Clone} with
 * neoforge's copy-on-clone semantics - {@code AttachmentInternals} copies
 * copyOnDeath-flagged attachments on death and every attachment on a
 * non-death clone (dimension travel); this store is flagged, so every clone
 * copies it.</p>
 ^/
public final class MasteryAttachments {

    /^* The capability token (the 1.20.1 carrier of the per-player store). ^/
    public static final Capability<MasteryData> MASTERY =
            CapabilityManager.get(new CapabilityToken<>() { });

    private static final ResourceLocation CAPABILITY_KEY =
            new ResourceLocation(AbilityCore.MOD_ID, "mastery");

    /^* Call from the mod constructor to register the capability and events. ^/
    public static void register(IEventBus modBus) {
        modBus.addListener(MasteryAttachments::onRegisterCapabilities);
        // AttachCapabilitiesEvent is a GenericEvent (it filters on the
        // attached type), so the bus requires addGenericListener for it.
        MinecraftForge.EVENT_BUS.addGenericListener(Entity.class,
                MasteryAttachments::onAttachCapabilities);
        MinecraftForge.EVENT_BUS.addListener(MasteryAttachments::onPlayerClone);
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(MasteryData.class);
    }

    private static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            MasteryProvider provider = new MasteryProvider();
            event.addCapability(CAPABILITY_KEY, provider);
            event.addListener(provider::invalidate);
        }
    }

    /^* The player's store (creates the attachment on first read). ^/
    public static MasteryData data(ServerPlayer player) {
        return player.getCapability(MASTERY).orElseGet(MasteryData::new);
    }

    /^*
     * The copy-on-clone body (see the class javadoc for the neoforge
     * semantics this mirrors): the original store's entries refill the new
     * player's store through the public write API - a respawned player's
     * store is either fresh or already carries the same entries, so the
     * overwrite is idempotent either way.
     ^/
    private static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().getCapability(MASTERY).ifPresent(original ->
                event.getEntity().getCapability(MASTERY).ifPresent(copy ->
                        original.entries().forEach(copy::setXp)));
    }

    /^*
     * The capability provider: an eagerly-created store that is never
     * replaced - {@code deserializeNBT} refills it in place, so the
     * {@link LazyOptional} handed out earlier can never go stale.
     ^/
    private static final class MasteryProvider
            implements ICapabilitySerializable<CompoundTag> {

        private final MasteryData store = new MasteryData();
        private final LazyOptional<MasteryData> optional = LazyOptional.of(() -> store);

        private void invalidate() {
            optional.invalidate();
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
            return MASTERY.orEmpty(cap, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return store.save();
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            MasteryData loaded = MasteryData.load(nbt);
            // Refill in place: clear every key the store already holds (the
            // public zero-removes write path), then replay the loaded pairs.
            for (String key : store.entries().keySet()) {
                store.setXp(key, 0.0);
            }
            loaded.entries().forEach(store::setXp);
        }
    }

    private MasteryAttachments() {
    }
}

*/
//?}
