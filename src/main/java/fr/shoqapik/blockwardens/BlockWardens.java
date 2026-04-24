package fr.shoqapik.blockwardens;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.minecraft.world.entity.monster.warden.Warden;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

@Mod(BlockWardens.MODID)
public class BlockWardens {

    public static final String MODID = "blockwardens";
    private static final Logger LOGGER = LoggerFactory.getLogger(MODID);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // Lista de BlockPos de Ancient Cities donde el Warden ya fue derrotado
    public static List<BlockPos> killedWardens = new ArrayList<>();
    private static File wardenFile;

    public BlockWardens(IEventBus modEventBus) {
    }

    @EventBusSubscriber(modid = MODID)
    public static class GameEvents {

        @SubscribeEvent
        public static void onServerStarting(ServerStartingEvent event) {
            MinecraftServer server = event.getServer();
            wardenFile = server.getFile("wardens.json").toFile();
            loadWardens();
            LOGGER.info("[BlockWardens] Loaded {} killed warden locations.", killedWardens.size());
        }

        @SubscribeEvent
        public static void onLivingDeath(LivingDeathEvent event) {
            if (!(event.getEntity() instanceof Warden warden)) return;
            if (warden.level().isClientSide()) return;

            // Buscar la Ancient City más cercana al Warden muerto
            // Usamos la posición del Warden como referencia para la Ancient City
            // Guardamos la BlockPos del Warden redondeada a chunk para agrupar
            // wardens de la misma ciudad (radio ~100 bloques)
            BlockPos wardenPos = warden.blockPosition();
            BlockPos cityKey = toCityKey(wardenPos);

            if (!killedWardens.contains(cityKey)) {
                killedWardens.add(cityKey);
                saveWardens();
                LOGGER.info("[BlockWardens] Warden defeated at {}. Ancient City blocked.", cityKey);
            }
        }
    }

    /**
     * Agrupa posiciones en celdas de 200x200 bloques para que todo
     * el área de una Ancient City comparta la misma key.
     */
    public static BlockPos toCityKey(BlockPos pos) {
        int cellSize = 200;
        int cx = Math.floorDiv(pos.getX(), cellSize) * cellSize;
        int cz = Math.floorDiv(pos.getZ(), cellSize) * cellSize;
        return new BlockPos(cx, -64, cz);
    }

    /**
     * Comprueba si la posición dada pertenece a una Ancient City
     * donde el Warden ya fue derrotado.
     */
    public static boolean isWardenBlocked(BlockPos pos) {
        BlockPos key = toCityKey(pos);
        return killedWardens.contains(key);
    }

    private static void loadWardens() {
        killedWardens = new ArrayList<>();
        if (wardenFile == null || !wardenFile.exists()) return;

        try (FileReader reader = new FileReader(wardenFile)) {
            Type listType = new TypeToken<ArrayList<long[]>>() {}.getType();
            List<long[]> raw = GSON.fromJson(reader, listType);
            if (raw != null) {
                for (long[] entry : raw) {
                    killedWardens.add(new BlockPos((int) entry[0], (int) entry[1], (int) entry[2]));
                }
            }
        } catch (Exception e) {
            LOGGER.error("[BlockWardens] Failed to load wardens.json", e);
        }
    }

    static void saveWardens() {
        if (wardenFile == null) return;
        try (FileWriter writer = new FileWriter(wardenFile)) {
            List<long[]> raw = new ArrayList<>();
            for (BlockPos pos : killedWardens) {
                raw.add(new long[]{pos.getX(), pos.getY(), pos.getZ()});
            }
            writer.write(GSON.toJson(raw));
        } catch (Exception e) {
            LOGGER.error("[BlockWardens] Failed to save wardens.json", e);
        }
    }
}
