package fi.dy.masa.litematica.legacy.client;

import java.io.File;
import java.util.Arrays;
import java.util.Comparator;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.ResourceLocation;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.SelectionSchematicWriter;

/** Naming and save confirmation page for a selected world region. */
public final class GuiAreaSelectionSave extends GuiScreen {
    private static final ResourceLocation WIDGETS=new ResourceLocation("litematica","textures/gui/gui_widgets.png");
    private final GuiScreen parent; private GuiTextField name,search; private String notice; private boolean success;
    private File[] files=new File[0]; private File selected; private GuiLoadedSchematicSave.FileInfo info; private int scroll;
    public GuiAreaSelectionSave(GuiScreen parent){this.parent=parent;}
    @Override public void initGui(){Keyboard.enableRepeatEvents(true);buttonList.clear();String current=name==null?"Unnamed":name.getText(),filter=search==null?"":search.getText();int split=split();name=new GuiTextField(fontRenderer,24,44,Math.max(180,split-48),18);name.setMaxStringLength(64);name.setText(current);search=new GuiTextField(fontRenderer,18,112,Math.max(80,split-58),18);search.setMaxStringLength(64);search.setText(filter);files=findFiles(filter);buttonList.add(new GuiButton(1,24,72,145,20,"Сохранить схему"));buttonList.add(new GuiButton(2,width-126,height-26,116,20,"Назад"));}
    private int split(){return width*3/5;}
    private static boolean valid(File file){String n=file.getName().toLowerCase();return file.isFile()&&(n.endsWith(".litematic")||n.endsWith(".schem")||n.endsWith(".schematic")||n.endsWith(".nbt"));}
    private File[] findFiles(String filter){File[] raw=LegacyLitematica.schematicDirectory.listFiles();if(raw==null)return new File[0];filter=filter.toLowerCase();int count=0;for(int i=0;i<raw.length;i++)if(valid(raw[i])&&raw[i].getName().toLowerCase().contains(filter))count++;File[] out=new File[count];int p=0;for(int i=0;i<raw.length;i++)if(valid(raw[i])&&raw[i].getName().toLowerCase().contains(filter))out[p++]=raw[i];Arrays.sort(out,new Comparator<File>(){public int compare(File a,File b){return a.getName().compareToIgnoreCase(b.getName());}});return out;}
    private int rows(){return Math.max(1,(height-166)/25);}
    @Override protected void actionPerformed(GuiButton b){if(b.id==2){mc.displayGuiScreen(parent);return;}if(b.id==1)save();}
    private void save(){String base=name.getText().trim().replaceAll("[\\\\/:*?\"<>|]","_");if(base.length()==0){notice="Введите название схемы";success=false;return;}if(!base.toLowerCase().endsWith(".schematic"))base+=".schematic";File target=new File(LegacyLitematica.schematicDirectory,base);if(target.exists()&&!isShiftKeyDown()){notice="Файл уже есть: удерживайте Shift для замены";success=false;return;}try{SelectionSchematicWriter.write(mc.theWorld,LegacyLitematica.selection,target);notice="Схема '"+base.substring(0,base.length()-10)+"' сохранена";success=true;files=findFiles(search.getText());select(target);}catch(Exception e){notice="Ошибка сохранения: "+e.getMessage();success=false;}}
    private void select(File file){selected=file;info=file==null?null:GuiLoadedSchematicSave.FileInfo.read(file);if(file!=null)name.setText(baseName(file));}
    @Override public void drawScreen(int mx,int my,float tick){
        drawWorldBackground(0);drawString(fontRenderer,"Редактор региона (простой режим) => Сохранить выбранный регион как схему",22,10,0xFFFFFF);drawString(fontRenderer,"Название схемы",24,30,0xE0E0E0);
        int split=split(),right=split-8;drawRect(12,108,right,height-38,0xA0000000);drawRect(split+4,108,width-12,height-38,0xD0000000);GL11.glColor4f(1F,1F,1F,1F);mc.renderEngine.bindTexture(WIDGETS);drawTexturedModalRect(right-28,115,156,36,12,12);
        int first=Math.min(scroll,Math.max(0,files.length-rows()));for(int i=0;i<rows()&&first+i<files.length;i++){File file=files[first+i];int y=136+i*25,color=file.equals(selected)?0xA0707070:(i&1)==0?0x80303030:0x80101010;drawRect(18,y,right-14,y+23,color);if(file.equals(selected)){drawRect(18,y,right-14,y+1,0xFFE0E0E0);drawRect(18,y+22,right-14,y+23,0xFFE0E0E0);}GL11.glColor4f(1F,1F,1F,1F);mc.renderEngine.bindTexture(WIDGETS);drawTexturedModalRect(23,y+6,144,SchematicGuiIcons.fileIconV(file),12,12);drawString(fontRenderer,baseName(file),42,y+7,0xFFFFFF);}
        drawScrollbar(right);drawInfo(split+13);name.drawTextBox();search.drawTextBox();if(notice!=null)toast(notice,success);super.drawScreen(mx,my,tick);
    }
    private void drawInfo(int x){if(info==null){drawString(fontRenderer,"Выберите файл",x,126,0xA0A0A0);return;}int y=126;y=infoLine("Название:",x,y,0xA0A0A0);y=infoLine(info.name,x+6,y,0xFFFFFF)+5;y=infoLine("Автор схемы: "+info.author,x,y,0xA0A0A0);y=infoLine("Создана: "+info.date,x,y,0xA0A0A0);y=infoLine("Регионов: "+info.regions,x,y,0xA0A0A0);y=infoLine("Блоков/Объём: "+info.blocks+"/"+info.volume,x,y,0xA0A0A0);y=infoLine("Суммарный размер: "+info.size,x,y,0xA0A0A0);y=infoLine("Версия Litematic: "+info.version,x,y,0xA0A0A0);infoLine("Майнкрафт: "+info.minecraft,x,y,0xA0A0A0);}
    private int infoLine(String text,int x,int y,int color){int max=Math.max(40,width-x-20);String rest=text;while(rest.length()>0){String line=fontRenderer.trimStringToWidth(rest,max);if(line.length()<rest.length()){int space=line.lastIndexOf(' ');if(space>0){line=line.substring(0,space);rest=rest.substring(space+1);}else rest=rest.substring(line.length());}else rest="";drawString(fontRenderer,line,x,y,color);y+=11;}return y;}
    private void drawScrollbar(int right){if(files.length<=rows())return;int x=right-12,h=rows()*25;drawRect(x,136,x+6,136+h,0xFF555555);int thumb=Math.max(14,h*rows()/files.length),top=136+(h-thumb)*scroll/Math.max(1,files.length-rows());drawRect(x+1,top,x+5,top+thumb,0xFFE0E0E0);}
    private void toast(String text,boolean ok){int w=fontRenderer.getStringWidth(text)+32,x=(width-w)/2,y=height-86;drawRect(x,y,x+w,y+30,0xFFE0E0E0);drawRect(x+2,y+2,x+w-2,y+28,0xF0000000);drawString(fontRenderer,text,x+16,y+10,ok?0xFF55FF55:0xFFFF5555);}
    @Override protected void mouseClicked(int x,int y,int button){super.mouseClicked(x,y,button);name.mouseClicked(x,y,button);search.mouseClicked(x,y,button);if(x>=18&&x<split()-14&&y>=136&&y<136+rows()*25){int index=Math.min(scroll,Math.max(0,files.length-rows()))+(y-136)/25;if(index<files.length)select(files[index]);}}
    @Override public void handleMouseInput(){super.handleMouseInput();int wheel=Mouse.getEventDWheel();if(wheel!=0){scroll-=wheel>0?1:-1;scroll=Math.max(0,Math.min(scroll,Math.max(0,files.length-rows())));}}
    @Override public void updateScreen(){name.updateCursorCounter();search.updateCursorCounter();}
    @Override protected void keyTyped(char c,int key){if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}if(key==Keyboard.KEY_RETURN){save();return;}if(search.textboxKeyTyped(c,key)){files=findFiles(search.getText());scroll=0;select(null);return;}if(name.textboxKeyTyped(c,key))return;super.keyTyped(c,key);}
    private static String baseName(File f){String n=f.getName();int d=n.lastIndexOf('.');return d>0?n.substring(0,d):n;}
    @Override public void onGuiClosed(){Keyboard.enableRepeatEvents(false);}
    @Override public boolean doesGuiPauseGame(){return false;}
}
