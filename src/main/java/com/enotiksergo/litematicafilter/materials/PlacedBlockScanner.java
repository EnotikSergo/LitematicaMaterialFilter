package com.enotiksergo.litematicafilter.materials;

import com.enotiksergo.litematicafilter.LitematicaFilterMod;
import com.enotiksergo.litematicafilter.config.HudConfig;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SubRegionPlacement;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

public final class PlacedBlockScanner {
    private static final int BLOCK_BUDGET = 150_000;

    private static SchematicPlacement lastPlacement = null;
    private static String lastBoxes = "";
    private static final Map<Long, Map<String, Integer>> perChunk = new HashMap<>();
    private static Map<String, Integer> totals = Map.of();
    private static int cursor = 0;

    private PlacedBlockScanner() {}

    public static void reset() {
        lastPlacement = null;
        lastBoxes = "";
        perChunk.clear();
        totals = Map.of();
        cursor = 0;
    }

    public static Map<String, Integer> getCounts() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return totals;
        SchematicPlacement placement = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();
        if (placement == null) return Map.of();

        List<Box> boxes = new ArrayList<>(placement.getSubRegionBoxes(SubRegionPlacement.RequiredEnabled.PLACEMENT_ENABLED).values());
        String signature = boxesSignature(boxes);
        if (placement != lastPlacement || !signature.equals(lastBoxes)) {
            perChunk.clear();
            totals = Map.of();
            cursor = 0;
            lastPlacement = placement;
            lastBoxes = signature;
        }

        if (!HudConfig.isSchematicRenderingEnabled() || !isNear(mc, boxes)) return totals;
        Level schematicWorld = SchematicWorldHandler.getSchematicWorld();
        if (schematicWorld == null) return totals;

        try {
            scan(mc.level, schematicWorld, boxes);
        } catch (Exception e) {
            LitematicaFilterMod.LOGGER.debug("[LitematicaFilter] Failed to count placed blocks", e);
        }
        return totals;
    }

    public static boolean isNear(Minecraft mc, Collection<Box> boxes) {
        if (mc.player == null) return false;
        double reach = (mc.options.getEffectiveRenderDistance() + 2) * 16.0;
        double px = mc.player.getX(), pz = mc.player.getZ();
        for (Box box : boxes) {
            BlockPos a = box.getPos1(), b = box.getPos2();
            if (a == null || b == null) continue;
            double dx = Math.max(0, Math.max(Math.min(a.getX(), b.getX()) - px, px - Math.max(a.getX(), b.getX()) - 1));
            double dz = Math.max(0, Math.max(Math.min(a.getZ(), b.getZ()) - pz, pz - Math.max(a.getZ(), b.getZ()) - 1));
            if (dx * dx + dz * dz <= reach * reach) return true;
        }
        return false;
    }

    public static boolean isNearSelected() {
        Minecraft mc = Minecraft.getInstance();
        SchematicPlacement placement = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();
        if (placement == null) return false;
        return isNear(mc, placement.getSubRegionBoxes(SubRegionPlacement.RequiredEnabled.PLACEMENT_ENABLED).values());
    }

    private static void scan(Level clientWorld, Level schematicWorld, List<Box> boxes) {
        TreeSet<Long> chunks = new TreeSet<>();
        for (Box box : boxes) {
            BlockPos a = box.getPos1(), b = box.getPos2();
            if (a == null || b == null) continue;
            int cx1 = Math.min(a.getX(), b.getX()) >> 4, cx2 = Math.max(a.getX(), b.getX()) >> 4;
            int cz1 = Math.min(a.getZ(), b.getZ()) >> 4, cz2 = Math.max(a.getZ(), b.getZ()) >> 4;
            for (int cx = cx1; cx <= cx2; cx++) {
                for (int cz = cz1; cz <= cz2; cz++) chunks.add(chunkKey(cx, cz));
            }
        }
        if (chunks.isEmpty()) return;

        List<Long> order = new ArrayList<>(chunks);
        int budget = BLOCK_BUDGET;
        boolean changed = false;
        for (int n = 0; n < order.size() && (budget > 0 || n == 0); n++) {
            long key = order.get((cursor + n) % order.size());
            int cx = (int) (key >> 32), cz = (int) key;
            if (!clientWorld.getChunkSource().hasChunk(cx, cz) || !schematicWorld.getChunkSource().hasChunk(cx, cz)) continue;
            Map<String, Integer> counts = new HashMap<>();
            budget -= countChunk(clientWorld, schematicWorld, boxes, cx, cz, counts);
            perChunk.put(key, counts);
            changed = true;
            if (budget <= 0) {
                cursor = (cursor + n + 1) % order.size();
                break;
            }
        }
        if (budget > 0) cursor = 0;
        if (changed) {
            Map<String, Integer> sum = new HashMap<>();
            for (Map<String, Integer> m : perChunk.values()) m.forEach((k, v) -> sum.merge(k, v, Integer::sum));
            totals = sum;
        }
    }

    private static int countChunk(Level clientWorld, Level schematicWorld, List<Box> boxes, int cx, int cz, Map<String, Integer> out) {
        int checked = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int chunkX1 = cx << 4, chunkZ1 = cz << 4;
        for (Box box : boxes) {
            BlockPos a = box.getPos1(), b = box.getPos2();
            if (a == null || b == null) continue;
            int minX = Math.max(Math.min(a.getX(), b.getX()), chunkX1), maxX = Math.min(Math.max(a.getX(), b.getX()), chunkX1 + 15);
            int minZ = Math.max(Math.min(a.getZ(), b.getZ()), chunkZ1), maxZ = Math.min(Math.max(a.getZ(), b.getZ()), chunkZ1 + 15);
            int minY = Math.min(a.getY(), b.getY()), maxY = Math.max(a.getY(), b.getY());
            if (minX > maxX || minZ > maxZ) continue;
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    for (int x = minX; x <= maxX; x++) {
                        pos.set(x, y, z);
                        checked++;
                        BlockState schematicState = schematicWorld.getBlockState(pos);
                        if (schematicState.isAir()) continue;
                        if (!schematicState.equals(clientWorld.getBlockState(pos))) continue;
                        String id = CraftTreeAdapter.getItemId(new ItemStack(schematicState.getBlock()));
                        if (!id.isEmpty()) out.merge(id, 1, Integer::sum);
                    }
                }
            }
        }
        return checked;
    }

    private static long chunkKey(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
    }

    private static String boxesSignature(List<Box> boxes) {
        StringBuilder sb = new StringBuilder();
        for (Box box : boxes) sb.append(box.getPos1()).append(box.getPos2()).append(';');
        return sb.toString();
    }
}
