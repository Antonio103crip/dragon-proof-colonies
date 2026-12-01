package com.dragonproofcolonies;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Consumer;

import com.dragonproofcolonies.lodge.LodgeContent;
import com.dragonproofcolonies.trophy.TrophyContent;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import org.slf4j.Logger;

@Mod(DragonProofColonies.MOD_ID)
public final class DragonProofColonies {
    public static final String MOD_ID = "dragonproofcolonies";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final String IAF = "com.iafenvoy.iceandfire.";
    private static final String GRIEF_EVENT = IAF + "event.GriefBreakBlockEvent";
    private static final String DRAGON = IAF + "entity.DragonBaseEntity";
    private static final String DRAGON_EXPLOSION = IAF + "entity.util.BlockLaunchExplosion";

    private static volatile boolean iafClassesLooked;
    private static Class<?> dragonClass;
    private static Class<?> dragonExplosionClass;

    public DragonProofColonies(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        LodgeContent.register(modBus);
        TrophyContent.register(modBus);
        DragonRepeller.register();

        registerGriefListener();
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, false, ExplosionEvent.Detonate.class, DragonProofColonies::onDetonate);
        NeoForge.EVENT_BUS.addListener(DragonProofColonies::onRegisterCommands);
        SelfTest.registerIfRequested();
    }

    private static boolean griefListenerRegistered;

    static boolean griefListenerRegistered() {
        return griefListenerRegistered;
    }

    /**
     * Ice and Fire fires GriefBreakBlockEvent before a dragon (or troll, cyclops,
     * death worm) smashes a block by walking or flying into it. Cancel it inside colonies.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerGriefListener() {
        Class<?> eventClass = findClass(GRIEF_EVENT);
        if (eventClass == null || !Event.class.isAssignableFrom(eventClass)) {
            LOGGER.warn("Ice and Fire grief event not found; walking-through-walls protection is off");
            return;
        }
        try {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            MethodHandle griefer = lookup.findVirtual(eventClass, "getGriefer", MethodType.methodType(LivingEntity.class));
            MethodHandle x = lookup.findVirtual(eventClass, "getTargetX", MethodType.methodType(double.class));
            MethodHandle y = lookup.findVirtual(eventClass, "getTargetY", MethodType.methodType(double.class));
            MethodHandle z = lookup.findVirtual(eventClass, "getTargetZ", MethodType.methodType(double.class));

            Consumer<Event> listener = event -> {
                try {
                    LivingEntity entity = (LivingEntity) griefer.invoke(event);
                    if (entity == null) {
                        return;
                    }
                    BlockPos pos = BlockPos.containing((double) x.invoke(event), (double) y.invoke(event), (double) z.invoke(event));
                    if (ColonyGuard.isProtected(entity.level(), pos) && event instanceof ICancellableEvent cancellable) {
                        cancellable.setCanceled(true);
                    }
                } catch (Throwable t) {
                    LOGGER.error("Failed to handle Ice and Fire grief event", t);
                }
            };
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, false, (Class) eventClass, (Consumer) listener);
            griefListenerRegistered = true;
            LOGGER.info("Hooked into Ice and Fire block-breaking");
        } catch (ReflectiveOperationException e) {
            LOGGER.error("Ice and Fire grief event changed shape; walking-through-walls protection is off", e);
        }
    }

    /**
     * Explosive dragon breath uses a custom explosion. Remove colony blocks from its blast list.
     */
    private static void onDetonate(ExplosionEvent.Detonate event) {
        if (!isDragonExplosion(event.getExplosion())) {
            return;
        }
        Level level = event.getLevel();
        event.getAffectedBlocks().removeIf(pos -> ColonyGuard.isProtected(level, pos));
    }

    private static boolean isDragonExplosion(Explosion explosion) {
        if (!iafClassesLooked) {
            dragonClass = findClass(DRAGON);
            dragonExplosionClass = findClass(DRAGON_EXPLOSION);
            iafClassesLooked = true;
        }
        if (dragonExplosionClass != null && dragonExplosionClass.isInstance(explosion)) {
            return true;
        }
        Entity source = explosion.getDirectSourceEntity();
        return source != null && dragonClass != null && dragonClass.isInstance(source);
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("dragonproof")
                .then(Commands.literal("here").executes(ctx -> {
                    CommandSourceStack source = ctx.getSource();
                    ServerLevel level = source.getLevel();
                    BlockPos pos = BlockPos.containing(source.getPosition());
                    DragonRepeller.Guard guard = DragonRepeller.guardOfClosestColony(level, pos);
                    Component message;
                    if (guard == null) {
                        message = Component.literal("Рядом нет колонии с хижиной охотника на драконов: драконы здесь не боятся.");
                    } else {
                        boolean inside = guard.colony().isCoordInColony(level, pos);
                        message = Component.literal("Колония «" + guard.colony().getName() + "»: хижина охотника уровня "
                                + guard.lodgeLevel() + ". Дикие драконы улетают, подлетев к границе ближе чем на "
                                + guard.buffer() + " бл. Вы сейчас " + (inside ? "внутри колонии." : "за её границей."));
                    }
                    if (Config.LEGACY_BLOCK_PROTECTION.get()) {
                        message = message.copy().append(Component.literal(ColonyGuard.isProtected(level, pos)
                                ? " Старая защита блоков: здесь блоки не ломаются."
                                : " Старая защита блоков: здесь не действует."));
                    }
                    final Component reply = message;
                    source.sendSuccess(() -> reply, false);
                    return guard == null ? 0 : guard.lodgeLevel();
                })));
    }

    private static Class<?> findClass(String name) {
        try {
            return Class.forName(name, false, DragonProofColonies.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }
}
