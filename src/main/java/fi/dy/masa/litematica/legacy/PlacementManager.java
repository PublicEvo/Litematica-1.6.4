package fi.dy.masa.litematica.legacy;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public final class PlacementManager {
    private final File saveFile;
    private final List<Placement> placements = new ArrayList<Placement>();
    private int selectedIndex = -1;

    public PlacementManager(File saveFile) { this.saveFile = saveFile; }
    public List<Placement> getPlacements() { return this.placements; }
    public int getSelectedIndex() { return this.selectedIndex; }
    public Placement getSelected() { return this.selectedIndex >= 0 && this.selectedIndex < this.placements.size() ? this.placements.get(this.selectedIndex) : null; }
    public void setSelectedIndex(int index) { this.selectedIndex = index >= 0 && index < this.placements.size() ? index : -1; this.save(); }
    /** Marks the placement most recently manipulated by a GUI or tool action. */
    public void select(Placement placement) {
        int index = this.placements.indexOf(placement);
        if (index >= 0 && this.selectedIndex != index) {
            this.selectedIndex = index;
            this.save();
        }
    }

    public void load() {
        this.placements.clear();
        if (!this.saveFile.isFile()) return;
        Properties properties = new Properties();
        try {
            FileInputStream stream = new FileInputStream(this.saveFile);
            properties.load(stream); stream.close();
            int count = Integer.parseInt(properties.getProperty("count", "0"));
            this.selectedIndex = Integer.parseInt(properties.getProperty("selected", "-1"));
            for (int i = 0; i < count; i++) {
                String path = properties.getProperty(i + ".file");
                if (path == null) continue;
                File file = new File(path);
                try {
                    Placement placement = new Placement(file, SchematicLoader.load(file));
                    placement.enabled = Boolean.parseBoolean(properties.getProperty(i + ".enabled", "true"));
                    placement.name = properties.getProperty(i + ".name", "");
                    placement.locked = Boolean.parseBoolean(properties.getProperty(i + ".locked", "false"));
                    placement.ignoreEntities = Boolean.parseBoolean(properties.getProperty(i + ".ignoreEntities", "false"));
                    placement.x = Integer.parseInt(properties.getProperty(i + ".x", "0"));
                    placement.y = Integer.parseInt(properties.getProperty(i + ".y", "0"));
                    placement.z = Integer.parseInt(properties.getProperty(i + ".z", "0"));
                    placement.rotation = Integer.parseInt(properties.getProperty(i + ".rotation", "0")) & 3;
                    placement.mirrored = Boolean.parseBoolean(properties.getProperty(i + ".mirrored", "false"));
                    this.placements.add(placement);
                } catch (Exception ignored) {
                    // A missing/corrupt schematic must not prevent other placements from restoring.
                }
            }
            if (this.selectedIndex < 0 || this.selectedIndex >= this.placements.size()) this.selectedIndex = this.placements.isEmpty() ? -1 : 0;
            // The verifier is the main construction aid. Restore it with loaded
            // placements so a reopened world immediately shows differences.
            if (!this.placements.isEmpty()) LegacyConfig.verifierOverlay = true;
        } catch (Exception ignored) { }
    }

    public void save() {
        Properties properties = new Properties();
        properties.setProperty("count", String.valueOf(this.placements.size()));
        properties.setProperty("selected", String.valueOf(this.selectedIndex));
        for (int i = 0; i < this.placements.size(); i++) {
            Placement placement = this.placements.get(i);
            properties.setProperty(i + ".file", placement.file.getAbsolutePath());
            properties.setProperty(i + ".enabled", String.valueOf(placement.enabled));
            properties.setProperty(i + ".name", placement.name == null ? "" : placement.name);
            properties.setProperty(i + ".locked", String.valueOf(placement.locked));
            properties.setProperty(i + ".ignoreEntities", String.valueOf(placement.ignoreEntities));
            properties.setProperty(i + ".x", String.valueOf(placement.x));
            properties.setProperty(i + ".y", String.valueOf(placement.y));
            properties.setProperty(i + ".z", String.valueOf(placement.z));
            properties.setProperty(i + ".rotation", String.valueOf(placement.rotation));
            properties.setProperty(i + ".mirrored", String.valueOf(placement.mirrored));
        }
        try {
            FileOutputStream stream = new FileOutputStream(this.saveFile);
            properties.store(stream, "Litematica Legacy placements"); stream.close();
        } catch (IOException ignored) { }
    }

    public Placement add(File file) throws IOException {
        Placement placement = new Placement(file, SchematicLoader.load(file));
        this.placements.add(placement);
        this.selectedIndex = this.placements.size() - 1;
        LegacyConfig.verifierOverlay = true;
        LegacyConfig.save();
        this.save();
        return placement;
    }
    public void remove(int index) {
        this.placements.remove(index);
        if (this.selectedIndex == index) this.selectedIndex = this.placements.isEmpty() ? -1 : Math.min(index, this.placements.size() - 1);
        else if (this.selectedIndex > index) this.selectedIndex--;
        this.save();
    }
}
