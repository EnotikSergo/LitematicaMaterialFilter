package com.enotiksergo.litematicafilter.materials;

import com.enotiksergo.litematicafilter.config.FilterConfig;
import com.enotiksergo.litematicafilter.config.HudConfig;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.materials.MaterialListBase;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.scheduler.TaskScheduler;
import fi.dy.masa.litematica.scheduler.tasks.TaskCountBlocksPlacement;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public class MaterialData {
    public enum Status { COLLECT, COLLECTED, PLACED }

    private static final long REFRESH_MS = 1000;
    private static List<Material> cached = null;
    private static List<Material> cachedRaw = null;
    private static int cachedRawDepth = -1;
    private static String cachedRawFilter = "";
    private static int rawMaxDepth = 1;
    private static Map<String, Integer> lastInventory = Map.of();
    private static long lastRebuild = 0;
    private static final Map<String, TreeNode> treeCache = new HashMap<>();
    private static SchematicPlacement requestedFor = null;
    private static final Set<String> collectedOnce = new HashSet<>();
    private static String collectedSchematic = "";

    public static class Material {
        public final ItemStack stack;
        public final String id;
        public final String name;
        public final long need;
        public final long placed;
        public final long inv;
        public final int stackSize;

        Material(ItemStack stack, String id, String name, long need, long placed, long inv) {
            this.stack = stack;
            this.id = id;
            this.name = name;
            this.need = need;
            this.placed = placed;
            this.inv = inv;
            this.stackSize = Math.max(1, stack.getMaxStackSize());
        }

        public long left() {
            return Math.max(0, need - placed);
        }

        public long shown() {
            long left = left();
            return left > 0 ? left : need;
        }

        public long toCollect() {
            return Math.max(0, left() - inv);
        }

        public Status status() {
            long left = left();
            if (left <= 0) return Status.PLACED;
            if (inv >= left) return Status.COLLECTED;
            return Status.COLLECT;
        }

        public boolean matches(String query) {
            if (query.isEmpty()) return true;
            return name.toLowerCase(Locale.ROOT).contains(query)
                    || id.toLowerCase(Locale.ROOT).contains(query)
                    || id.replace('_', ' ').toLowerCase(Locale.ROOT).contains(query);
        }
    }

    public static List<Material> getMaterials() {
        long now = System.currentTimeMillis();
        if (cached == null || now - lastRebuild > REFRESH_MS) {
            if (treeCache.size() > 4000) treeCache.clear();
            cachedRaw = null;
            cached = rebuild();
            lastRebuild = now;
        }
        return cached;
    }

    public static List<Material> getRawMaterials(int depth) {
        List<Material> materials = getMaterials();
        FilterConfig config = FilterConfig.getInstance();
        boolean hideCollected = config.isHideCollected();
        String filter = config.getMode() + "|" + hideCollected + "|" + collectedOnce.size() + "|" + new TreeSet<>(config.getMaterialTargets());
        if (cachedRaw != null && cachedRawDepth == depth && cachedRawFilter.equals(filter)) return cachedRaw;

        Map<String, Material> proto = new LinkedHashMap<>();
        Map<String, Long> need = new HashMap<>();
        int maxDepth = 1;
        for (Material m : materials) {
            if (m.toCollect() <= 0 || !config.shouldShowInMaterial(m.id)) continue;
            if (hideCollected && collectedOnce.contains(m.id)) continue;
            TreeNode tree = getRecipeTree(m, m.toCollect());
            if (hasRecipe(tree)) {
                maxDepth = Math.max(maxDepth, treeDepth(tree));
                for (TreeNode child : tree.children) collectLeaves(child, 1, depth, proto, need);
            } else {
                proto.putIfAbsent(m.id, m);
                need.merge(m.id, m.left(), Long::sum);
            }
        }

        List<Material> result = new ArrayList<>();
        for (Map.Entry<String, Material> e : proto.entrySet()) {
            Material p = e.getValue();
            long n = need.getOrDefault(e.getKey(), 0L);
            if (n <= 0) continue;
            result.add(new Material(p.stack, p.id, p.name, n, 0, lastInventory.getOrDefault(p.id, 0)));
        }
        result.sort((a, b) -> Long.compare(b.need, a.need));
        cachedRaw = result;
        cachedRawDepth = depth;
        cachedRawFilter = filter;
        rememberCollected(result);
        rawMaxDepth = maxDepth;
        return result;
    }

    public static int getRawMaxDepth() {
        return rawMaxDepth;
    }

    private static List<Material> treeDepthFor = null;
    private static int treeMaxDepth = 1;

    public static int getTreeMaxDepth() {
        List<Material> materials = getMaterials();
        if (treeDepthFor == materials) return treeMaxDepth;
        int max = 1;
        for (Material m : materials) {
            if (m.toCollect() <= 0) continue;
            TreeNode tree = getRecipeTree(m, m.toCollect());
            if (hasRecipe(tree)) max = Math.max(max, treeDepth(tree));
        }
        treeDepthFor = materials;
        treeMaxDepth = max;
        return max;
    }

    public static boolean expands(TreeNode node, int depth, int limit) {
        return !node.children.isEmpty() && (limit <= 0 || depth < limit);
    }

    private static int treeDepth(TreeNode node) {
        int d = 0;
        for (TreeNode child : node.children) d = Math.max(d, 1 + treeDepth(child));
        return d;
    }

    private static void collectLeaves(TreeNode node, int depth, int limit, Map<String, Material> proto, Map<String, Long> need) {
        if (expands(node, depth, limit)) {
            for (TreeNode child : node.children) collectLeaves(child, depth + 1, limit, proto, need);
            return;
        }
        String id = node.itemId.toLowerCase(Locale.ROOT).trim();
        if (id.isEmpty() || node.total <= 0) return;
        proto.putIfAbsent(id, new Material(node.stack, id, node.displayName, 0, 0, 0));
        need.merge(id, node.total, Long::sum);
    }

    public static boolean wasCollected(String id) {
        return collectedOnce.contains(id.toLowerCase(Locale.ROOT).trim());
    }

    public static void forgetCollected(String id) {
        collectedOnce.remove(id.toLowerCase(Locale.ROOT).trim());
    }

    public static void forgetAllCollected() {
        collectedOnce.clear();
    }

    private static void rememberCollected(List<Material> list) {
        for (Material m : list) {
            if (m.status() == Status.COLLECTED) collectedOnce.add(m.id);
        }
    }

    public static void recount() {
        MaterialListBase matList = getOrInitMaterialList();
        if (matList != null && !isCountTaskRunning()) matList.reCreateMaterialList();
        PlacedBlockScanner.reset();
        collectedOnce.clear();
        invalidate();
    }

    private static boolean isCountTaskRunning() {
        try {
            return TaskScheduler.getInstanceClient().hasTask(TaskCountBlocksPlacement.class);
        } catch (Exception e) {
            return false;
        }
    }

    public static void invalidate() {
        cachedRaw = null;
        cached = null;
        lastRebuild = 0;
        treeCache.clear();
    }

    public static TreeNode getRecipeTree(Material m, long count) {
        String key = m.id + "#" + count;
        if (treeCache.containsKey(key)) return treeCache.get(key);
        TreeNode tree = CraftTreeAdapter.buildRecipeTree(m.stack, count);
        treeCache.put(key, tree);
        return tree;
    }

    public static boolean hasRecipe(TreeNode tree) {
        return tree != null && tree.hasRecipe && !tree.children.isEmpty();
    }

    private static List<Material> rebuild() {
        MaterialListBase matList = getOrInitMaterialList();
        if (matList == null || matList.getMaterialsAll().isEmpty()) return List.of();

        List<Material> result = new ArrayList<>();
        try {
            Map<String, Integer> invCounts = CraftTreeAdapter.getInventoryCounts();
            lastInventory = invCounts;
            Map<String, Integer> scan = PlacedBlockScanner.getCounts();

            for (MaterialListEntry entry : new ArrayList<>(matList.getMaterialsAll())) {
                ItemStack stack = entry.getStack();
                String id = CraftTreeAdapter.getItemId(stack).toLowerCase().trim();
                if (id.isEmpty()) continue;

                long need = 0;
                try { need = entry.getCountTotal(); } catch (Exception ignored) {}
                if (need <= 0) continue;

                result.add(new Material(stack, id, stack.getHoverName().getString(), need,
                        scan.getOrDefault(id, 0),
                        invCounts.getOrDefault(id, 0)));
            }
            result.sort((a, b) -> Long.compare(b.need, a.need));
            String schematic = getSchematicName();
            if (!schematic.equals(collectedSchematic)) {
                collectedSchematic = schematic;
                collectedOnce.clear();
            }
            rememberCollected(result);
        } catch (Exception e) {
            return List.of();
        }
        return result;
    }

    public static MaterialListBase getOrInitMaterialList() {
        MaterialListBase matList = DataManager.getMaterialList();
        if (matList == null || matList.getMaterialsAll().isEmpty()) {
            try {
                SchematicPlacement placement = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();
                if (placement != null) {
                    matList = placement.getMaterialList();
                    DataManager.setMaterialList(matList);
                    if (matList.getMaterialsAll().isEmpty() && requestedFor != placement && !isCountTaskRunning()
                            && HudConfig.isSchematicRenderingEnabled() && PlacedBlockScanner.isNearSelected()) {
                        requestedFor = placement;
                        matList.reCreateMaterialList();
                    }
                }
            } catch (Exception ignored) {}
        }
        return matList;
    }

    public static String getSchematicName() {
        try {
            SchematicPlacement placement = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();
            if (placement != null) return placement.getName();
        } catch (Exception ignored) {}
        return "";
    }

    public static String formatStacks(long u, int size) {
        if (u <= 0) return "—";
        long st = u / size, rem = u % size;
        if (st == 0) return String.valueOf(rem);
        return st + "x" + size + (rem > 0 ? "+" + rem : "");
    }

    public static String formatShulkers(long u, int size, String slotSuffix) {
        if (u <= 0) return "—";
        long slots = (u + size - 1) / size;
        long full = slots / 27, rest = slots % 27;
        if (full == 0) return "—";
        return full + (rest > 0 ? " + " + rest + slotSuffix : "");
    }
}
