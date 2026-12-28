package fi.dy.masa.litematica.legacy.client;

import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import net.minecraft.block.Block;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.LegacyBlockNames;
import fi.dy.masa.litematica.legacy.Placement;
import fi.dy.masa.litematica.legacy.SchematicData.BlockCell;

/** The 1.6.4 material list mirrors the useful columns and controls of the modern Litematica screen. */
public final class GuiMaterialList extends GuiScreen {
    private static final int TOOLBAR_Y = 30, HEADER_Y = 59, ROW_Y = 91, ROW_H = 29;
    private final GuiScreen parent;
    private final Placement placement;
    private final List<Entry> allEntries = new ArrayList<Entry>();
    private final Set<String> hidden = new HashSet<String>();
    private final RenderItem itemRenderer = new RenderItem();
    private final RenderBlocks blockItemRenderer = new RenderBlocks();
    private GuiTextField multiplierField;
    private int scroll, multiplier = 1;
    private boolean remainingOnly, hideAvailable, infoPanel, reverse = true;
    private Sort sort = Sort.TOTAL;
    private long savedMessageUntil;
    private String savedFileName;
    private static Map<String, String> modernNames;

    public GuiMaterialList(GuiScreen parent, Placement placement) { this.parent = parent; this.placement = placement; }

    @Override public void initGui() {
        rebuild();
        buttonList.clear();
        int x = 12;
        x = add(1, x, TOOLBAR_Y, 76, "Обновить") + 3;
        x = add(2, x, TOOLBAR_Y, 142, "Отображение: " + (remainingOnly ? "Осталось" : "Вся схема")) + 3;
        x = addState(3, x, TOOLBAR_Y, 142, "Скрыть доступные: ", hideAvailable) + 3;
        addState(4, x, TOOLBAR_Y, 148, "Панель информации: ", infoPanel);
        multiplierField = new GuiTextField(fontRenderer, width - 66, TOOLBAR_Y + 3, 52, 16);
        multiplierField.setMaxStringLength(4);
        multiplierField.setText(String.valueOf(multiplier));

        int bottom = height - 26;
        add(5, 12, bottom, 136, hidden.isEmpty() ? "Показать скрытые" : "Показать скрытые (" + hidden.size() + ")");
        add(6, 152, bottom, 116, "Очистить кэш");
        add(7, 272, bottom, 142, "Записать в файл");
        add(8, width - 145, bottom, 135, "Главное меню");
        addRowButtons();
    }
    private int add(int id, int x, int y, int w, String label) { buttonList.add(new GuiButton(id, x, y, w, 20, label)); return x + w; }
    private int addState(int id, int x, int y, int w, String prefix, boolean state) { buttonList.add(new StateButton(id, x, y, w, prefix, state)); return x + w; }
    private void addRowButtons() {
        List<Entry> visible = visible();
        int first = Math.min(scroll, Math.max(0, visible.size() - rows()));
        for (int i = 0; i < rows() && first + i < visible.size(); ++i)
            buttonList.add(new GuiButton(100 + i, rowButtonX(), ROW_Y + i * ROW_H + 4, 64, 20, "Скрыть"));
    }

    private void rebuild() {
        Map<String, Entry> map = new HashMap<String, Entry>();
        for (BlockCell cell : placement.data.blocks) {
            // Direction, open/closed and water-level states do not make a
            // different material.  Original name retains real variants such
            // as mossy bricks, carpet colours and slab kinds.
            String key = cell.originalName == null || cell.originalName.length() == 0
                    ? cell.id + ":" + cell.meta : cell.originalName;
            Entry entry = map.get(key);
            if (entry == null) { entry = new Entry(key, cell.id, cell.meta, cell.originalName); map.put(key, entry); }
            entry.total++;
            if (mc.theWorld == null ||
                    mc.theWorld.getBlockId(placement.worldX(cell.x, cell.z), placement.y + cell.y, placement.worldZ(cell.x, cell.z)) != cell.id ||
                    mc.theWorld.getBlockMetadata(placement.worldX(cell.x, cell.z), placement.y + cell.y, placement.worldZ(cell.x, cell.z)) != cell.meta) {
                entry.missing++;
            }
        }
        allEntries.clear();
        allEntries.addAll(map.values());
        updateAvailable();
    }
    private void updateAvailable() {
        for (Entry entry : allEntries) {
            entry.available = 0;
            if (mc.thePlayer == null) continue;
            ItemStack wanted = itemStack(entry);
            if (wanted == null) continue;
            ItemStack[] inventory = mc.thePlayer.inventory.mainInventory;
            for (int i = 0; i < inventory.length; ++i) {
                ItemStack stack = inventory[i];
                if (stack != null && stack.itemID == wanted.itemID && (stack.getItemDamage() == wanted.getItemDamage() || wanted.getItemDamage() == 0))
                    entry.available += stack.stackSize;
            }
        }
    }
    private List<Entry> visible() {
        List<Entry> result = new ArrayList<Entry>();
        for (Entry entry : allEntries) {
            int need = entry.total * multiplier;
            if (!hidden.contains(entry.key) && !((remainingOnly || hideAvailable) && entry.available >= need)) result.add(entry);
        }
        Collections.sort(result, new Comparator<Entry>() {
            @Override public int compare(Entry a, Entry b) {
                int value;
                if (sort == Sort.NAME) value = a.displayName().compareToIgnoreCase(b.displayName());
                else if (sort == Sort.MISSING) value = a.missing(multiplier) - b.missing(multiplier);
                else if (sort == Sort.AVAILABLE) value = a.available - b.available;
                else value = a.total - b.total;
                if (value == 0) value = a.displayName().compareToIgnoreCase(b.displayName());
                return reverse ? -value : value;
            }
        });
        return result;
    }
    private int rows() { return Math.max(1, (height - ROW_Y - 51) / ROW_H); }
    private int tableRight() { return rowButtonX() - 10; }
    private int columnNameWidth() { return Math.max(190, tableRight() - 12 - 78 - 118 - 115); }
    private int columnTotalX() { return 12 + columnNameWidth(); }
    private int columnMissingX() { return columnTotalX() + 78; }
    private int columnAvailableX() { return columnMissingX() + 118; }
    private int rowButtonX() { return width - 90; }

    @Override protected void actionPerformed(GuiButton button) {
        applyMultiplier();
        if (button.id == 1) updateAvailable();
        else if (button.id == 2) remainingOnly = !remainingOnly;
        else if (button.id == 3) hideAvailable = !hideAvailable;
        else if (button.id == 4) infoPanel = !infoPanel;
        else if (button.id == 5 || button.id == 6) { hidden.clear(); scroll = 0; }
        else if (button.id == 7) writeReport();
        else if (button.id == 8) { mc.displayGuiScreen(parent); return; }
        else if (button.id >= 100) {
            List<Entry> entries = visible();
            int index = scroll + button.id - 100;
            if (index >= 0 && index < entries.size()) hidden.add(entries.get(index).key);
        }
        clampScroll();
        initGui();
    }
    private void applyMultiplier() {
        try { multiplier = Math.max(1, Math.min(9999, Integer.parseInt(multiplierField.getText().trim()))); }
        catch (Exception ignored) {}
    }
    private void clampScroll() { scroll = Math.max(0, Math.min(scroll, Math.max(0, visible().size() - rows()))); }
    private void writeReport() {
        applyMultiplier();
        String name = "material_list_" + new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date()) + ".txt";
        File file = new File(mc.mcDataDir, name);
        try {
            FileWriter writer = new FileWriter(file);
            writer.write("Litematica materials: " + placement.getDisplayName() + "\nName\tTotal\tMissing\tAvailable\n");
            for (Entry entry : allEntries) writer.write(entry.displayName() + "\t" + (entry.total * multiplier) + "\t" + entry.missing(multiplier) + "\t" + entry.available + "\n");
            writer.close();
            savedFileName = name;
            savedMessageUntil = System.currentTimeMillis() + 5000L;
        } catch (IOException ignored) {}
    }

    @Override public void drawScreen(int mouseX, int mouseY, float tick) {
        drawWorldBackground(0);
        restoreGuiState();
        drawString(fontRenderer, "Список материалов голограммы '" + placement.getDisplayName() + "'", 22, 10, 0xFFFFFF);
        drawString(fontRenderer, "Множитель:", width - 145, TOOLBAR_Y + 7, 0xFFFFFF);
        List<Entry> entries = visible();
        int listBottom = ROW_Y + rows() * ROW_H;
        drawTableHeader();
        int first = Math.min(scroll, Math.max(0, entries.size() - rows()));
        Entry hovered = hoveredEntry(entries, first, mouseX, mouseY);
        for (int i = 0; i < rows() && first + i < entries.size(); ++i) {
            Entry entry = entries.get(first + i);
            int y = ROW_Y + i * ROW_H;
            int color = entry == hovered ? 0xB03B3B3B : ((i & 1) == 0 ? 0xA8181818 : 0xA8000000);
            drawRect(12, y, width - 12, y + ROW_H - 1, color);
            drawItem(entry, 19, y + 7);
            drawString(fontRenderer, entry.displayName(), 49, y + 11, 0xFFFFFF);
            drawString(fontRenderer, String.valueOf(entry.total * multiplier), columnTotalX() + 7, y + 11, 0xFFFFFF);
            drawString(fontRenderer, String.valueOf(entry.missing(multiplier)), columnMissingX() + 7, y + 11, entry.missing(multiplier) == 0 ? 0xFF55FF55 : 0xFFFF5555);
            drawString(fontRenderer, String.valueOf(entry.available), columnAvailableX() + 7, y + 11, entry.available >= entry.total * multiplier ? 0xFF55FF55 : 0xFFFF5555);
        }
        drawScrollBar(entries.size(), first, listBottom);
        int total = 0, missing = 0;
        for (Entry entry : allEntries) { total += entry.total * multiplier; missing += entry.missing(multiplier); }
        double done = total == 0 ? 100D : (total - missing) * 100D / total;
        double miss = total == 0 ? 0D : missing * 100D / total;
        drawString(fontRenderer, "Всего: " + total + " предметов / Прогресс: готово " + percent(done) + " % / пропущено " + percent(miss) + " % / не совпадает 0.0 %", 12, height - 46, 0xFFFFFF);
        multiplierField.drawTextBox();
        super.drawScreen(mouseX, mouseY, tick);
        if (hovered != null) drawEntryInfo(hovered, mouseX, mouseY);
        drawSavedMessage();
    }
    private static String percent(double value) { return String.format(java.util.Locale.US, "%.1f", Double.valueOf(value)); }
    private void drawItem(Entry entry, int x, int y) {
        if (entry.id <= 0) return;
        try {
            // Use the game's real inventory renderer instead of drawing a
            // block texture flat.  This preserves the familiar 3D item
            // projection and the biome/item tint used for leaves and plants.
            if (isForcedBlockIcon(entry)) renderBlockIcon(entry, x, y);
            else itemRenderer.renderItemIntoGUI(fontRenderer, mc.renderEngine, itemStack(entry), x, y);
        } catch (Throwable ignored) {
            drawRect(x, y, x + 16, y + 16, 0xFF5A5A5A);
        } finally {
            // RenderItem changes depth, lighting and tint state.  Leaving any
            // of those on corrupts the table after a scroll refresh.
            restoreGuiState();
        }
    }
    private ItemStack itemStack(Entry entry) {
        // These blocks have dedicated inventory items; using the block ID
        // shows only a half/model fragment in 1.6.4.
        if (entry.id == 26) return new ItemStack(Item.bed.itemID, 1, 0);
        if (entry.id == 64) return new ItemStack(Item.doorWood.itemID, 1, 0);
        if (entry.id == 71) return new ItemStack(Item.doorIron.itemID, 1, 0);
        if (entry.id == 63 || entry.id == 68) return new ItemStack(Item.sign.itemID, 1, 0);
        if (entry.id == 118) return new ItemStack(118, 1, 0); // fluid level is a block state, not an item state
        if (entry.id == 91) return new ItemStack(91, 1, 0); // do not turn jack-o-lantern facing into item damage
        // These are placed as blocks, but have separate item IDs in 1.6.4.
        if (entry.id == 93 || entry.id == 94) return new ItemStack(356, 1, 0); // repeater
        if (entry.id == 55) return new ItemStack(331, 1, 0); // redstone dust
        if (entry.id == 149 || entry.id == 150) return new ItemStack(404, 1, 0); // comparator
        if (entry.id == 44 || entry.id == 126) return new ItemStack(entry.id, 1, entry.meta & 7); // top-half state is not part of the item
        return new ItemStack(entry.id, 1, entry.meta);
    }
    private boolean isForcedBlockIcon(Entry entry) {
        return entry.id == 33 || entry.id == 34 || entry.id == 54 || entry.id == 96 ||
               entry.id == 118 || entry.id == 140 || entry.id == 146;
    }
    private void renderBlockIcon(Entry entry, int x, int y) {
        int id = entry.id == 34 ? 33 : entry.id; // a piston head is not an item; show its piston.
        Block block = id >= 0 && id < Block.blocksList.length ? Block.blocksList[id] : null;
        if (block == null) { itemRenderer.renderItemIntoGUI(fontRenderer, mc.renderEngine, itemStack(entry), x, y); return; }
        GL11.glPushMatrix();
        GL11.glTranslatef(x - 2, y + 3, 100.0F);
        GL11.glScalef(10.0F, 10.0F, 10.0F);
        GL11.glTranslatef(1.0F, 0.5F, 1.0F);
        GL11.glRotatef(210.0F, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-90.0F, 0.0F, 1.0F, 0.0F);
        mc.renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        RenderHelper.enableGUIStandardItemLighting();
        // 1.0 is full world brightness and visibly overexposes special
        // block models beside normal RenderItem icons.
        GL11.glColor4f(0.80F, 0.80F, 0.80F, 1.0F);
        blockItemRenderer.renderBlockAsItem(block, entry.meta, 0.80F);
        RenderHelper.disableStandardItemLighting();
        GL11.glPopMatrix();
    }
    private static void restoreGuiState() {
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }
    private void drawScrollBar(int count, int first, int bottom) {
        int x = width - 18;
        drawRect(x, ROW_Y, x + 5, bottom, 0xAA303030);
        if (count <= rows()) { drawRect(x, ROW_Y, x + 5, bottom, 0xFFAAAAAA); return; }
        int h = Math.max(12, (bottom - ROW_Y) * rows() / count);
        int y = ROW_Y + (bottom - ROW_Y - h) * first / Math.max(1, count - rows());
        drawRect(x, y, x + 5, y + h, 0xFFE0E0E0);
    }
    private void drawTableHeader() {
        drawHeaderCell(12, columnTotalX(), "Название", Sort.NAME);
        drawHeaderCell(columnTotalX(), columnMissingX(), "Всего", Sort.TOTAL);
        drawHeaderCell(columnMissingX(), columnAvailableX(), "Пропущено", Sort.MISSING);
        drawHeaderCell(columnAvailableX(), tableRight(), "Доступно", Sort.AVAILABLE);
    }
    private void drawHeaderCell(int left, int right, String text, Sort target) {
        drawRect(left, HEADER_Y, right, HEADER_Y + 28, 0xFF515151);
        drawRect(left + 1, HEADER_Y + 1, right - 1, HEADER_Y + 27, 0xCE000000);
        int textX = left + Math.max(5, (right - left - fontRenderer.getStringWidth(text)) / 2);
        drawString(fontRenderer, text, textX, HEADER_Y + 9, 0xFFFFFFFF);
        if (sort == target) {
            GL11.glColor4f(1F, 1F, 1F, 1F);
            mc.renderEngine.bindTexture(new net.minecraft.util.ResourceLocation("litematica", "textures/gui/gui_widgets.png"));
            drawTexturedModalRect(right - 17, HEADER_Y + 6, 209, reverse ? 15 : 0, 15, 15);
        }
    }
    private void drawBold(String text, int x, int y, int color) {
        fontRenderer.drawString(text, x, y, color);
        fontRenderer.drawString(text, x + 1, y, color);
    }
    private void drawSavedMessage() {
        if (savedFileName == null || System.currentTimeMillis() > savedMessageUntil) return;
        String line1 = "Список материалов сохранён в файл";
        String line2 = savedFileName;
        int boxWidth = Math.max(fontRenderer.getStringWidth(line1), fontRenderer.getStringWidth(line2)) + 28;
        int x = (width - boxWidth) / 2;
        int y = height / 2 - 22;
        drawRect(x, y, x + boxWidth, y + 44, 0xFFAAAAAA);
        drawRect(x + 2, y + 2, x + boxWidth - 2, y + 42, 0xF0000000);
        drawString(fontRenderer, line1, x + 14, y + 11, 0xFF55FF55);
        drawString(fontRenderer, line2, x + 14, y + 25, 0xFF55FF55);
    }
    private Entry hoveredEntry(List<Entry> entries, int first, int mouseX, int mouseY) {
        if (mouseX < 12 || mouseX >= rowButtonX() - 4 || mouseY < ROW_Y || mouseY >= ROW_Y + rows() * ROW_H) return null;
        int index = first + (mouseY - ROW_Y) / ROW_H;
        return index >= 0 && index < entries.size() ? entries.get(index) : null;
    }
    private void drawEntryInfo(Entry entry, int mouseX, int mouseY) {
        int boxWidth = Math.max(318, fontRenderer.getStringWidth(entry.displayName()) + 186);
        int boxHeight = 96;
        int x = Math.min(mouseX + 10, width - boxWidth - 8);
        int y = Math.min(mouseY + 10, height - boxHeight - 8);
        if (x < 8) x = 8;
        if (y < 8) y = 8;
        drawRect(x, y, x + boxWidth, y + boxHeight, 0xFF515151);
        drawRect(x + 1, y + 1, x + boxWidth - 1, y + boxHeight - 1, 0xEC000000);
        drawString(fontRenderer, "Название", x + 14, y + 14, 0xFFFFFFFF);
        drawItem(entry, x + 146, y + 10);
        drawString(fontRenderer, entry.displayName(), x + 170, y + 14, 0xFFFFFFFF);
        drawString(fontRenderer, "Всего", x + 14, y + 38, 0xFFFFFFFF);
        drawString(fontRenderer, String.valueOf(entry.total * multiplier), x + 146, y + 38, 0xFFFFFFFF);
        drawString(fontRenderer, "Пропущено", x + 14, y + 62, 0xFFFFFFFF);
        drawString(fontRenderer, String.valueOf(entry.missing(multiplier)), x + 146, y + 62, entry.missing(multiplier) == 0 ? 0xFF55FF55 : 0xFFFF5555);
        drawString(fontRenderer, "Доступно", x + 14, y + 78, 0xFFFFFFFF);
        drawString(fontRenderer, String.valueOf(entry.available), x + 146, y + 78, entry.available >= entry.total * multiplier ? 0xFF55FF55 : 0xFFFF5555);
    }
    @Override public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) { scroll -= wheel > 0 ? 1 : -1; clampScroll(); initGui(); }
    }
    @Override protected void mouseClicked(int x, int y, int button) {
        if (button == 0 && y >= HEADER_Y && y < HEADER_Y + 28) {
            Sort next = x < columnTotalX() ? Sort.NAME : (x < columnMissingX() ? Sort.TOTAL : (x < columnAvailableX() ? Sort.MISSING : Sort.AVAILABLE));
            if (sort == next) reverse = !reverse; else { sort = next; reverse = next != Sort.NAME; }
            clampScroll();
            initGui();
            return;
        }
        super.mouseClicked(x, y, button);
        multiplierField.mouseClicked(x, y, button);
    }
    @Override public void updateScreen() { multiplierField.updateCursorCounter(); }
    @Override protected void keyTyped(char character, int key) {
        if (key == Keyboard.KEY_ESCAPE) { mc.displayGuiScreen(parent); return; }
        if (key == Keyboard.KEY_RETURN) { applyMultiplier(); initGui(); return; }
        if (multiplierField.textboxKeyTyped(character, key)) return;
        super.keyTyped(character, key);
    }
    @Override public boolean doesGuiPauseGame() { return false; }

    private enum Sort { NAME, TOTAL, MISSING, AVAILABLE }
    private static final class Entry {
        final String key; final int id, meta; final String originalName; int total, missing, available;
        Entry(String key, int id, int meta, String originalName) { this.key=key; this.id=id; this.meta=meta; this.originalName=originalName; }
        int missing(int multiplier) { return multiplier == 1 ? missing : total * multiplier; }
        String displayName() {
            String canonicalName = originalName == null ? LegacyBlockNames.name(id, meta) : originalName;
            String modern = modernName(canonicalName);
            if (modern != null) return modern;
            if (id >= 0 && id < Block.blocksList.length && Block.blocksList[id] != null) {
                try {
                    String local = Block.blocksList[id].getLocalizedName();
                    if (local != null && !local.startsWith("tile.") && !local.endsWith(".name")) return local;
                } catch (Throwable ignored) {}
            }
            if (id == 159) return color(meta) + " Stained Hardened Clay";
            if (id == 172) return "Hardened Clay";
            if (originalName == null || originalName.length() == 0) return "Блок " + id;
            int colon = originalName.indexOf(':');
            return title((colon >= 0 ? originalName.substring(colon + 1) : originalName).replace('_', ' '));
        }
    }
    private static String color(int meta) {
        String[] values = { "White", "Orange", "Magenta", "Light Blue", "Yellow", "Lime", "Pink", "Gray", "Light Gray", "Cyan", "Purple", "Blue", "Brown", "Green", "Red", "Black" };
        return values[meta & 15];
    }
    private static String title(String text) {
        String out = ""; boolean uppercase = true;
        for (int i = 0; i < text.length(); ++i) {
            char c = text.charAt(i);
            out += uppercase ? Character.toUpperCase(c) : c;
            uppercase = c == ' ' || c == '-' || c == '/';
        }
        return out;
    }
    private static synchronized String modernName(String originalName) {
        if (originalName == null || !originalName.startsWith("minecraft:")) return null;
        if (modernNames == null) {
            modernNames = new HashMap<String, String>();
            InputStream input = null;
            try {
                input = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation("litematica", "lang/ru_ru.json")).getInputStream();
                JsonObject json = new JsonParser().parse(new InputStreamReader(input, "UTF-8")).getAsJsonObject();
                for (Map.Entry<String, JsonElement> entry : json.entrySet()) modernNames.put(entry.getKey(), entry.getValue().getAsString());
            } catch (Exception ignored) {
            } finally {
                if (input != null) try { input.close(); } catch (IOException ignored) {}
            }
        }
        String key = "block." + originalName.replace(':', '.');
        String result = modernNames.get(key);
        if (result == null) result = modernNames.get("item." + originalName.replace(':', '.'));
        return result;
    }
    private static final class StateButton extends GuiButton {
        private final String prefix; private final boolean state;
        StateButton(int id, int x, int y, int width, String prefix, boolean state) { super(id, x, y, width, 20, ""); this.prefix=prefix; this.state=state; }
        @Override public void drawButton(net.minecraft.client.Minecraft minecraft, int mouseX, int mouseY) {
            super.drawButton(minecraft, mouseX, mouseY);
            int x = xPosition + 5;
            minecraft.fontRenderer.drawStringWithShadow(prefix, x, yPosition + 6, 0xFFFFFF);
            minecraft.fontRenderer.drawStringWithShadow(state ? "Вкл" : "Выкл", x + minecraft.fontRenderer.getStringWidth(prefix), yPosition + 6, state ? 0xFF55FF55 : 0xFFFF5555);
        }
    }
}
