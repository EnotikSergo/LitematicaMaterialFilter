package com.enotiksergo.litematicafilter.hud;

import com.enotiksergo.litematicafilter.config.FilterConfig;
import com.enotiksergo.litematicafilter.config.HudConfig;
import com.enotiksergo.litematicafilter.materials.MaterialData;
import com.enotiksergo.litematicafilter.materials.TreeNode;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MaterialHudRenderer {
    private static final int COL_BG = 0x8C101216;
    private static final int COL_BORDER = 0x14FFFFFF;
    private static final int COL_HEADER = 0xFFB4BBC6;
    private static final int COL_NAME = 0xFFE8EAEE;
    private static final int COL_NAME_LEAF = 0xFFD6DAE1;
    private static final int COL_SECONDARY = 0xFFA3ABB9;
    private static final int COL_COLLECT = 0xFFFFD84D;
    private static final int COL_COLLECTED = 0xFF5CCF72;
    private static final int COL_TREE_LINE = 0xFF555B66;
    private static final int COL_DOT_ON = 0xFFE8EAEE;
    private static final int COL_DOT_OFF = 0xFF454A53;

    private static final int MARGIN = 2;
    private static final int PAD_X = 5;
    private static final int PAD_TOP = 2;
    private static final int GAP = 4;
    private static final int HEADER_H = 12;
    private static final int ROW_H = 13;
    private static final int ICON = 12;
    private static final float ICON_SCALE = ICON / 16f;
    private static final int INDENT = 7;
    private static final int CORNER_W = 4;
    private static final int DOTS_H = 12;
    private static final int DOT = 3;
    private static final int MAX_DOTS = 5;
    private static final int MIN_NAME_W = 60;

    private static List<List<HudRow>> pages = null;
    private static List<MaterialData.Material> pagesSource = null;
    private static int page = 0;
    private static String lastSchematic = "";
    private static int lastMaxLines = -1;
    private static KeyMapping prevKey;
    private static KeyMapping nextKey;

    public static void render(GuiGraphicsExtractor ctx, DeltaTracker tickDelta) {
        FilterConfig config = FilterConfig.getInstance();
        if (!config.isShowMaterialHud()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        List<MaterialData.Material> data = config.isRawOnly() ? MaterialData.getRawMaterials(config.getRawDepth()) : MaterialData.getMaterials();
        String schematic = MaterialData.getSchematicName();
        if (!schematic.equals(lastSchematic)) {
            lastSchematic = schematic;
            page = 0;
        }
        int maxLines = Math.max(1, HudConfig.getMaxLines());
        if (pages == null || pagesSource != data || maxLines != lastMaxLines) {
            lastMaxLines = maxLines;
            pages = buildPages(data, config, maxLines);
            pagesSource = data;
        }
        if (pages.isEmpty()) return;
        page = Math.min(page, pages.size() - 1);
        List<HudRow> rows = pages.get(page);

        Font font = mc.font;
        Component hTotal = heading("litematicafilter.hud.col.total", config);
        Component hStacks = heading("litematicafilter.hud.col.stacks", config);
        Component hShulk = heading("litematicafilter.hud.col.shulkers", config);
        int headerColor = config.isMinecraftStyle() ? COL_NAME : COL_HEADER;

        String slot = Component.translatable("litematicafilter.unit.slots").getString();
        int nameW = MIN_NAME_W;
        for (HudRow r : rows) {
            Component c = r.bold ? Component.literal(r.name).withStyle(ChatFormatting.BOLD) : Component.literal(r.name);
            nameW = Math.max(nameW, r.nameOffset() + font.width(c));
        }
        int totalW = Math.max(font.width(hTotal), font.width("00000"));
        int stacksW = Math.max(font.width(hStacks), font.width("000x64+00"));
        boolean showShulk = false;
        for (HudRow r : rows) if (!r.shulkers.equals("—")) { showShulk = true; break; }
        int shulkW = showShulk ? Math.max(font.width(hShulk), font.width("00 + 00" + slot)) : 0;

        int width = PAD_X * 2 + nameW + GAP * 2 + totalW + stacksW + (showShulk ? GAP + shulkW : 0);
        boolean paged = pages.size() > 1;
        int dotCount = Math.min(pages.size(), MAX_DOTS);
        int dotsW = dotCount * DOT + (dotCount - 1) * 2;
        String prevLabel = prevKey != null ? "‹ " + prevKey.getTranslatedKeyMessage().getString() : "‹";
        String nextLabel = nextKey != null ? nextKey.getTranslatedKeyMessage().getString() + " ›" : "›";
        if (paged) width = Math.max(width, PAD_X * 2 + font.width(prevLabel) + font.width(nextLabel) + dotsW + 16);
        int height = PAD_TOP + HEADER_H + rows.size() * ROW_H + (paged ? DOTS_H : 2);
        float scale = HudConfig.getScale();

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        float baseX = screenW - width * scale - MARGIN;
        float baseY = screenH - height * scale - MARGIN;

        Matrix3x2fStack pose = ctx.pose();
        pose.pushMatrix();
        pose.translate(baseX, baseY);
        pose.scale(scale, scale);

        ctx.fill(0, 0, width, height, COL_BG);
        ctx.fill(0, 0, width, 1, COL_BORDER);
        ctx.fill(0, height - 1, width, height, COL_BORDER);
        ctx.fill(0, 1, 1, height - 1, COL_BORDER);
        ctx.fill(width - 1, 1, width, height - 1, COL_BORDER);

        int xTotalR = PAD_X + nameW + GAP + totalW;
        int xStacksR = xTotalR + GAP + stacksW;
        int xShulkR = xStacksR + GAP + shulkW;

        int y = PAD_TOP;
        int textY = y + (HEADER_H - 8) / 2;
        ctx.text(font, hTotal, xTotalR - font.width(hTotal), textY, headerColor);
        ctx.text(font, hStacks, xStacksR - font.width(hStacks), textY, headerColor);
        if (showShulk) ctx.text(font, hShulk, xShulkR - font.width(hShulk), textY, headerColor);
        y += HEADER_H;

        for (HudRow r : rows) {
            int x = PAD_X;
            if (r.depth > 0) {
                x += (r.depth - 1) * INDENT;
                ctx.fill(x, y, x + 1, y + ROW_H / 2 + 1, COL_TREE_LINE);
                ctx.fill(x, y + ROW_H / 2, x + CORNER_W, y + ROW_H / 2 + 1, COL_TREE_LINE);
                x += CORNER_W + 2;
            }
            pose.pushMatrix();
            pose.translate((float) x, (float) (y + (ROW_H - ICON) / 2));
            pose.scale(ICON_SCALE, ICON_SCALE);
            ctx.item(r.stack, 0, 0);
            pose.popMatrix();
            x += ICON + 3;

            int ty = y + (ROW_H - 8) / 2 + 1;
            int maxW = PAD_X + nameW - x;
            String name = ellipsize(font, r.name, maxW);
            Component nameC = r.bold ? Component.literal(name).withStyle(ChatFormatting.BOLD) : Component.literal(name);
            ctx.text(font, nameC, x, ty, r.nameColor);
            ctx.text(font, Component.literal(r.total), xTotalR - font.width(r.total), ty, r.numColor);
            ctx.text(font, Component.literal(r.stacks), xStacksR - font.width(r.stacks), ty, COL_SECONDARY);
            if (showShulk) ctx.text(font, Component.literal(r.shulkers), xShulkR - font.width(r.shulkers), ty, COL_SECONDARY);
            y += ROW_H;
        }

        if (paged) {
            int last = pages.size() - 1;
            int dx = (width - dotsW) / 2;
            int dy = y + (DOTS_H - 2 - DOT) / 2;
            int active = activeDot(page, pages.size());
            for (int i = 0; i < dotCount; i++) {
                ctx.fill(dx, dy, dx + DOT, dy + DOT, i == active ? COL_DOT_ON : COL_DOT_OFF);
                dx += DOT + 2;
            }
            int ty = y + (DOTS_H - 2 - 8) / 2;
            if (page > 0) ctx.text(font, Component.literal(prevLabel), PAD_X, ty, COL_SECONDARY);
            if (page < last) ctx.text(font, Component.literal(nextLabel), width - PAD_X - font.width(nextLabel), ty, COL_SECONDARY);
        }

        pose.popMatrix();
    }

    private static int activeDot(int page, int count) {
        if (count <= MAX_DOTS) return page;
        int last = count - 1;
        if (page <= 1) return page;
        if (page >= last - 1) return MAX_DOTS - 1 - (last - page);
        return MAX_DOTS / 2;
    }

    private static Component heading(String key, FilterConfig config) {
        if (config.isMinecraftStyle()) return Component.translatable(key).withStyle(ChatFormatting.BOLD, ChatFormatting.UNDERLINE);
        return Component.literal(Component.translatable(key).getString().toUpperCase(Locale.ROOT));
    }

    public static void setPageKeys(KeyMapping prev, KeyMapping next) {
        prevKey = prev;
        nextKey = next;
    }

    private static List<List<HudRow>> buildPages(List<MaterialData.Material> data, FilterConfig config, int perPage) {
        boolean raw = config.isShowRawHud();
        String slot = Component.translatable("litematicafilter.unit.slots").getString();

        List<MaterialData.Material> list = new ArrayList<>();
        for (MaterialData.Material m : data) {
            if (config.isRawOnly() ? !config.shouldShowRaw(m.id) : !config.shouldShowInMaterial(m.id)) continue;
            MaterialData.Status st = m.status();
            if (config.isHideCollected() && MaterialData.wasCollected(m.id)) continue;
            if (st == MaterialData.Status.COLLECT || (!config.isHideCollected() && st == MaterialData.Status.COLLECTED)) {
                list.add(m);
            }
        }
        list.sort((a, b) -> {
            int c = Long.compare(b.toCollect(), a.toCollect());
            return c != 0 ? c : Long.compare(b.shown(), a.shown());
        });

        List<List<HudRow>> groups = new ArrayList<>();
        for (MaterialData.Material m : list) {
            List<HudRow> group = new ArrayList<>();
            MaterialData.Status st = m.status();
            if (st == MaterialData.Status.COLLECTED) {
                group.add(new HudRow(m.stack, m.name, m.left(), m.stackSize, 0, false, COL_NAME, COL_COLLECTED, slot));
            } else if (!raw) {
                group.add(new HudRow(m.stack, m.name, m.toCollect(), m.stackSize, 0, false, COL_NAME, COL_COLLECT, slot));
            } else {
                TreeNode tree = MaterialData.getRecipeTree(m, m.toCollect());
                boolean craftable = MaterialData.hasRecipe(tree);
                group.add(new HudRow(m.stack, m.name, m.toCollect(), m.stackSize, 0, true, COL_NAME,
                        craftable ? COL_SECONDARY : COL_COLLECT, slot));
                if (craftable) {
                    for (TreeNode child : tree.children) addTreeRows(child, 1, config.getRawDepth(), config.isHideCollected(), group, slot);
                }
            }
            groups.add(group);
        }

        List<List<HudRow>> result = new ArrayList<>();
        List<HudRow> cur = new ArrayList<>();
        for (List<HudRow> g : groups) {
            if (!cur.isEmpty() && cur.size() + g.size() > perPage) {
                result.add(cur);
                cur = new ArrayList<>();
            }
            cur.addAll(g);
        }
        if (!cur.isEmpty()) result.add(cur);
        return result;
    }

    private static void addTreeRows(TreeNode node, int depth, int limit, boolean hideCollected, List<HudRow> out, String slot) {
        if (hideCollected && MaterialData.wasCollected(node.itemId)) return;
        boolean expand = MaterialData.expands(node, depth, limit);
        boolean leaf = !expand;
        int size = Math.max(1, node.stack.getMaxStackSize());
        out.add(new HudRow(node.stack, node.displayName, node.total, size, depth, false,
                leaf ? COL_NAME_LEAF : COL_SECONDARY, leaf ? COL_COLLECT : COL_SECONDARY, slot));
        if (expand) for (TreeNode child : node.children) addTreeRows(child, depth + 1, limit, hideCollected, out, slot);
    }

    private static String ellipsize(Font font, String s, int maxW) {
        if (font.width(s) <= maxW) return s;
        return font.plainSubstrByWidth(s, Math.max(0, maxW - font.width("…"))) + "…";
    }

    public static void nextPage() {
        if (pages == null || pages.isEmpty()) return;
        page = (page + 1) % pages.size();
    }

    public static void prevPage() {
        if (pages == null || pages.isEmpty()) return;
        page = (page - 1 + pages.size()) % pages.size();
    }

    public static void resetPage() {
        page = 0;
    }

    public static void invalidateCache() {
        pages = null;
    }

    private static class HudRow {
        final ItemStack stack;
        final String name;
        final String total;
        final String stacks;
        final String shulkers;
        final int depth;
        final boolean bold;
        final int nameColor;
        final int numColor;

        HudRow(ItemStack stack, String name, long total, int size, int depth, boolean bold, int nameColor, int numColor, String slot) {
            this.stack = stack;
            this.name = name;
            this.total = String.valueOf(total);
            this.stacks = MaterialData.formatStacks(total, size);
            this.shulkers = MaterialData.formatShulkers(total, size, slot);
            this.depth = depth;
            this.bold = bold;
            this.nameColor = nameColor;
            this.numColor = numColor;
        }

        int nameOffset() {
            int off = ICON + 3;
            if (depth > 0) off += (depth - 1) * INDENT + CORNER_W + 2;
            return off;
        }
    }
}
