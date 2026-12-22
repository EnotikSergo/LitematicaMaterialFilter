package com.enotiksergo.litematicafilter.materials;

import com.enotiksergo.litematicafilter.LitematicaFilterMod;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.materials.json.MaterialListJsonBase;
import fi.dy.masa.litematica.materials.json.MaterialListJsonEntry;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

public class CraftTreeAdapter {

    public static TreeNode buildRecipeTree(ItemStack stack, long count) {
        if (stack.isEmpty() || count <= 0) return null;
        try {
            var holder = BuiltInRegistries.ITEM.wrapAsHolder(stack.getItem());
            MaterialListJsonBase jsonBase = new MaterialListJsonBase(holder, (int) Math.min(count, Integer.MAX_VALUE), null, true);
            return buildNode(jsonBase, true, 0);
        } catch (Exception e) {
            LitematicaFilterMod.LOGGER.debug("[LitematicaFilter] Tree build failed for {}", getItemId(stack));
            return null;
        }
    }

    private static TreeNode buildNode(MaterialListJsonBase base, boolean isRoot, int depth) {
        if (depth > 20) return null;
        try {
            if (base.getInput() == null) return null;
            base.getInput().value();
            ItemStack stack = new ItemStack(base.getInput().value());
            String id = getItemId(stack);
            long count = base.getCount();
            MaterialListJsonEntry chosen = getChosenEntry(base);
            boolean hasRecipe = chosen != null && chosen.getRequirements() != null && !chosen.getRequirements().isEmpty();
            TreeNode node = new TreeNode(stack, id, stack.getHoverName().getString(), count, isRoot, hasRecipe);
            if (hasRecipe) {
                for (MaterialListJsonBase childBase : chosen.getRequirements()) {
                    TreeNode childNode = buildNode(childBase, false, depth + 1);
                    if (childNode != null) node.children.add(childNode);
                }
            }
            return node;
        } catch (Exception e) { return null; }
    }

    private static MaterialListJsonEntry getChosenEntry(MaterialListJsonBase b) {
        try {
            if (b.getMaterialsCrafting() != null) return b.getMaterialsCrafting();
            if (b.getMaterialsStonecutter() != null) return b.getMaterialsStonecutter();
            if (b.getMaterialsFurnace() != null) return b.getMaterialsFurnace();
        } catch (Exception ignored) {}
        return null;
    }

    public static Map<String, Integer> getInventoryCounts() {
        Map<String, Integer> counts = new HashMap<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return counts;
        Inventory inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty()) {
                countStackAndContents(stack, counts);
            }
        }
        return counts;
    }

    private static void countStackAndContents(ItemStack stack, Map<String, Integer> counts) {
        if (stack.isEmpty()) return;

        String id = getItemId(stack).toLowerCase().trim();
        if (!id.isEmpty()) {
            counts.merge(id, stack.getCount(), Integer::sum);
        }

        try {
            ItemContainerContents container = stack.get(DataComponents.CONTAINER);
            if (container != null) {
                container.nonEmptyItemCopyStream().forEach(inner -> countStackAndContents(inner, counts));
            }
        } catch (Exception ignored) {}

        try {
            BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
            if (bundle != null) {
                bundle.itemCopies().forEach(inner -> countStackAndContents(inner, counts));
            }
        } catch (Exception ignored) {}
    }

    public static String getItemId(ItemStack stack) {
        try {
            Block block = Block.byItem(stack.getItem());
            if (block != Blocks.AIR) return BuiltInRegistries.BLOCK.getKey(block).toString();
            return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        } catch (Exception e) { return ""; }
    }
}
