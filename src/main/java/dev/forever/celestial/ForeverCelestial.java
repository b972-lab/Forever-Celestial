package dev.forever.celestial;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ForeverCelestial.ID)
public final class ForeverCelestial {
    public static final String ID = "forever_celestial";
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    static final java.util.function.Supplier<EntityType<Celestial>> BOSS = TYPES.register("celestial",
            () -> EntityType.Builder.of(Celestial::new, MobCategory.MISC)
                    .sized(1.15f, 3.6f).clientTrackingRange(10).build(ID + ":celestial"));

    public ForeverCelestial(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::network);
        NeoForge.EVENT_BUS.register(Encounter.class);
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(BOSS.get(), PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100).add(Attributes.KNOCKBACK_RESISTANCE, 1).build());
    }

    private void network(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Signal.TYPE, Signal.CODEC,
                (signal, context) -> context.enqueueWork(() -> ClientSignals.accept(signal)));
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    record Signal(String kind, String value, double time) implements CustomPacketPayload {
        static final Type<Signal> TYPE = new Type<>(id("signal"));
        static final StreamCodec<RegistryFriendlyByteBuf, Signal> CODEC = StreamCodec.of(
                (buffer, signal) -> {
                    buffer.writeUtf(signal.kind, 32);
                    buffer.writeUtf(signal.value, 100);
                    buffer.writeDouble(signal.time);
                },
                buffer -> new Signal(buffer.readUtf(32), buffer.readUtf(100), buffer.readDouble()));
        @Override public Type<Signal> type() { return TYPE; }
    }

    static final class Celestial extends PathfinderMob {
        Celestial(EntityType<? extends PathfinderMob> type, Level level) {
            super(type, level);
            setNoAi(true);
            setNoGravity(true);
            setPersistenceRequired();
        }

        @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
            if (!Encounter.vulnerable(this, source.getEntity())) return false;
            return super.hurt(source, amount);
        }
    }
}
