
package com.intelligentvillagers.entity;

import com.intelligentvillagers.IntelligentVillagers;
import com.intelligentvillagers.job.VillagerTask;
import com.intelligentvillagers.job.VillagerTaskController;
import com.intelligentvillagers.job.MiningBehavior;
import com.intelligentvillagers.profession.ProfessionMode;
import com.intelligentvillagers.profession.ProfessionType;
import com.intelligentvillagers.network.AssignProfessionPayload;
import com.intelligentvillagers.network.HireVillagerPayload;
import com.intelligentvillagers.network.OpenHiringScreenPayload;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VillagerAIManager {

    private static final int HIRING_PRICE = 10;
    private static final int EXPLORATION_COOLDOWN = 100;

    private static final Map<UUID, VillagerData> VILLAGER_DATA = new HashMap<>();
    private static final Map<UUID, Villager> LOADED_VILLAGERS = new HashMap<>();
    private static final Map<UUID, Integer> TASK_RETRY_COOLDOWN = new HashMap<>();

    // Datos para la exploración autónoma.
    private static final Map<UUID, BlockPos> AUTONOMOUS_EXPLORATION_TARGETS =
            new HashMap<>();

    private static final Map<UUID, Integer> AUTONOMOUS_EXPLORATION_COOLDOWN =
            new HashMap<>();

    private static final VillagerTaskController TASK_CONTROLLER =
            new VillagerTaskController();

    private static final MiningBehavior AUTONOMOUS_MINING_BEHAVIOR =
            new MiningBehavior();

    private VillagerAIManager() {
    }

    public static void register() {

        // REGISTRO DE ALDEANOS

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {

            if (entity instanceof Villager villager) {

                UUID villagerId = villager.getUUID();

                LOADED_VILLAGERS.put(villagerId, villager);

                VillagerData data = VILLAGER_DATA.computeIfAbsent(
                        villagerId,
                        id -> new VillagerData(world, id)
                );

                IntelligentVillagers.LOGGER.info(
                        "ALDEANO REGISTRADO: {} | Profesion: {} | Contratado: {}",
                        villagerId,
                        data.getProfession(),
                        data.isHired()
                );
            }
        });

        // DESCARGA DE ALDEANOS

        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {

            if (entity instanceof Villager villager) {

                UUID villagerId = villager.getUUID();

                // Guardar el inventario antes de descargar al aldeano.
                VillagerData data = VILLAGER_DATA.get(villagerId);

                if (data != null) {
                    data.saveInventory();

                    IntelligentVillagers.LOGGER.info(
                            "INVENTARIO GUARDADO: Aldeano {}",
                            villagerId
                    );
                }

                LOADED_VILLAGERS.remove(villagerId);
                VILLAGER_DATA.remove(villagerId);
                TASK_RETRY_COOLDOWN.remove(villagerId);
                AUTONOMOUS_EXPLORATION_TARGETS.remove(villagerId);
                AUTONOMOUS_EXPLORATION_COOLDOWN.remove(villagerId);
            }
        });

        // INTERACCION CON ALDEANOS

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {

            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }

            if (!(entity instanceof Villager villager)) {
                return InteractionResult.PASS;
            }

            if (!(world instanceof ServerLevel serverLevel)) {
                return InteractionResult.PASS;
            }

            VillagerData data = VILLAGER_DATA.computeIfAbsent(
                    villager.getUUID(),
                    id -> new VillagerData(serverLevel, id)
            );

            if (!(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.PASS;
            }

            IntelligentVillagers.LOGGER.info(
                    "ABRIENDO MENU DE ALDEANO: {} | Profesion: {} | Contratado: {}",
                    villager.getUUID(),
                    data.getProfession(),
                    data.isHired()
            );

            ServerPlayNetworking.send(
                    serverPlayer,
                    new OpenHiringScreenPayload(
                            villager.getId(),
                            data.getProfession().name(),
                            data.isHired()
                    )
            );

            return InteractionResult.SUCCESS;
        });

        // ASIGNACION MANUAL DE PROFESION

        ServerPlayNetworking.registerGlobalReceiver(
                AssignProfessionPayload.TYPE,
                (payload, context) -> {

                    context.server().execute(() -> {

                        ServerPlayer player = context.player();

                        if (!(player.level() instanceof ServerLevel serverLevel)) {
                            return;
                        }

                        Villager villager =
                                serverLevel.getEntity(payload.villagerId())
                                        instanceof Villager foundVillager
                                        ? foundVillager
                                        : null;

                        if (villager == null || !villager.isAlive()) {

                            player.sendSystemMessage(
                                    Component.literal(
                                            "No se encontro al aldeano."
                                    )
                            );

                            return;
                        }

                        if (player.distanceToSqr(villager) > 64.0) {

                            player.sendSystemMessage(
                                    Component.literal(
                                            "Estas demasiado lejos del aldeano."
                                    )
                            );

                            return;
                        }

                        VillagerData data = VILLAGER_DATA.computeIfAbsent(
                                villager.getUUID(),
                                id -> new VillagerData(serverLevel, id)
                        );

                        if (data.isHired()) {

                            player.sendSystemMessage(
                                    Component.literal(
                                            "No puedes cambiar la profesion de un aldeano contratado."
                                    )
                            );

                            return;
                        }

                        ProfessionType profession;

                        try {
                            profession = ProfessionType.valueOf(
                                    payload.profession()
                            );
                        } catch (IllegalArgumentException exception) {

                            player.sendSystemMessage(
                                    Component.literal(
                                            "La profesion seleccionada no es valida."
                                    )
                            );

                            return;
                        }

                        if (profession != ProfessionType.MINER
                                && profession != ProfessionType.FARMER
                                && profession != ProfessionType.STORAGE_MANAGER) {

                            player.sendSystemMessage(
                                    Component.literal(
                                            "No puedes asignar esa profesion."
                                    )
                            );

                            return;
                        }

                        if (data.assignProfession(profession)) {

                            AUTONOMOUS_EXPLORATION_TARGETS.remove(
                                    villager.getUUID()
                            );

                            AUTONOMOUS_EXPLORATION_COOLDOWN.remove(
                                    villager.getUUID()
                            );

                            player.sendSystemMessage(
                                    Component.literal(
                                            "Profesion asignada: "
                                                    + profession.getDisplayName()
                                    )
                            );

                            IntelligentVillagers.LOGGER.info(
                                    "PROFESION ASIGNADA MANUALMENTE: {} | Aldeano: {} | Jugador: {}",
                                    profession,
                                    villager.getUUID(),
                                    player.getUUID()
                            );
                        }
                    });
                }
        );

        // SOLICITUD DE CONTRATACION

        ServerPlayNetworking.registerGlobalReceiver(
                HireVillagerPayload.TYPE,
                (payload, context) -> {

                    context.server().execute(() -> {

                        Player player = context.player();

                        if (!(player.level() instanceof ServerLevel serverLevel)) {
                            return;
                        }

                        Villager villager =
                                serverLevel.getEntity(payload.villagerId())
                                        instanceof Villager foundVillager
                                        ? foundVillager
                                        : null;

                        if (villager == null) {

                            player.sendSystemMessage(
                                    Component.literal(
                                            "No se encontro al aldeano."
                                    )
                            );

                            return;
                        }

                        if (player.distanceToSqr(villager) > 64.0) {

                            player.sendSystemMessage(
                                    Component.literal(
                                            "Estas demasiado lejos del aldeano."
                                    )
                            );

                            return;
                        }

                        hireVillager(player, villager, serverLevel);
                    });
                }
        );

        // SISTEMA DE TAREAS Y APRENDIZAJE

        ServerTickEvents.END_WORLD_TICK.register(world -> {

            for (Villager villager :
                    new ArrayList<>(LOADED_VILLAGERS.values())) {

                if (villager.level() != world || !villager.isAlive()) {
                    continue;
                }

                UUID villagerId = villager.getUUID();

                VillagerData data = VILLAGER_DATA.get(villagerId);

                if (data == null) {
                    continue;
                }

                // Exploración autónoma para aldeanos no contratados.
                tickAutonomousExploration(villager, world, data);

                int cooldown = TASK_RETRY_COOLDOWN.getOrDefault(
                        villagerId,
                        0
                );

                if (cooldown > 0) {

                    TASK_RETRY_COOLDOWN.put(
                            villagerId,
                            cooldown - 1
                    );

                } else {

                    VillagerTask currentTask = data.getCurrentTask();

                    IntelligentVillagers.LOGGER.info(
                            "DIAGNOSTICO MINERO: {} | Profesion: {} | Contratado: {} | Tarea: {}",
                            villagerId,
                            data.getProfession(),
                            data.isHired(),
                            currentTask == null
                                    ? "SIN TAREA"
                                    : currentTask.getTaskType()
                    );

                    if (data.getProfession() == ProfessionType.MINER
                            && data.isHired()
                            && !data.hasActiveTask()) {

                        IntelligentVillagers.LOGGER.info(
                                "INICIANDO MINERIA: {}",
                                villagerId
                        );

                        data.startMiningTask();

                        VillagerTask newTask = data.getCurrentTask();

                        IntelligentVillagers.LOGGER.info(
                                "RESULTADO INICIO: {} | Tarea: {} | Minando: {}",
                                villagerId,
                                newTask == null
                                        ? "NO CREADA"
                                        : newTask.getTaskType(),
                                data.isMining()
                        );
                    }

                    TASK_RETRY_COOLDOWN.put(villagerId, 100);
                }

                // La extracción sigue limitada a mineros contratados.
                if (data.isHired() && data.isMining()) {

                    TASK_CONTROLLER.tick(
                            villager,
                            world,
                            data
                    );
                }
            }
        });

        // CIERRE DEL SERVIDOR

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {

            // Guardar los inventarios que sigan cargados.
            for (VillagerData data : VILLAGER_DATA.values()) {
                if (data != null) {
                    data.saveInventory();
                }
            }

            VILLAGER_DATA.clear();
            LOADED_VILLAGERS.clear();
            TASK_RETRY_COOLDOWN.clear();
            AUTONOMOUS_EXPLORATION_TARGETS.clear();
            AUTONOMOUS_EXPLORATION_COOLDOWN.clear();
        });
    }

    // EXPLORACION AUTONOMA

    private static void tickAutonomousExploration(
            Villager villager,
            ServerLevel level,
            VillagerData data
    ) {

        UUID villagerId = villager.getUUID();

        // Solo los aldeanos autónomos y no contratados exploran.
        if (data.isHired()
                || data.getProfessionMode() != ProfessionMode.AUTONOMOUS) {

            AUTONOMOUS_EXPLORATION_TARGETS.remove(villagerId);
            AUTONOMOUS_EXPLORATION_COOLDOWN.remove(villagerId);

            return;
        }

        int cooldown = AUTONOMOUS_EXPLORATION_COOLDOWN.getOrDefault(
                villagerId,
                0
        );

        if (cooldown > 0) {

            AUTONOMOUS_EXPLORATION_COOLDOWN.put(
                    villagerId,
                    cooldown - 1
            );

            return;
        }

        BlockPos target = AUTONOMOUS_EXPLORATION_TARGETS.get(villagerId);

        // Buscar una nueva zona para explorar.
        if (target == null) {

            target = data.findExplorationTarget(level, villager);

            if (target == null) {

                AUTONOMOUS_EXPLORATION_COOLDOWN.put(
                        villagerId,
                        EXPLORATION_COOLDOWN
                );

                return;
            }

            AUTONOMOUS_EXPLORATION_TARGETS.put(
                    villagerId,
                    target
            );

            boolean started = data.moveToExplorationTarget(
                    villager,
                    target
            );

            if (!started) {

                AUTONOMOUS_EXPLORATION_TARGETS.remove(villagerId);

                AUTONOMOUS_EXPLORATION_COOLDOWN.put(
                        villagerId,
                        EXPLORATION_COOLDOWN
                );

                return;
            }
        }

        // Comprobar si llegó a la zona.
        if (villager.blockPosition().distSqr(target) < 4) {

            villager.getNavigation().stop();

            data.rememberExploredArea(target);

            // Descubrir minerales sin extraerlos.
            int discovered = AUTONOMOUS_MINING_BEHAVIOR.discoverNearbyOres(
                    level,
                    target,
                    data
            );

            IntelligentVillagers.LOGGER.info(
                    "EXPLORACION AUTONOMA: Aldeano {} | Zona: {} | Minerales nuevos: {} | Conocimiento minero: {}",
                    villagerId,
                    target,
                    discovered,
                    data.getMemory().remember("mining")
            );

            AUTONOMOUS_EXPLORATION_TARGETS.remove(villagerId);

            AUTONOMOUS_EXPLORATION_COOLDOWN.put(
                    villagerId,
                    EXPLORATION_COOLDOWN
            );

            return;
        }

        // Si terminó el camino antes de llegar, intentar nuevamente.
        if (villager.getNavigation().isDone()) {

            boolean moving = data.moveToExplorationTarget(
                    villager,
                    target
            );

            if (!moving) {

                AUTONOMOUS_EXPLORATION_TARGETS.remove(villagerId);

                AUTONOMOUS_EXPLORATION_COOLDOWN.put(
                        villagerId,
                        EXPLORATION_COOLDOWN
                );
            }
        }
    }

    // SISTEMA DE CONTRATACION

    public static boolean hireVillager(
            Player player,
            Villager villager,
            ServerLevel level
    ) {

        if (player == null || villager == null || level == null) {
            return false;
        }

        if (villager.level() != level || !villager.isAlive()) {
            return false;
        }

        if (player.distanceToSqr(villager) > 64.0) {
            return false;
        }

        VillagerData data = VILLAGER_DATA.computeIfAbsent(
                villager.getUUID(),
                id -> new VillagerData(level, id)
        );

        if (data.getProfession() != ProfessionType.MINER) {

            player.sendSystemMessage(
                    Component.literal(
                            "Este aldeano no tiene la profesion de minero."
                    )
            );

            return false;
        }

        if (data.isHired()) {

            player.sendSystemMessage(
                    Component.literal(
                            "Este aldeano ya esta contratado."
                    )
            );

            return false;
        }

        if (countEmeralds(player) < HIRING_PRICE) {

            player.sendSystemMessage(
                    Component.literal(
                            "Necesitas 10 esmeraldas para contratarlo."
                    )
            );

            return false;
        }

        if (!data.hire(player)) {
            return false;
        }

        AUTONOMOUS_EXPLORATION_TARGETS.remove(villager.getUUID());
        AUTONOMOUS_EXPLORATION_COOLDOWN.remove(villager.getUUID());

        removeEmeralds(player, HIRING_PRICE);

        player.sendSystemMessage(
                Component.literal(
                        "Has contratado a un minero por 10 esmeraldas."
                )
        );

        IntelligentVillagers.LOGGER.info(
                "MINERO CONTRATADO: {} | Propietario: {}",
                villager.getUUID(),
                player.getUUID()
        );

        return true;
    }

    private static int countEmeralds(Player player) {

        int total = 0;

        for (int i = 0;
             i < player.getInventory().getContainerSize();
             i++) {

            ItemStack stack = player.getInventory().getItem(i);

            if (stack.is(Items.EMERALD)) {
                total += stack.getCount();
            }
        }

        return total;
    }

    private static void removeEmeralds(
            Player player,
            int amount
    ) {

        int remaining = amount;

        for (int i = 0;
             i < player.getInventory().getContainerSize()
                     && remaining > 0;
             i++) {

            ItemStack stack = player.getInventory().getItem(i);

            if (!stack.is(Items.EMERALD)) {
                continue;
            }

            int toRemove = Math.min(
                    stack.getCount(),
                    remaining
            );

            player.getInventory().removeItem(i, toRemove);

            remaining -= toRemove;
        }
    }

    public static VillagerData getData(UUID villagerId) {
        return VILLAGER_DATA.get(villagerId);
    }

    public static boolean hasData(UUID villagerId) {
        return VILLAGER_DATA.containsKey(villagerId);
    }
}
