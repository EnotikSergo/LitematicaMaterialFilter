package com.enotiksergo.litematicafilter.screen;

import com.enotiksergo.litematicafilter.config.FilterConfig;
import com.enotiksergo.litematicafilter.config.FilterMode;
import com.enotiksergo.litematicafilter.filter.MaterialFilterManager;
import com.enotiksergo.litematicafilter.filter.SchematicRenderRefresher;
import com.enotiksergo.litematicafilter.hud.MaterialHudRenderer;
import com.enotiksergo.litematicafilter.materials.CraftTreeAdapter;
import com.enotiksergo.litematicafilter.materials.MaterialData;
import com.enotiksergo.litematicafilter.materials.TreeNode;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.materials.MaterialListBase;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3x2fStack;

import java.util.*;

public class MaterialFilterScreen extends Screen {
    private enum Target { HUD, WORLD, BOTH }

    private static final int BG_SCREEN = 0xE01C2128;
    private static final int BG_WINDOW = 0xFF24272D;
    private static final int LINE_WINDOW = 0xFF343840;
    private static final int BG_INSET = 0xFF1B1E23;
    private static final int BG_LIST = 0xFF202328;
    private static final int BG_SIDEBAR = 0xFF2A2E35;
    private static final int BG_SEGMENT = 0xFF1F2227;
    private static final int BG_CHILD = 0xFF1D2025;
    private static final int LINE_SEARCH = 0xFF383C45;
    private static final int LINE_ROW = 0xFF2A2D33;
    private static final int LINE_CHILD = 0xFF262930;
    private static final int LINE_HEADER = 0xFF33373E;
    private static final int LINE_BUTTON = 0xFF454A53;
    private static final int LINE_TREE = 0xFF555B66;
    private static final int TEXT_PRIMARY = 0xFFE8EAEE;
    private static final int TEXT_ROW = 0xFFC8CCD4;
    private static final int TEXT_ROW_PLACED = 0xFF717886;
    private static final int TEXT_SELECTED = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFFA3ABB9;
    private static final int TEXT_MUTED = 0xFF8A92A0;
    private static final int TEXT_HINT = 0xFF727A88;
    private static final int TEXT_LEAF = 0xFFD6DAE1;
    private static final int TEXT_ON_ACCENT = 0xFFFFFFFF;
    private static final int TEXT_ON_LIGHT_ACCENT = 0xFF14161A;
    private static final int ACCENT_HUD = 0xFFF0B44C;
    private static final int ACCENT_WORLD = 0xFF5AA9FF;
    private static final int ACCENT_BOTH = 0xFFE8EAEE;
    private static final int TINT_HUD = 0x21F0B44C;
    private static final int TINT_WORLD = 0x215AA9FF;
    private static final int TINT_BOTH = 0x17E8EAEE;
    private static final int STATUS_COLLECT = 0xFFFFD84D;
    private static final int STATUS_COLLECTED = 0xFF5CCF72;
    private static final int STATUS_PLACED = 0xFFFF6B5B;
    private static final int DANGER_TEXT = 0xFFFFB3A8;
    private static final int DANGER_LINE = 0xFF5A4447;
    private static final int SWITCH_ON = 0xFF3F9A52;
    private static final int SWITCH_OFF = 0xFF454A53;
    private static final int SEGMENT_SELECTED = 0xFF4A4F59;
    private static final int SCROLLBAR = 0xFF3A3E46;
    private static final int HOVER = 0x14FFFFFF;
    private static final int CL_SCREEN = 0xB21E1E1E;
    private static final int CL_WINDOW = 0xF21E1E1E;
    private static final int CL_BORDER = 0xFF3A3A3A;
    private static final int CL_PANEL = 0xFF2C2C2C;
    private static final int CL_ROW = 0x10FFFFFF;
    private static final int CL_ROW_HOVER = 0x24FFFFFF;
    private static final int CL_CHILD = 0x08FFFFFF;
    private static final int CL_FIELD = 0xFF2C2C2C;
    private static final int CL_TOOLTIP = 0xF02C2C2C;
    private static final int CL_BTN_EDGE = 0xFF000000;
    private static final int CL_BTN_FACE = 0xFF595959;
    private static final int CL_BTN_PRESSED = 0xFF3A3A3A;
    private static final int CL_BTN_LIGHT = 0xFF888888;
    private static final int CL_BTN_SHADE = 0xFF454545;
    private static final int CL_FIELD_BORDER = 0xFFA0A0A0;
    private static final int CL_SCROLL_TRACK = 0x40FFFFFF;
    private static final int CL_SCROLL_THUMB = 0xAAFFFFFF;
    private static final int CL_ON = 0xFF5CCF72;
    private static final int CL_OFF = 0xFFFF6B5B;
    private static final int EXPAND_ORANGE = 0xFFFF9F2E;
    private static final int COLLAPSE_RED = 0xFFFF5A4E;
    private static final int HOVER_ROW = 0x0CFFFFFF;
    private static final int HOVER_ON_ACCENT = 0x26FFFFFF;
    private static final int TEXT_SOFT_SHADOW = 0x66303030;

    private static final int MARGIN = 12;
    private static final int MIN_W = 560;
    private static final int MIN_H = 320;
    private static final int MAX_W = 820;
    private static final int PAD_X = 12;
    private static final int PAD_Y = 11;
    private static final int HEADER_H = 18;
    private static final int SIDEBAR_W = 150;
    private static final int BTN_H = 17;
    private static final int ROW_H = 20;
    private static final int CHILD_H = 15;
    private static final int COL_TOTAL = 32;
    private static final int COL_STACKS = 52;
    private static final int COL_SHULK = 48;
    private static final int COL_GAP = 6;

    private record Hit(int x1, int y1, int x2, int y2, Runnable action, Component tooltip, String rowId, boolean pointer) {
        boolean contains(double x, double y) { return x >= x1 && x < x2 && y >= y1 && y < y2; }
    }

    private static class ListRow {
        final boolean top;
        final MaterialData.Material material;
        final TreeNode node;
        final int depth;
        final boolean hasKids;
        final boolean leaf;

        ListRow(MaterialData.Material material, boolean hasKids) {
            this.top = true; this.material = material; this.node = null; this.depth = 0; this.hasKids = hasKids; this.leaf = false;
        }

        ListRow(TreeNode node, int depth, boolean leaf) {
            this.top = false; this.material = null; this.node = node; this.depth = depth; this.hasKids = false; this.leaf = leaf;
        }

        int height() { return top ? ROW_H : CHILD_H; }
    }

    private final Screen parent;
    private final FilterConfig config;
    private final Set<String> selHud = new HashSet<>();
    private final Set<String> selWorld = new HashSet<>();
    private final Set<String> selRaw = new HashSet<>();
    private Target target = Target.HUD;
    private boolean onlySelected = false;
    private boolean painting = false;
    private boolean sliderDragging = false;
    private int lastClickX = 0;
    private int lastClickY = 0;
    private boolean scrollDragging = false;
    private int scrollTop = 0;
    private int scrollRange = 0;
    private int scrollGrab = 0;
    private int sliderX1 = 0;
    private int sliderX2 = 0;
    private boolean paintVal = true;
    private boolean hudDirty = false;
    private boolean worldDirty = false;
    private boolean rawDirty = false;
    private String query = "";
    private int scrollIndex = 0;
    private int maxScroll = 0;

    private EditBox searchField;
    private GuiGraphicsExtractor g;
    private boolean drawing = true;
    private float scale = 1f;
    private float originX = 0f;
    private float originY = 0f;
    private int vw = MIN_W;
    private int vh = MIN_H;
    private int mouseX = -1;
    private int mouseY = -1;
    private final List<Hit> hits = new ArrayList<>();
    private List<String> foundIds = List.of();
    private List<MaterialData.Material> listData = List.of();

    public MaterialFilterScreen(Screen parent) {
        super(Component.translatable("litematicafilter.screen.title"));
        this.parent = parent;
        this.config = FilterConfig.getInstance();
        this.selHud.addAll(config.getMaterialTargets());
        this.selWorld.addAll(config.getRenderTargets());
        this.selRaw.addAll(config.getRawTargets());
    }

    @Override
    protected void init() {
        super.init();
        MaterialData.getOrInitMaterialList();
        searchField = new EditBox(this.font, 0, 0, 100, 10, Component.translatable("litematicafilter.screen.search.narration"));
        searchField.setBordered(false);
        searchField.setHint(Component.translatable("litematicafilter.screen.search.placeholder"));
        searchField.setMaxLength(64);
        searchField.setValue(query);
        searchField.setResponder(text -> {
            query = text;
            scrollIndex = 0;
        });
        this.addWidget(searchField);
        this.setFocused(searchField);
    }

    private boolean isOn(String id) {
        if (showsRaw()) return selRaw.contains(id);
        return switch (target) {
            case HUD -> selHud.contains(id);
            case WORLD -> selWorld.contains(id);
            case BOTH -> selHud.contains(id) && selWorld.contains(id);
        };
    }

    private void setSel(String id, boolean val) {
        if (val && target != Target.WORLD && MaterialData.wasCollected(id)) {
            MaterialData.forgetCollected(id);
            MaterialHudRenderer.invalidateCache();
        }
        if (showsRaw()) {
            if (val ? selRaw.add(id) : selRaw.remove(id)) rawDirty = true;
            return;
        }
        if (target != Target.WORLD) {
            if (val ? selHud.add(id) : selHud.remove(id)) hudDirty = true;
        }
        if (target != Target.HUD) {
            if (val ? selWorld.add(id) : selWorld.remove(id)) worldDirty = true;
        }
    }

    private void clearTargetSets() {
        if (showsRaw()) {
            if (!selRaw.isEmpty()) { selRaw.clear(); rawDirty = true; }
            return;
        }
        if (target != Target.WORLD && !selHud.isEmpty()) { selHud.clear(); hudDirty = true; }
        if (target != Target.HUD && !selWorld.isEmpty()) { selWorld.clear(); worldDirty = true; }
    }

    private void commitSelection() {
        if (rawDirty) {
            config.setRawTargets(new HashSet<>(selRaw));
            rawDirty = false;
        }
        if (hudDirty) {
            config.setMaterialTargets(new HashSet<>(selHud));
            updateLitematicaMaterialListIgnored();
            hudDirty = false;
        }
        if (worldDirty) {
            config.setRenderTargets(new HashSet<>(selWorld));
            MaterialFilterManager.getInstance().setActiveFilter(query.trim(), selWorld);
            SchematicRenderRefresher.refreshSchematicRendering();
            worldDirty = false;
        }
    }

    private void selectFound() {
        for (String id : foundIds) setSel(id, true);
        commitSelection();
    }

    private void markNotBuilt() {
        clearTargetSets();
        for (MaterialData.Material m : listData) {
            if (m.left() > 0) setSel(m.id, true);
        }
        onlySelected = true;
        scrollIndex = 0;
        commitSelection();
    }

    private void clearTarget() {
        if (target != Target.WORLD) {
            MaterialData.forgetAllCollected();
            MaterialHudRenderer.invalidateCache();
        }
        clearTargetSets();
        commitSelection();
    }

    private void recountWorld() {
        MaterialData.recount();
        MaterialHudRenderer.invalidateCache();
    }

    private void updateLitematicaMaterialListIgnored() {
        MaterialListBase matList = DataManager.getMaterialList();
        if (matList == null) return;
        matList.clearIgnored();
        for (MaterialListEntry entry : new ArrayList<>(matList.getMaterialsAll())) {
            String blockId = CraftTreeAdapter.getItemId(entry.getStack());
            if (!blockId.isEmpty() && !config.shouldShowInMaterial(blockId)) {
                matList.ignoreEntry(entry);
            }
        }
        MaterialHudRenderer.invalidateCache();
    }

    private void refreshHologram() {
        updateLitematicaMaterialListIgnored();
        SchematicRenderRefresher.refreshSchematicRendering();
    }

    private List<ListRow> buildRows(List<MaterialData.Material> data) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        boolean raw = config.isShowRawHud();
        List<String> found = new ArrayList<>();
        List<ListRow> rows = new ArrayList<>();
        for (MaterialData.Material m : data) {
            if (!m.matches(q)) continue;
            found.add(m.id);
            if (onlySelected) {
                boolean any = target == Target.BOTH ? (selHud.contains(m.id) || selWorld.contains(m.id)) : isOn(m.id);
                if (!any) continue;
            }
            TreeNode tree = null;
            if (raw && m.status() == MaterialData.Status.COLLECT) {
                tree = MaterialData.getRecipeTree(m, m.toCollect());
                if (!MaterialData.hasRecipe(tree)) tree = null;
            }
            rows.add(new ListRow(m, tree != null));
            if (tree != null && !config.isCollapsed(m.id)) {
                for (TreeNode child : tree.children) addChildRows(child, 0, rows);
            }
        }
        foundIds = found;
        return rows;
    }

    private void addChildRows(TreeNode node, int depth, List<ListRow> out) {
        boolean expand = MaterialData.expands(node, depth + 1, config.getRawDepth());
        out.add(new ListRow(node, depth, !expand));
        if (expand) for (TreeNode child : node.children) addChildRows(child, depth + 1, out);
    }

    public void renderBackground(GuiGraphicsExtractor ctx) {
        ctx.fill(0, 0, this.width, this.height, mc() ? CL_SCREEN : BG_SCREEN);
    }

    @Override
    public void extractRenderState(@NotNull GuiGraphicsExtractor ctx) {
        int mx = ctx.mouseX();
        int my = ctx.mouseY();
        this.g = ctx;
        this.drawing = true;
        hits.clear();
        renderBackground(ctx);

        int availW = Math.max(1, this.width - MARGIN * 2);
        int availH = Math.max(1, this.height - MARGIN * 2);
        float guiScale = (float) this.minecraft.getWindow().getGuiScale();
        float base = guiScale > 2f ? 2f / guiScale : 1f;
        scale = base * Math.min(1f, Math.min(availW / base / MIN_W, availH / base / MIN_H));
        vw = Math.min(MAX_W, (int) (availW / scale));
        vh = (int) (availH / scale);
        originX = (this.width - vw * scale) / 2f;
        originY = (this.height - vh * scale) / 2f;
        mouseX = toWindowX(mx);
        mouseY = toWindowY(my);

        Matrix3x2fStack pose = ctx.pose();
        pose.pushMatrix();
        pose.translate(originX, originY);
        pose.scale(scale, scale);

        if (mc()) {
            fill(0, 0, vw, vh, CL_WINDOW);
            outline(0, 0, vw, vh, CL_BORDER);
        } else {
            fill(0, 0, vw, vh, BG_WINDOW);
            outline(0, 0, vw, vh, LINE_WINDOW);
        }

        List<MaterialData.Material> data = MaterialData.getMaterials();
        drawHeader(PAD_X, PAD_Y, vw - PAD_X * 2, data.size());

        int bodyY = PAD_Y + HEADER_H + 9;
        int bodyW = vw - PAD_X * 2;
        int bodyBottom = vh - PAD_Y;
        int leftW = bodyW - SIDEBAR_W - 10;
        drawSidebar(PAD_X + leftW + 10, bodyY, SIDEBAR_W, bodyBottom - bodyY);
        listData = showsRaw() ? MaterialData.getRawMaterials(config.getRawDepth()) : data;
        drawLeft(PAD_X, bodyY, leftW, bodyBottom - bodyY, listData, mouseX, mouseY);

        ctx.extractWithoutMouse(() -> searchField.extractRenderState(ctx));
        if (searchField.isMouseOver(mouseX, mouseY)) ctx.requestCursor(CursorTypes.IBEAM);

        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (hit.contains(mouseX, mouseY)) {
                if (hit.pointer) ctx.requestCursor(CursorTypes.POINTING_HAND);
                if (!painting && hit.tooltip != null) {
                    ctx.nextStratum();
                    drawTooltip(hit.tooltip.getString(), mouseX, mouseY);
                }
                break;
            }
        }
        pose.popMatrix();

        super.extractRenderState(ctx);
    }

    private int toWindowX(double x) {
        return (int) Math.floor((x - originX) / scale);
    }

    private int toWindowY(double y) {
        return (int) Math.floor((y - originY) / scale);
    }

    private boolean hovered(int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private void drawHeader(int x, int y, int w, int blockCount) {
        Component title = Component.translatable("litematicafilter.screen.title").withStyle(ChatFormatting.BOLD);
        int ty = y + (HEADER_H - 8) / 2;
        g.text(font, title, x, ty, TEXT_PRIMARY);
        String name = MaterialData.getSchematicName();
        String sub = name.isEmpty()
                ? Component.translatable("litematicafilter.screen.subtitle.noname", blockCount).getString()
                : Component.translatable("litematicafilter.screen.subtitle", name, blockCount).getString();
        int subX = x + font.width(title) + 8;
        String styleLabel = Component.translatable(mc() ? "litematicafilter.screen.style.minecraft" : "litematicafilter.screen.style.minimal").getString();
        text(ellipsize(sub, x + w - HEADER_H - 4 - font.width(styleLabel) - 14 - 6 - subX), subX, ty, TEXT_MUTED);

        int cx = x + w - HEADER_H;
        buttonFrame(cx, y, HEADER_H, HEADER_H, hovered(cx, y, HEADER_H, HEADER_H), HOVER, 0);
        text("✕", cx + (HEADER_H - font.width("✕")) / 2 + (mc() ? 1 : 0), ty, mc() ? TEXT_SELECTED : TEXT_SECONDARY);
        hit(cx, y, HEADER_H, HEADER_H, this::onClose, Component.translatable("litematicafilter.screen.button.close"));

        String style = Component.translatable(mc() ? "litematicafilter.screen.style.minecraft" : "litematicafilter.screen.style.minimal").getString();
        int sw = font.width(style) + btnPad();
        int sx = cx - 4 - sw;
        buttonFrame(sx, y, sw, HEADER_H, hovered(sx, y, sw, HEADER_H), HOVER, LINE_BUTTON);
        text(style, sx + (sw - font.width(style)) / 2, ty, mc() ? TEXT_SELECTED : TEXT_SECONDARY);
        hit(sx, y, sw, HEADER_H, () -> config.setMinecraftStyle(!config.isMinecraftStyle()),
                Component.translatable("litematicafilter.screen.style.tip"));
    }

    private void drawLeft(int x, int y, int w, int h, List<MaterialData.Material> data, int mx, int my) {
        int bottom = y + h;
        int accent = accent(target);

        int tabTop = mc() ? y : y + 2, tabH = mc() ? 20 : 15, stripH = mc() ? 20 : 19;
        int tabTextY = tabTop + (tabH - 8) / 2;
        if (!mc()) fill(x, y, w, 19, BG_INSET);
        int tabW = (w - 4 - 4) / 3;
        Target[] targets = Target.values();
        for (int i = 0; i < targets.length; i++) {
            Target t = targets[i];
            int tx = x + 2 + i * (tabW + 2);
            int tw = i == targets.length - 1 ? x + w - 2 - tx : tabW;
            boolean sel = t == target;
            boolean tabHover = hovered(tx, tabTop, tw, tabH);
            if (mc()) {
                vanillaButton(tx, tabTop, tw, tabH, tabHover, sel);
                if (sel) outline(tx, tabTop, tw, tabH, accent(t));
            } else {
                if (sel) fill(tx, tabTop, tw, tabH, accent(t));
                if (tabHover) fill(tx, tabTop, tw, tabH, sel ? HOVER_ON_ACCENT : HOVER);
            }
            String label = Component.translatable("litematicafilter.screen.tab." + t.name().toLowerCase(Locale.ROOT)).getString();
            String count = String.valueOf(countFor(t));
            int contentW = 4 + 4 + font.width(label) + 4 + font.width(count);
            int cx = tx + (tw - contentW) / 2;
            int onAccent = onAccent(t);
            if (mc()) {
                fill(cx, tabTextY + 2, 4, 4, accent(t));
                cx += 8;
                text(label, cx, tabTextY, sel ? accent(t) : TEXT_SELECTED);
                cx += font.width(label) + 4;
                text(count, cx, tabTextY, sel ? accent(t) : TEXT_SECONDARY);
            } else {
                fill(cx, tabTextY + 2, 4, 4, sel ? onAccent : accent(t));
                cx += 8;
                if (sel) textOnAccent(label, cx, tabTextY, t);
                else text(label, cx, tabTextY, TEXT_SECONDARY);
                cx += font.width(label) + 4;
                if (sel) textOnAccent(count, cx, tabTextY, t);
                else text(count, cx, tabTextY, TEXT_HINT);
            }
            final Target ft = t;
            hit(tx, tabTop, tw, tabH, () -> {
                boolean wasRaw = showsRaw();
                target = ft;
                if (wasRaw != showsRaw()) onlySelected = false;
                scrollIndex = 0;
            }, null);
        }
        y += stripH + 6;

        if (mc()) {
            fill(x, y, w, 20, searchField.isFocused() || hovered(x, y, w, 20) ? 0xFFFFFFFF : CL_FIELD_BORDER);
            fill(x + 1, y + 1, w - 2, 18, CL_FIELD);
        } else {
            fill(x, y, w, 20, BG_INSET);
            outline(x, y, w, 20, searchField.isFocused() || hovered(x, y, w, 20) ? LINE_BUTTON : LINE_SEARCH);
        }
        if (drawing) hits.add(new Hit(x, y, x + w, y + 20, () -> this.setFocused(searchField), null, null, false));
        drawLens(x + 6, y + 6);
        searchField.setX(x + 18);
        searchField.setY(y + 6);
        searchField.setWidth(w - 24);
        y += 20 + 6;

        List<MaterialData.Material> notBuilt = new ArrayList<>();
        for (MaterialData.Material m : data) if (m.left() > 0) notBuilt.add(m);
        List<ListRow> rows = buildRows(data);

        String sFound = Component.translatable("litematicafilter.screen.button.select_found", foundIds.size()).getString();
        String sNotBuilt = Component.translatable("litematicafilter.screen.button.not_built", notBuilt.size()).getString();
        String sOnly = Component.translatable(onlySelected ? "litematicafilter.screen.button.show_all" : "litematicafilter.screen.button.only_selected").getString();
        String sClear = Component.translatable("litematicafilter.screen.button.clear").getString();
        int bh = btnH();
        int pad = btnPad();
        int wFound = font.width(sFound) + pad, wNotBuilt = font.width(sNotBuilt) + pad, wRefresh = bh;
        int wOnly = font.width(sOnly) + pad, wClear = font.width(sClear) + pad;
        int leftGroup = wFound + 4 + wNotBuilt + 4 + wRefresh;
        int rightGroup = wOnly + 4 + wClear;
        boolean oneLine = leftGroup + 8 + rightGroup <= w;

        boolean rawList = showsRaw();
        if (rawList) {
            leftGroup = wFound + 4 + wRefresh;
            oneLine = leftGroup + 8 + rightGroup <= w;
        }
        int bx = x;
        buttonFrame(bx, y, wFound, bh, hovered(bx, y, wFound, bh), tint(target), accent);
        text(sFound, bx + pad / 2, y + (bh - 8) / 2, accent);
        hit(bx, y, wFound, bh, this::selectFound, null);
        bx += wFound + 4;
        if (!rawList) {
            buttonFrame(bx, y, wNotBuilt, bh, hovered(bx, y, wNotBuilt, bh), tint(target), accent);
            text(sNotBuilt, bx + pad / 2, y + (bh - 8) / 2, accent);
            hit(bx, y, wNotBuilt, bh, this::markNotBuilt, Component.translatable("litematicafilter.screen.tooltip.not_built"));
            bx += wNotBuilt + 4;
        }
        boolean refreshHover = hovered(bx, y, wRefresh, bh);
        buttonFrame(bx, y, wRefresh, bh, refreshHover, HOVER, LINE_BUTTON);
        drawRefreshIcon(bx, y, wRefresh, mc() || refreshHover ? TEXT_SELECTED : TEXT_SECONDARY);
        hit(bx, y, wRefresh, bh, this::recountWorld, Component.translatable("litematicafilter.screen.tooltip.refresh"));

        int ry = oneLine ? y : y + bh + 4;
        bx = x + w - rightGroup;
        buttonFrame(bx, ry, wOnly, bh, hovered(bx, ry, wOnly, bh), onlySelected ? tint(target) : HOVER, onlySelected ? accent : LINE_BUTTON);
        text(sOnly, bx + pad / 2, ry + (bh - 8) / 2, onlySelected ? accent : mc() ? TEXT_SELECTED : TEXT_SECONDARY);
        hit(bx, ry, wOnly, bh, () -> { onlySelected = !onlySelected; scrollIndex = 0; }, null);
        bx += wOnly + 4;
        buttonFrame(bx, ry, wClear, bh, hovered(bx, ry, wClear, bh), 0x1AFF6B5B, DANGER_LINE);
        text(sClear, bx + pad / 2, ry + (bh - 8) / 2, DANGER_TEXT);
        hit(bx, ry, wClear, bh, this::clearTarget, null);
        y = ry + bh + 6;

        int legendY = bottom - 9;
        int lx = x;
        lx = drawLegendItem(lx, legendY, STATUS_COLLECT, "litematicafilter.screen.legend.collect");
        lx = drawLegendItem(lx, legendY, STATUS_COLLECTED, "litematicafilter.screen.legend.collected");
        lx = drawLegendItem(lx, legendY, STATUS_PLACED, "litematicafilter.screen.legend.placed");
        String hint = Component.translatable(rawList ? "litematicafilter.screen.hint.raw" : "litematicafilter.screen.hint").getString();
        int hintSpace = x + w - lx - 4;
        if (hintSpace > 40) {
            String shownHint = ellipsize(hint, hintSpace);
            text(shownHint, x + w - font.width(shownHint), legendY, TEXT_HINT);
        }

        drawTable(x, y, w, legendY - 6 - y, data, rows, mx, my);
    }

    private boolean showsRaw() {
        return config.isRawOnly() && target == Target.HUD;
    }

    private int drawDepthSlider(int x, int y, int w) {
        int top = y;
        y += 4;
        int levels = depthLevels();
        int cur = config.getRawDepth();
        if (cur <= 0 || cur > levels) cur = levels;

        String label = Component.translatable("litematicafilter.screen.depth.label").getString();
        String value = cur == levels
                ? Component.translatable("litematicafilter.screen.depth.full").getString()
                : Component.translatable("litematicafilter.screen.depth.value", cur, levels).getString();
        textRight(value, x + w, y, TEXT_PRIMARY);
        List<String> lines = wrap(label, w - font.width(value) - 6);
        for (int i = 0; i < lines.size(); i++) text(lines.get(i), x, y + i * 10, TEXT_MUTED);

        int sy = y + lines.size() * 10 + 1;
        sliderX1 = x + 2;
        sliderX2 = x + w - 3;
        boolean hover = hovered(x, sy, w, 12);
        int knobX = levels == 1 ? sliderX2 : sliderX1 + (sliderX2 - sliderX1) * (cur - 1) / (levels - 1);
        if (mc()) {
            fill(sliderX1 - 2, sy + 1, sliderX2 - sliderX1 + 4, 10, CL_FIELD_BORDER);
            fill(sliderX1 - 1, sy + 2, sliderX2 - sliderX1 + 2, 8, CL_FIELD);
        }
        fill(sliderX1, sy + 5, sliderX2 - sliderX1, 2, LINE_BUTTON);
        fill(sliderX1, sy + 5, knobX - sliderX1, 2, ACCENT_HUD);
        for (int i = 1; i <= levels; i++) {
            int px = levels == 1 ? sliderX2 : sliderX1 + (sliderX2 - sliderX1) * (i - 1) / (levels - 1);
            fill(px, sy + 3, 1, 6, i <= cur ? ACCENT_HUD : LINE_BUTTON);
        }
        if (mc()) vanillaButton(knobX - 3, sy, 7, 12, hover || sliderDragging, false);
        else fill(knobX - 2, sy + 1, 5, 10, hover || sliderDragging ? 0xFFFFFFFF : TEXT_PRIMARY);
        hit(x, sy, w, 12, () -> {
            sliderDragging = true;
            setDepthFromX(lastClickX);
        }, null);
        return sy - top + 12 + 4;
    }

    private int depthLevels() {
        if (config.isRawOnly()) {
            MaterialData.getRawMaterials(config.getRawDepth());
            return Math.max(1, MaterialData.getRawMaxDepth());
        }
        return Math.max(1, MaterialData.getTreeMaxDepth());
    }

    private void setDepthFromX(int x) {
        int levels = depthLevels();
        int level = levels;
        if (levels > 1 && sliderX2 > sliderX1) {
            float t = (x - sliderX1) / (float) (sliderX2 - sliderX1);
            level = Math.round(Math.max(0f, Math.min(1f, t)) * (levels - 1)) + 1;
        }
        config.setRawDepth(level >= levels ? 0 : level);
    }

    private int drawLegendItem(int x, int y, int color, String key) {
        String label = Component.translatable(key).getString();
        fill(x, y + 2, 4, 4, color);
        text(label, x + 7, y, TEXT_HINT);
        return x + 7 + font.width(label) + 8;
    }

    private void drawTable(int x, int y, int w, int h, List<MaterialData.Material> data, List<ListRow> rows, int mx, int my) {
        if (h < 30) return;
        if (!mc()) fill(x, y, w, h, BG_LIST);
        boolean raw = config.isShowRawHud();

        int contentH = 0;
        for (ListRow r : rows) contentH += r.height();
        int top = y + 17;
        int viewH = y + h - top;
        maxScroll = computeMaxScroll(rows, viewH);
        scrollIndex = Math.max(0, Math.min(scrollIndex, maxScroll));
        int rowW = w - (maxScroll > 0 ? (mc() ? 6 : 4) : 0);

        int shulkR = x + rowW - 7;
        int stacksGap = COL_STACKS + COL_GAP - font.width(heading("litematicafilter.screen.col.stacks"));
        int shulkCol = Math.max(COL_SHULK, font.width(heading("litematicafilter.screen.col.shulkers")) + stacksGap - COL_GAP);
        int stacksR = shulkR - shulkCol - COL_GAP;
        int totalR = stacksR - COL_STACKS - COL_GAP;
        int dotX = totalR - COL_TOTAL - COL_GAP - 4;

        int iconX = x + 6 + (raw ? toggleMarkWidth() + 6 : 0);
        headingText("litematicafilter.screen.col.block", iconX + 16 + 6, y + 5);
        headingRight("litematicafilter.screen.col.total", totalR, y + 5);
        headingRight("litematicafilter.screen.col.stacks", stacksR, y + 5);
        headingRight("litematicafilter.screen.col.shulkers", shulkR, y + 5);
        fill(x, y + 16, w, 1, LINE_HEADER);

        if (rows.isEmpty()) {
            String msg = data.isEmpty()
                    ? Component.translatable("litematicafilter.screen.empty.nodata").getString()
                    : Component.translatable("litematicafilter.screen.empty.noresults", query).getString();
            text(msg, x + (w - font.width(msg)) / 2, top + viewH / 2 - 4, TEXT_HINT);
            return;
        }

        String slot = Component.translatable("litematicafilter.unit.slots").getString();
        int ry = top;
        for (int i = scrollIndex; i < rows.size(); i++) {
            ListRow r = rows.get(i);
            if (ry + r.height() > top + viewH) break;
            if (r.top) drawTopRow(r, x, ry, rowW, raw, iconX, dotX, totalR, stacksR, shulkR, slot);
            else drawChildRow(r, x, ry, rowW, totalR, stacksR, shulkR, slot);
            ry += r.height();
        }

        if (maxScroll > 0) {
            int thumbH = Math.min(viewH, Math.max(10, viewH * viewH / Math.max(1, contentH)));
            int thumbY = top + (viewH - thumbH) * scrollIndex / maxScroll;
            int barX = x + w - 6;
            boolean active = scrollDragging || hovered(barX, top, 6, viewH);
            if (mc()) {
                fill(x + w - 4, top, 4, viewH, CL_SCROLL_TRACK);
                fill(x + w - 4, thumbY, 4, thumbH, active ? 0xFFFFFFFF : CL_SCROLL_THUMB);
            } else {
                fill(x + w - 3, thumbY, 2, thumbH, active ? TEXT_PRIMARY : SCROLLBAR);
            }
            scrollTop = top;
            scrollRange = viewH - thumbH;
            hit(barX, top, 6, viewH, () -> {
                int cy = lastClickY;
                scrollGrab = cy >= thumbY && cy < thumbY + thumbH ? cy - thumbY : thumbH / 2;
                scrollDragging = true;
                scrollToThumb(cy);
            }, null);
        }
    }

    private void drawTopRow(ListRow r, int x, int y, int w, boolean raw, int iconX, int dotX, int totalR, int stacksR, int shulkR, String slot) {
        MaterialData.Material m = r.material;
        boolean on = isOn(m.id);
        boolean rowHover = hovered(x, y, w, ROW_H);
        if (mc()) fill(x, y, w, ROW_H - 1, rowHover ? CL_ROW_HOVER : CL_ROW);
        if (on) {
            fill(x, y, w, ROW_H - 1, tint(target));
            fill(x, y, 2, ROW_H - 1, accent(target));
        }
        if (!mc()) {
            if (rowHover) fill(x, y, w, ROW_H - 1, HOVER_ROW);
            fill(x, y + ROW_H - 1, w, 1, LINE_ROW);
        }

        MaterialData.Status status = m.status();
        long left = m.left();
        Component tip = switch (status) {
            case PLACED -> Component.translatable("litematicafilter.screen.tooltip.row.placed", m.need);
            case COLLECTED -> Component.translatable("litematicafilter.screen.tooltip.row.collected", left, m.inv);
            case COLLECT -> Component.translatable("litematicafilter.screen.tooltip.row.collect", left, m.inv, left - m.inv);
        };
        hits.add(new Hit(x, y, x + w, y + ROW_H, null, tip, m.id, true));

        if (raw && r.hasKids) {
            boolean collapsed = config.isCollapsed(m.id);
            String mark = collapsed ? "[+]" : "[-]";
            int cx = x + 5, bw = toggleMarkWidth() + 2;
            if (hovered(cx, y + 3, bw, ROW_H - 6)) fill(cx, y + 3, bw, ROW_H - 6, HOVER);
            text(mark, cx + 1, y + 6, collapsed ? EXPAND_ORANGE : COLLAPSE_RED);
            hit(cx, y + 3, bw, ROW_H - 6, () -> config.toggleCollapsed(m.id), null);
        }

        g.item(m.stack, iconX, y + 2);
        int nameX = iconX + 16 + 6;
        int nameColor = on ? TEXT_SELECTED : (left > 0 ? TEXT_ROW : TEXT_ROW_PLACED);
        text(ellipsize(m.name, dotX - 6 - nameX), nameX, y + 6, nameColor);

        int other = otherDot(m.id);
        if (other != 0) fill(dotX, y + 8, 4, 4, other);

        long shown = m.shown();
        int stColor = switch (status) {
            case PLACED -> STATUS_PLACED;
            case COLLECTED -> STATUS_COLLECTED;
            case COLLECT -> STATUS_COLLECT;
        };
        textRight(String.valueOf(shown), totalR, y + 6, stColor);
        textRight(MaterialData.formatStacks(shown, m.stackSize), stacksR, y + 6, TEXT_SECONDARY);
        textRight(MaterialData.formatShulkers(shown, m.stackSize, slot), shulkR, y + 6, TEXT_SECONDARY);
    }

    private void drawChildRow(ListRow r, int x, int y, int w, int totalR, int stacksR, int shulkR, String slot) {
        TreeNode node = r.node;
        boolean leaf = r.leaf;
        if (mc()) {
            fill(x + 4, y, w - 4, CHILD_H - 1, CL_CHILD);
        } else {
            fill(x, y, w, CHILD_H - 1, BG_CHILD);
            fill(x, y + CHILD_H - 1, w, 1, LINE_CHILD);
        }

        int cx = x + 7 + r.depth * 8;
        fill(cx, y, 1, 8, LINE_TREE);
        fill(cx, y + 7, 4, 1, LINE_TREE);
        cx += 8;

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate((float) cx, (float) (y + 1));
        pose.scale(0.75f, 0.75f);
        g.item(node.stack, 0, 0);
        pose.popMatrix();
        cx += 12 + 4;

        int numX = totalR - COL_TOTAL - COL_GAP;
        text(ellipsize(node.displayName, numX - cx), cx, y + 4, leaf ? TEXT_LEAF : TEXT_SECONDARY);
        int size = Math.max(1, node.stack.getMaxStackSize());
        textRight(String.valueOf(node.total), totalR, y + 4, leaf ? STATUS_COLLECT : TEXT_SECONDARY);
        textRight(MaterialData.formatStacks(node.total, size), stacksR, y + 4, TEXT_SECONDARY);
        textRight(MaterialData.formatShulkers(node.total, size, slot), shulkR, y + 4, TEXT_SECONDARY);
    }

    private void drawSidebar(int x, int y, int w, int h) {
        if (mc()) {
            fill(x, y, w, h, CL_PANEL);
            outline(x, y, w, h, CL_BORDER);
        } else {
            fill(x, y, w, h, BG_SIDEBAR);
        }
        int pad = 8;
        int innerX = x + pad;
        int innerW = w - pad * 2;
        int cy = y + pad;
        cy += drawModeSection(innerX, cy, innerW) + 10;
        cy += drawHudSection(innerX, cy, innerW) + 10;
        drawWorldSection(innerX, cy, innerW);
    }

    private int drawModeSection(int x, int y, int w) {
        int cy = y;
        headingText("litematicafilter.screen.side.selected", x, cy);
        cy += 12;
        if (drawing) {
            if (!mc()) fill(x, cy, w, 18, BG_SEGMENT);
        }
        int segW = (w - 6) / 2;
        boolean show = config.getMode() == FilterMode.WHITELIST;
        drawSegment(x + 2, cy + 2, segW, show, "litematicafilter.screen.mode.show", () -> setMode(FilterMode.WHITELIST));
        drawSegment(x + 4 + segW, cy + 2, w - 6 - segW, !show, "litematicafilter.screen.mode.hide", () -> setMode(FilterMode.BLACKLIST));
        cy += 18;
        return cy - y;
    }

    private void drawSegment(int x, int y, int w, boolean sel, String key, Runnable action) {
        if (!drawing) return;
        int h = 14;
        if (mc()) {
            y -= 2;
            h = 18;
        }
        boolean hover = hovered(x, y, w, h);
        if (mc()) {
            vanillaButton(x, y, w, h, hover, sel);
        } else if (sel) {
            fill(x, y, w, 14, SEGMENT_SELECTED);
        } else if (hover) {
            fill(x, y, w, 14, HOVER);
        }
        String label = ellipsize(Component.translatable(key).getString(), w - 4);
        text(label, x + (w - font.width(label)) / 2, y + (h - 8) / 2, sel ? TEXT_SELECTED : mc() ? CL_FIELD_BORDER : TEXT_SECONDARY);
        hit(x, y, w, h, action, null);
    }

    private int drawHudSection(int x, int y, int w) {
        int cy = y;
        cy += drawGroupTitle(x, cy, ACCENT_HUD, "litematicafilter.screen.side.hud");
        cy += drawToggle(x, cy, w, "hud_list", config.isShowMaterialHud(), () -> config.setShowMaterialHud(!config.isShowMaterialHud()));
        cy += drawToggle(x, cy, w, "raw", config.isShowRawHud(), () -> { config.setShowRawHud(!config.isShowRawHud()); scrollIndex = 0; });
        if (config.isShowRawHud()) cy += drawDepthSlider(x, cy, w);
        cy += drawToggle(x, cy, w, "raw_only", config.isRawOnly(), () -> { config.setRawOnly(!config.isRawOnly()); onlySelected = false; scrollIndex = 0; });
        if (config.isRawOnly()) cy += drawDepthSlider(x, cy, w);
        cy += drawToggle(x, cy, w, "hide_collected", config.isHideCollected(), () -> config.setHideCollected(!config.isHideCollected()));
        return cy - y;
    }

    private int drawWorldSection(int x, int y, int w) {
        int cy = y;
        cy += drawGroupTitle(x, cy, ACCENT_WORLD, "litematicafilter.screen.side.world");
        cy += drawToggle(x, cy, w, "holo", config.isEnabled(), () -> { config.toggleEnabled(); refreshHologram(); });
        cy += drawToggle(x, cy, w, "entities", config.isShowEntities(), () -> { config.toggleShowEntities(); SchematicRenderRefresher.refreshSchematicRendering(); });
        return cy - y;
    }

    private int drawGroupTitle(int x, int y, int color, String key) {
        if (drawing) {
            fill(x, y + 2, 4, 4, color);
            headingText(key, x + 8, y);
        }
        return 12;
    }

    private int drawToggle(int x, int y, int w, String key, boolean on, Runnable action) {
        String base = "litematicafilter.screen.toggle." + key;
        int controlW = mc() ? Math.max(font.width("OFF"), font.width("ON")) + 8 : 18;
        List<String> lines = wrap(Component.translatable(base).getString(), w - controlW - 6);
        int rowH = Math.max(20, lines.size() * 10 + 4);
        if (!drawing) return rowH;

        boolean hover = hovered(x - 4, y, w + 8, rowH);
        if (hover) fill(x - 4, y, w + 8, rowH, HOVER_ROW);
        int ly = y + (rowH - lines.size() * 10) / 2 + 1;
        for (String line : lines) {
            text(line, x, ly, on || hover ? TEXT_PRIMARY : TEXT_MUTED);
            ly += 10;
        }
        int tx = x + w - 18, ty = y + (rowH - 10) / 2;
        if (mc()) {
            String state = on ? "ON" : "OFF";
            int bw = controlW;
            int bh = 18;
            int bx = x + w - bw, by = y + (rowH - bh) / 2;
            vanillaButton(bx, by, bw, bh, hover, false);
            text(state, bx + (bw - font.width(state)) / 2, by + (bh - 8) / 2, on ? CL_ON : CL_OFF);
        } else {
            fill(tx, ty, 18, 10, on ? SWITCH_ON : SWITCH_OFF);
            fill(on ? tx + 9 : tx + 1, ty + 1, 8, 8, 0xFFFFFFFF);
        }
        hit(x - 4, y, w + 8, rowH, action, Component.translatable(base + ".tip"));
        return rowH;
    }

    private void setMode(FilterMode mode) {
        if (config.getMode() == mode) return;
        config.setMode(mode);
        refreshHologram();
    }

    private int countFor(Target t) {
        return switch (t) {
            case HUD -> showsRaw() ? selRaw.size() : selHud.size();
            case WORLD -> selWorld.size();
            case BOTH -> {
                int n = 0;
                for (String id : selHud) if (selWorld.contains(id)) n++;
                yield n;
            }
        };
    }

    private int otherDot(String id) {
        boolean inHud = selHud.contains(id), inWorld = selWorld.contains(id);
        return switch (target) {
            case HUD -> inWorld ? ACCENT_WORLD : 0;
            case WORLD -> inHud ? ACCENT_HUD : 0;
            case BOTH -> (inHud && inWorld) ? 0 : inHud ? ACCENT_HUD : inWorld ? ACCENT_WORLD : 0;
        };
    }

    private static int accent(Target t) {
        return switch (t) {
            case HUD -> ACCENT_HUD;
            case WORLD -> ACCENT_WORLD;
            case BOTH -> ACCENT_BOTH;
        };
    }

    private static int onAccent(Target t) {
        return t == Target.BOTH ? TEXT_ON_LIGHT_ACCENT : TEXT_ON_ACCENT;
    }

    private static int tint(Target t) {
        return switch (t) {
            case HUD -> TINT_HUD;
            case WORLD -> TINT_WORLD;
            case BOTH -> TINT_BOTH;
        };
    }

    private void scrollToThumb(int y) {
        if (scrollRange <= 0 || maxScroll <= 0) return;
        float t = (y - scrollGrab - scrollTop) / (float) scrollRange;
        scrollIndex = Math.round(Math.max(0f, Math.min(1f, t)) * maxScroll);
    }

    private static int computeMaxScroll(List<ListRow> rows, int viewH) {
        int sum = 0;
        for (int i = rows.size() - 1; i >= 0; i--) {
            sum += rows.get(i).height();
            if (sum > viewH) return i + 1;
        }
        return 0;
    }

    private void drawLens(int x, int y) {
        outline(x, y, 6, 6, TEXT_MUTED);
        fill(x + 6, y + 6, 1, 1, TEXT_MUTED);
        fill(x + 7, y + 7, 1, 1, TEXT_MUTED);
        fill(x + 8, y + 8, 1, 1, TEXT_MUTED);
    }

    private int toggleMarkWidth() {
        return Math.max(font.width("[+]"), font.width("[-]"));
    }

    private void drawTooltip(String s, int mx, int my) {
        int tw = font.width(s) + 8, th = 14;
        int tx = Math.max(2, Math.min(mx + 10, vw - tw - 2));
        int ty = Math.max(2, Math.min(my - 16, vh - th - 2));
        if (mc()) {
            fill(tx, ty, tw, th, CL_TOOLTIP);
            outline(tx, ty, tw, th, CL_BTN_EDGE);
            outline(tx + 1, ty + 1, tw - 2, th - 2, CL_BORDER);
        } else {
            fill(tx, ty, tw, th, BG_INSET);
            outline(tx, ty, tw, th, LINE_BUTTON);
        }
        text(s, tx + 4, ty + 3, TEXT_PRIMARY);
    }

    private void hit(int x, int y, int w, int h, Runnable action, Component tooltip) {
        if (drawing) hits.add(new Hit(x, y, x + w, y + h, action, tooltip, null, true));
    }

    private void fill(int x, int y, int w, int h, int color) {
        if (drawing) g.fill(x, y, x + w, y + h, color);
    }

    private boolean mc() {
        return config.isMinecraftStyle();
    }

    private void buttonFrame(int x, int y, int w, int h, boolean hover, int flatHover, int flatOutline) {
        if (mc()) {
            vanillaButton(x, y, w, h, hover, false);
            return;
        }
        if (hover && flatHover != 0) fill(x, y, w, h, flatHover);
        if (flatOutline != 0) outline(x, y, w, h, flatOutline);
    }

    private void vanillaButton(int x, int y, int w, int h, boolean hover, boolean pressed) {
        outline(x, y, w, h, hover ? 0xFFFFFFFF : CL_BTN_EDGE);
        fill(x + 1, y + 1, w - 2, h - 2, pressed ? CL_BTN_PRESSED : CL_BTN_FACE);
        if (pressed) return;
        fill(x + 1, y + 1, w - 2, 1, CL_BTN_LIGHT);
        fill(x + 1, y + 1, 1, h - 2, CL_BTN_LIGHT);
        fill(x + 1, y + h - 2, w - 2, 1, CL_BTN_SHADE);
        fill(x + w - 2, y + 2, 1, h - 3, CL_BTN_SHADE);
    }

    private void outline(int x, int y, int w, int h, int color) {
        fill(x, y, w, 1, color);
        fill(x, y + h - 1, w, 1, color);
        fill(x, y + 1, 1, h - 2, color);
        fill(x + w - 1, y + 1, 1, h - 2, color);
    }

    private void text(String s, int x, int y, int color) {
        if (drawing) g.text(font, Component.literal(s), x, y, color);
    }

    private void textOnAccent(String s, int x, int y, Target t) {
        if (!drawing) return;
        Component c = Component.literal(s);
        if (t == Target.BOTH) {
            g.text(font, c, x, y, TEXT_ON_LIGHT_ACCENT, false);
            return;
        }
        g.text(font, c, x + 1, y + 1, TEXT_SOFT_SHADOW, false);
        g.text(font, c, x, y, TEXT_ON_ACCENT, false);
    }

    private static final String[] REFRESH_ICON = {
            "......X..",
            "..XXXXXX.",
            ".X....X..",
            "X........",
            "X.......X",
            "X.......X",
            "X.......X",
            ".X.....X.",
            "..XXXXX..",
    };

    private void drawRefreshIcon(int x, int y, int size, int color) {
        int iw = REFRESH_ICON[0].length(), ih = REFRESH_ICON.length;
        int ox = x + (size - iw) / 2, oy = y + (size - ih + 1) / 2;
        for (int r = 0; r < ih; r++) {
            String line = REFRESH_ICON[r];
            for (int c = 0; c < iw; c++) {
                if (line.charAt(c) == 'X') fill(ox + c, oy + r, 1, 1, color);
            }
        }
    }

    private void textRight(String s, int right, int y, int color) {
        text(s, right - font.width(s), y, color);
    }

    private String upper(String key) {
        return Component.translatable(key).getString().toUpperCase(Locale.ROOT);
    }

    private Component heading(String key) {
        if (mc()) return Component.translatable(key).withStyle(ChatFormatting.BOLD, ChatFormatting.UNDERLINE);
        return Component.literal(upper(key));
    }

    private void headingText(String key, int x, int y) {
        if (drawing) g.text(font, heading(key), x, y, mc() ? TEXT_SELECTED : TEXT_MUTED);
    }

    private void headingRight(String key, int right, int y) {
        Component c = heading(key);
        if (drawing) g.text(font, c, right - font.width(c), y, mc() ? TEXT_SELECTED : TEXT_MUTED);
    }

    private int btnPad() {
        return 14;
    }

    private int btnH() {
        return mc() ? 20 : BTN_H;
    }

    private String ellipsize(String s, int maxW) {
        if (maxW <= 0) return "";
        if (font.width(s) <= maxW) return s;
        return font.plainSubstrByWidth(s, Math.max(0, maxW - font.width("…"))) + "…";
    }

    private List<String> wrap(String s, int maxW) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : s.split(" ")) {
            String next = cur.isEmpty() ? word : cur + " " + word;
            if (font.width(next) <= maxW || cur.isEmpty()) {
                cur = new StringBuilder(next);
            } else {
                lines.add(cur.toString());
                cur = new StringBuilder(word);
            }
        }
        if (!cur.isEmpty()) lines.add(cur.toString());
        for (int i = 0; i < lines.size(); i++) lines.set(i, ellipsize(lines.get(i), maxW));
        return lines;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        int button = click.button();
        if (button == 0 || button == 1) {
            int x = toWindowX(click.x()), y = toWindowY(click.y());
            lastClickX = x;
            lastClickY = y;
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit hit = hits.get(i);
                if (!hit.contains(x, y)) continue;
                if (hit.rowId != null) {
                    paintVal = !isOn(hit.rowId);
                    setSel(hit.rowId, paintVal);
                    painting = true;
                } else if (hit.action != null) {
                    hit.action.run();
                }
                return true;
            }
            return false;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(@NotNull MouseButtonEvent click, double offsetX, double offsetY) {
        if (sliderDragging) {
            setDepthFromX(toWindowX(click.x()));
            return true;
        }
        if (scrollDragging) {
            scrollToThumb(toWindowY(click.y()));
            return true;
        }
        if (!painting) return super.mouseDragged(click, offsetX, offsetY);
        int x = toWindowX(click.x()), y = toWindowY(click.y());
        for (Hit hit : hits) {
            if (hit.rowId != null && hit.contains(x, y)) {
                setSel(hit.rowId, paintVal);
                break;
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(@NotNull MouseButtonEvent click) {
        sliderDragging = false;
        scrollDragging = false;
        if (painting) {
            painting = false;
            commitSelection();
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hScroll, double vScroll) {
        if (vScroll != 0) scrollIndex = Math.max(0, Math.min(maxScroll, scrollIndex - (int) Math.signum(vScroll) * 2));
        return true;
    }

    @Override
    public boolean keyPressed(@NotNull KeyEvent event) {
        int key = event.key();
        if ((key == 257 || key == 335) && searchField.isFocused()) {
            selectFound();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        painting = false;
        commitSelection();
        this.minecraft.setScreenAndShow(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
