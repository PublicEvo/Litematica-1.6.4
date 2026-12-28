package fi.dy.masa.litematica.legacy.client;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.text.SimpleDateFormat;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.ResourceLocation;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.NbtReader;

/** Save dialog for a loaded schematic; writes an exact copy under a new file name. */
public final class GuiLoadedSchematicSave extends GuiScreen {
    private final GuiScreen parent; private final File source;
    private GuiTextField nameField, searchField; private boolean ignoreEntities, fromHologram, visibleOnly, supportBlocks;
    private String status; private File[] files = new File[0]; private int selected = -1;
    private FileInfo info;
    public GuiLoadedSchematicSave(GuiScreen parent, File source){this.parent=parent;this.source=source;}
    @Override public void initGui(){
        buttonList.clear(); String n=source.getName();int dot=n.lastIndexOf('.');if(dot>0)n=n.substring(0,dot);Keyboard.enableRepeatEvents(true);
        nameField=new GuiTextField(fontRenderer,12,35,Math.max(180,width*3/5-22),18);nameField.setMaxStringLength(64);nameField.setText(n);
        buttonList.add(new GuiButton(1,12,63,145,20,"Сохранить схему"));
        buttonList.add(new CheckButton(2,width*3/5+10,29,"Исключить сущности",ignoreEntities));
        buttonList.add(new CheckButton(3,width*3/5+10,47,"Сохранить из мира голограмм",fromHologram));
        buttonList.add(new CheckButton(4,width*3/5+10,65,"Только видимые блоки (экспериментально)",visibleOnly));
        buttonList.add(new CheckButton(5,width*3/5+10,83,"Блоки поддержки",supportBlocks));
        buttonList.add(new GuiButton(6,width-120,height-26,110,20,"Назад"));
        String search=searchField==null?"":searchField.getText();searchField=new GuiTextField(fontRenderer,18,103,Math.max(80,width*3/5-58),18);searchField.setMaxStringLength(64);searchField.setText(search);
        files=directoryFiles(search); if(info==null)info=FileInfo.read(source);
    }
    private File[] directoryFiles(String search){File[] raw=LegacyLitematica.schematicDirectory.listFiles();if(raw==null)return new File[0];search=search.toLowerCase();int count=0;for(int i=0;i<raw.length;i++)if(isSchematic(raw[i])&&raw[i].getName().toLowerCase().contains(search))count++;File[] result=new File[count];int p=0;for(int i=0;i<raw.length;i++)if(isSchematic(raw[i])&&raw[i].getName().toLowerCase().contains(search))result[p++]=raw[i];Arrays.sort(result,new Comparator<File>(){public int compare(File a,File b){return a.getName().compareToIgnoreCase(b.getName());}});return result;}
    private static boolean isSchematic(File file){String n=file.getName().toLowerCase();return file.isFile()&&(n.endsWith(".litematic")||n.endsWith(".schem")||n.endsWith(".schematic")||n.endsWith(".nbt"));}
    @Override protected void actionPerformed(GuiButton b){
        if(b.id==6){mc.displayGuiScreen(parent);return;} if(b.id==2)ignoreEntities=!ignoreEntities;if(b.id==3)fromHologram=!fromHologram;if(b.id==4)visibleOnly=!visibleOnly;if(b.id==5)supportBlocks=!supportBlocks;
        if(b.id==1)save(); initGui();
    }
    private void save(){
        String name=nameField.getText().trim().replaceAll("[\\\\/:*?\"<>|]","_");if(name.length()==0){status="Введите имя схемы";return;}
        if(!name.toLowerCase().endsWith(".litematic"))name+=".litematic"; File target=new File(LegacyLitematica.schematicDirectory,name);
        if(target.exists()&&!isShiftKeyDown()){status="Файл уже существует: удерживайте Shift для замены";return;}
        try{FileInputStream in=new FileInputStream(source);FileOutputStream out=new FileOutputStream(target);byte[] buffer=new byte[8192];int read;while((read=in.read(buffer))>=0)out.write(buffer,0,read);in.close();out.close();status="Схема сохранена: "+target.getName();}catch(Exception e){status="Не удалось сохранить: "+e.getMessage();}
    }
    @Override public void drawScreen(int mouseX,int mouseY,float tick){
        drawWorldBackground(0);drawString(fontRenderer,"Litematica v0.1.0 => Управление загруженными схемами => Сохранить временную схему в файл",22,10,0xFFFFFF);
        int split=width*3/5;drawRect(12,100,split-8,height-38,0xA0000000);drawRect(split+4,100,width-12,height-38,0xD0000000);
        GL11.glColor4f(1F,1F,1F,1F);mc.renderEngine.bindTexture(new ResourceLocation("litematica","textures/gui/gui_widgets.png"));drawTexturedModalRect(split-35,105,156,36,12,12);int rows=Math.max(1,(height-145)/25);for(int i=0;i<rows&&i<files.length;i++){int y=127+i*25;int color=i==selected?0xA0707070:(i&1)==0?0x80303030:0x80101010;drawRect(18,y,split-12,y+23,color);GL11.glColor4f(1F,1F,1F,1F);mc.renderEngine.bindTexture(new ResourceLocation("litematica","textures/gui/gui_widgets.png"));drawTexturedModalRect(23,y+6,144,SchematicGuiIcons.fileIconV(files[i]),12,12);drawString(fontRenderer,baseName(files[i]),42,y+7,0xFFFFFF);}
        drawInfo(split+13);
        if(status!=null)drawString(fontRenderer,status,12,88,status.startsWith("Схема")?0xFF55FF55:0xFFFF5555);nameField.drawTextBox();searchField.drawTextBox();super.drawScreen(mouseX,mouseY,tick);
    }
    private void drawInfo(int x){FileInfo value=info==null?FileInfo.read(source):info;int y=111;y=infoLine("Название:",x,y,0xA0A0A0);y=infoLine(value.name,x+6,y,0xFFFFFF)+5;y=infoLine("Автор схемы: "+value.author,x,y,0xA0A0A0);y=infoLine("Создана: "+value.date,x,y,0xA0A0A0);y=infoLine("Регионов: "+value.regions,x,y,0xA0A0A0);y=infoLine("Блоков/Объём: "+value.blocks+"/"+value.volume,x,y,0xA0A0A0);y=infoLine("Суммарный размер: "+value.size,x,y,0xA0A0A0);y=infoLine("Версия Litematic: "+value.version,x,y,0xA0A0A0);infoLine("Майнкрафт: "+value.minecraft,x,y,0xA0A0A0);}
    private int infoLine(String text,int x,int y,int color){int max=Math.max(40,width-x-20);String rest=text;while(rest.length()>0){String line=fontRenderer.trimStringToWidth(rest,max);if(line.length()<rest.length()){int space=line.lastIndexOf(' ');if(space>0){line=line.substring(0,space);rest=rest.substring(space+1);}else rest=rest.substring(line.length());}else rest="";drawString(fontRenderer,line,x,y,color);y+=11;}return y;}
    private static String baseName(File file){String n=file.getName();int d=n.lastIndexOf('.');return d>0?n.substring(0,d):n;}
    @Override protected void mouseClicked(int x,int y,int button){super.mouseClicked(x,y,button);nameField.mouseClicked(x,y,button);searchField.mouseClicked(x,y,button);int rows=Math.max(1,(height-145)/25);if(x>=18&&x<width*3/5-12&&y>=127&&y<127+rows*25){int i=(y-127)/25;if(i<files.length){selected=i;String n=baseName(files[i]);nameField.setText(n);info=FileInfo.read(files[i]);}}}
    @Override public void updateScreen(){nameField.updateCursorCounter();searchField.updateCursorCounter();}
    @Override public void onGuiClosed(){Keyboard.enableRepeatEvents(false);}
    @Override protected void keyTyped(char c,int key){if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}if(key==Keyboard.KEY_RETURN){save();return;}if(searchField.textboxKeyTyped(c,key)){files=directoryFiles(searchField.getText());selected=-1;return;}if(nameField.textboxKeyTyped(c,key))return;super.keyTyped(c,key);}
    @Override public boolean doesGuiPauseGame(){return false;}
    @SuppressWarnings("unchecked")
    static final class FileInfo {
        String name,author,date,size; int regions,blocks,volume,version; String minecraft;
        static FileInfo read(File file){FileInfo out=new FileInfo();out.name=baseName(file);out.author="?";out.date="?";out.size="?";out.minecraft="?";try{Map<String,Object> root=NbtReader.read(file);Map<String,Object> meta=compound(root.get("Metadata"));if(meta.size()==0)meta=root;out.name=text(meta.get("Name"),out.name);out.author=text(meta.get("Author"),text(root.get("author"),"?"));long time=number(meta.get("TimeCreated"),0);out.date=time>0?new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(time)):"?";out.regions=number(meta.get("RegionCount"),root.get("Regions") instanceof Map?((Map<?,?>)root.get("Regions")).size():1);out.blocks=number(meta.get("TotalBlocks"),0);out.volume=number(meta.get("TotalVolume"),0);Map<String,Object> size=compound(meta.get("EnclosingSize"));if(size.size()>0)out.size=number(size.get("x"),0)+" x "+number(size.get("y"),0)+" x "+number(size.get("z"),0);else if(root.containsKey("Width"))out.size=number(root.get("Width"),0)+" x "+number(root.get("Height"),0)+" x "+number(root.get("Length"),0);out.version=number(root.get("Version"),0);int data=number(root.get("MinecraftDataVersion"),0);out.minecraft=data>0?String.valueOf(data):"?";}catch(Exception ignored){}return out;}
        private static Map<String,Object> compound(Object value){return value instanceof Map?(Map<String,Object>)value:new LinkedHashMap<String,Object>();}
        private static int number(Object value,int fallback){return value instanceof Number?((Number)value).intValue():fallback;}
        private static String text(Object value,String fallback){return value==null?fallback:String.valueOf(value);}
    }
    private static final class CheckButton extends GuiButton {private final String label;private final boolean checked;CheckButton(int id,int x,int y,String label,boolean checked){super(id,x,y,0,18,"");this.label=label;this.checked=checked;this.width=net.minecraft.client.Minecraft.getMinecraft().fontRenderer.getStringWidth(label)+20;}@Override public void drawButton(net.minecraft.client.Minecraft m,int mx,int my){if(!drawButton)return;GuiScreen.drawRect(xPosition,yPosition,xPosition+15,yPosition+15,0xFFE0E0E0);GuiScreen.drawRect(xPosition+2,yPosition+2,xPosition+13,yPosition+13,0xFF202020);if(checked)m.fontRenderer.drawStringWithShadow("x",xPosition+4,yPosition+3,0xFF55FF55);m.fontRenderer.drawStringWithShadow(label,xPosition+20,yPosition+3,0xFFFFFF);}}
}
