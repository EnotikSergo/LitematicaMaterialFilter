package com.enotiksergo.litematicafilter.config;

import com.enotiksergo.litematicafilter.hud.MaterialHudRenderer;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public class FilterConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("LitematicaFilter/Config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("litematicafilter.json");
    private static FilterConfig INSTANCE;

    private boolean enabled = false;
    private FilterMode mode = FilterMode.BLACKLIST;
    private Set<String> renderTargets = new HashSet<>();
    private Set<String> materialTargets = new HashSet<>();
    private Set<String> rawTargets = new HashSet<>();
    private boolean showEntities = true;
    private boolean showRawHud = false;
    private boolean showMaterialHud = false;
    private boolean hideCollected = true;
    private boolean rawOnly = false;
    private int rawDepth = 0;
    private boolean minecraftStyle = true;
    private Set<String> collapsedItems = new HashSet<>();

    public static FilterConfig getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new FilterConfig();
            INSTANCE.load();
        }
        return INSTANCE;
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; save(); MaterialHudRenderer.invalidateCache();}
    public void toggleEnabled() { setEnabled(!this.enabled); }

    public FilterMode getMode() { return mode; }
    public void setMode(FilterMode mode) { this.mode = mode; save(); MaterialHudRenderer.invalidateCache();}

    public boolean isShowEntities() { return showEntities; }
    public void toggleShowEntities() { setShowEntities(!this.showEntities); }
    public void setShowEntities(boolean v) { this.showEntities = v; save(); }

    public boolean isShowRawHud() { return showRawHud; }
    public void toggleShowRawHud() { setShowRawHud(!this.showRawHud); }
    public void setShowRawHud(boolean v) {
        this.showRawHud = v;
        if (v) this.rawOnly = false;
        save(); MaterialHudRenderer.resetPage(); MaterialHudRenderer.invalidateCache();
    }

    public boolean isRawOnly() { return rawOnly; }
    public boolean isMinecraftStyle() { return minecraftStyle; }
    public void setMinecraftStyle(boolean v) { this.minecraftStyle = v; save(); }

    public int getRawDepth() { return rawDepth; }
    public void setRawDepth(int v) {
        if (v == rawDepth) return;
        this.rawDepth = Math.max(0, v);
        save(); MaterialHudRenderer.invalidateCache();
    }

    public void setRawOnly(boolean v) {
        this.rawOnly = v;
        if (v) this.showRawHud = false;
        save(); MaterialHudRenderer.resetPage(); MaterialHudRenderer.invalidateCache();
    }

    public boolean isShowMaterialHud() { return showMaterialHud; }
    public void setShowMaterialHud(boolean v) { this.showMaterialHud = v; save(); MaterialHudRenderer.invalidateCache(); }
    public void toggleShowMaterialHud() { setShowMaterialHud(!this.showMaterialHud); }

    public Set<String> getRenderTargets() { return renderTargets; }
    public void setRenderTargets(Set<String> targets) {
        this.renderTargets.clear();
        for (String t : targets) this.renderTargets.add(t.toLowerCase().trim());
        save(); MaterialHudRenderer.invalidateCache();
    }
    public void clearRenderTargets() { this.renderTargets.clear(); save(); MaterialHudRenderer.invalidateCache(); }

    public Set<String> getMaterialTargets() { return materialTargets; }
    public void setMaterialTargets(Set<String> targets) {
        this.materialTargets.clear();
        for (String t : targets) this.materialTargets.add(t.toLowerCase().trim());
        save(); MaterialHudRenderer.invalidateCache();
    }
    public Set<String> getRawTargets() { return rawTargets; }
    public void setRawTargets(Set<String> targets) {
        this.rawTargets.clear();
        for (String t : targets) this.rawTargets.add(t.toLowerCase().trim());
        save(); MaterialHudRenderer.invalidateCache();
    }

    public boolean shouldShowRaw(String itemId) {
        if (rawTargets.isEmpty()) return true;
        boolean contains = rawTargets.contains(itemId.toLowerCase().trim());
        return (mode == FilterMode.WHITELIST) == contains;
    }

    public void clearMaterialTargets() { this.materialTargets.clear(); save(); MaterialHudRenderer.invalidateCache(); }

    public boolean isHideCollected() { return hideCollected; }
    public void setHideCollected(boolean v) { this.hideCollected = v; save(); MaterialHudRenderer.invalidateCache(); }

    public boolean isCollapsed(String itemId) { return collapsedItems.contains(itemId.toLowerCase().trim()); }
    public void toggleCollapsed(String itemId) {
        String id = itemId.toLowerCase().trim();
        if (!collapsedItems.remove(id)) collapsedItems.add(id);
        save();
    }

    public boolean shouldShow(String blockId) {
        if (!enabled) return false;
        if (renderTargets.isEmpty()) return mode != FilterMode.BLACKLIST;
        boolean contains = renderTargets.contains(blockId.toLowerCase().trim());
        return (mode == FilterMode.WHITELIST) != contains;
    }

    public boolean shouldShowInMaterial(String blockId) {
        if (materialTargets.isEmpty()) {
            return mode != FilterMode.WHITELIST;
        }

        boolean contains = materialTargets.contains(blockId.toLowerCase().trim());
        return (mode == FilterMode.WHITELIST) == contains;
    }

    public void load() {
        File file = CONFIG_PATH.toFile();
        if (!file.exists()) { save(); return; }
        try (FileReader reader = new FileReader(file)) {
            FilterConfig loaded = GSON.fromJson(reader, FilterConfig.class);
            if (loaded != null) {
                this.enabled = loaded.enabled;
                this.mode = loaded.mode != null ? loaded.mode : FilterMode.WHITELIST;
                this.renderTargets = loaded.renderTargets != null ? loaded.renderTargets : new HashSet<>();
                this.materialTargets = loaded.materialTargets != null ? loaded.materialTargets : new HashSet<>();
                this.rawTargets = loaded.rawTargets != null ? loaded.rawTargets : new HashSet<>();
                this.showEntities = loaded.showEntities;
                this.showRawHud = loaded.showRawHud;
                this.showMaterialHud = loaded.showMaterialHud;
                this.hideCollected = loaded.hideCollected;
                this.rawOnly = loaded.rawOnly;
                this.rawDepth = Math.max(0, loaded.rawDepth);
                this.minecraftStyle = loaded.minecraftStyle;
                this.collapsedItems = loaded.collapsedItems != null ? loaded.collapsedItems : new HashSet<>();
            }
        } catch (IOException e) { LOGGER.error("Failed to load config", e); }
    }

    public void save() {
        File file = CONFIG_PATH.toFile();
        try (FileWriter writer = new FileWriter(file)) { GSON.toJson(this, writer); }
        catch (IOException e) { LOGGER.error("Failed to save config", e); }
    }
}