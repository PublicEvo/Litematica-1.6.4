package fi.dy.masa.litematica.legacy.client;

import java.io.File;
import java.io.IOException;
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
import fi.dy.masa.litematica.legacy.Placement;

/** Litematica-style schematic browser with metadata preview and deferred loading. */
public final class GuiSchematicBrowser extends GuiScreen {
    private static final ResourceLocation WIDGETS = new ResourceLocation("litematica", "textures/gui/gui_widgets.png");
    private static final int ROW_H = 21;
    private final GuiScreen parent;
    private GuiTextField search;
    private File[] files = new File[0];
    private File selectedFile;
    private GuiLoadedSchematicSave.FileInfo info;
    private boolean createPlacement = true;
    private int scroll;
    private boolean draggingScrollbar;
    private int scrollbarDragOffset;
    private String status;

    public GuiSchematicBrowser(GuiScreen parent) { this.parent = parent; }
    @Override public void initGui() {
        String filter=search==null?"":search.getText();
        Keyboard.enableRepeatEvents(true);
        search=new GuiTextField(fontRenderer,18,33,Math.max(80,split()-64),18);search.setMaxStringLength(64);search.setText(filter);
        files=findFiles(filter);if(selectedFile!=null&&!contains(selectedFile))select(null);
        buttonList.clear();
        buttonList.add(new CheckButton(1,14,height-51,"Разместить голограмму",createPlacement));
        buttonList.add(new GuiButton(2,14,height-26,130,20,"Загрузить схему"));
        buttonList.add(new GuiButton(3,150,height-26,150,20,"Список материалов"));
        buttonList.add(new FooterIconButton(4,306,height-26,"Загруженные схемы",102,14));
        buttonList.add(new GuiButton(5,width-135,height-26,125,20,"Главное меню"));
    }
    private int split(){return width*3/4;}
    private File[] findFiles(String filter){File[] raw=LegacyLitematica.schematicDirectory.listFiles();if(raw==null)return new File[0];filter=filter.toLowerCase();int count=0;for(int i=0;i<raw.length;i++)if(valid(raw[i])&&raw[i].getName().toLowerCase().contains(filter))count++;File[] out=new File[count];int p=0;for(int i=0;i<raw.length;i++)if(valid(raw[i])&&raw[i].getName().toLowerCase().contains(filter))out[p++]=raw[i];Arrays.sort(out,new Comparator<File>(){public int compare(File a,File b){return a.getName().compareToIgnoreCase(b.getName());}});return out;}
    private static boolean valid(File file){String n=file.getName().toLowerCase();return file.isFile()&&(n.endsWith(".litematic")||n.endsWith(".schem")||n.endsWith(".schematic")||n.endsWith(".nbt"));}
    private boolean contains(File file){for(int i=0;i<files.length;i++)if(files[i].equals(file))return true;return false;}
    private int rows(){return Math.max(1,(height-123)/ROW_H);}
    private void select(File file){selectedFile=file;info=file==null?null:GuiLoadedSchematicSave.FileInfo.read(file);}
    @Override protected void actionPerformed(GuiButton button){
        if(button.id==1){createPlacement=!createPlacement;initGui();return;}
        if(button.id==2){loadSelected();return;}
        if(button.id==3){Placement placement=placementFor(selectedFile);if(placement!=null){mc.displayGuiScreen(new GuiMaterialList(this,placement));return;}status="Сначала загрузите схему";return;}
        if(button.id==4){mc.displayGuiScreen(new GuiLoadedSchematics(parent));return;}
        if(button.id==5){mc.displayGuiScreen(parent==null?new GuiMainMenuLegacy():parent);return;}
    }
    private Placement placementFor(File file){if(file==null)return null;for(Placement p:LegacyLitematica.placements.getPlacements())if(p.file.equals(file))return p;return null;}
    private void loadSelected(){
        if(selectedFile==null){status="Выберите схему из списка";return;}
        try{Placement existing=placementFor(selectedFile);if(existing==null){existing=LegacyLitematica.placements.add(selectedFile);if(mc.thePlayer!=null){existing.x=(int)Math.floor(mc.thePlayer.posX);existing.y=(int)Math.floor(mc.thePlayer.posY);existing.z=(int)Math.floor(mc.thePlayer.posZ);LegacyLitematica.placements.save();}}if(createPlacement){mc.displayGuiScreen(new GuiPlacementList(parent));}else status="Схема загружена: "+baseName(selectedFile);}catch(IOException e){status="Не удалось загрузить: "+e.getMessage();}
    }
    @Override public void drawScreen(int mouseX,int mouseY,float tick){
        drawWorldBackground(0);drawString(fontRenderer,"Litematica v0.1.0 => Загрузить схему",22,10,0xFFFFFF);
        int split=split(), listRight=split-8;drawRect(12,29,listRight,height-63,0x90000000);drawRect(split+4,29,width-12,height-63,0xD0000000);
        GL11.glColor4f(1F,1F,1F,1F);mc.renderEngine.bindTexture(WIDGETS);drawTexturedModalRect(listRight-28,36,156,36,12,12);
        int first=Math.min(scroll,Math.max(0,files.length-rows()));for(int i=0;i<rows()&&first+i<files.length;i++){File file=files[first+i];int y=60+i*ROW_H;int color=file.equals(selectedFile)?0xB0707070:(i&1)==0?0x80303030:0x80101010;drawRect(18,y,listRight-14,y+ROW_H-2,color);if(file.equals(selectedFile)){drawRect(18,y,listRight-14,y+1,0xFFE0E0E0);drawRect(18,y+ROW_H-3,listRight-14,y+ROW_H-2,0xFFE0E0E0);}GL11.glColor4f(1F,1F,1F,1F);mc.renderEngine.bindTexture(WIDGETS);drawTexturedModalRect(23,y+4,144,SchematicGuiIcons.fileIconV(file),12,12);drawString(fontRenderer,baseName(file),42,y+5,0xFFFFFF);}
        drawScrollbar(listRight);drawInfo(split+13);if(status!=null)drawString(fontRenderer,status,14,height-72,status.startsWith("Схема")?0xFF55FF55:0xFFFF5555);search.drawTextBox();super.drawScreen(mouseX,mouseY,tick);
    }
    private void drawInfo(int x){GuiLoadedSchematicSave.FileInfo v=info;if(v==null){drawString(fontRenderer,"Выберите схему",x,45,0xA0A0A0);return;}int y=45;y=infoLine("Название:",x,y,0xA0A0A0);y=infoLine(v.name,x+6,y,0xFFFFFF)+5;y=infoLine("Автор схемы: "+v.author,x,y,0xA0A0A0);y=infoLine("Создана: "+v.date,x,y,0xA0A0A0);y=infoLine("Регионов: "+v.regions,x,y,0xA0A0A0);y=infoLine("Блоков/Объём: "+v.blocks+"/"+v.volume,x,y,0xA0A0A0);y=infoLine("Суммарный размер: "+v.size,x,y,0xA0A0A0);y=infoLine("Версия Litematic: "+v.version,x,y,0xA0A0A0);infoLine("Майнкрафт: "+v.minecraft,x,y,0xA0A0A0);}
    private int infoLine(String text,int x,int y,int color){int max=Math.max(40,width-x-20);String rest=text;while(rest.length()>0){String line=fontRenderer.trimStringToWidth(rest,max);if(line.length()<rest.length()){int space=line.lastIndexOf(' ');if(space>0){line=line.substring(0,space);rest=rest.substring(space+1);}else rest=rest.substring(line.length());}else rest="";drawString(fontRenderer,line,x,y,color);y+=11;}return y;}
    private void drawScrollbar(int right){if(files.length<=rows())return;int x=right-12,h=rows()*ROW_H;drawRect(x,60,x+6,60+h,0xFF555555);int thumb=scrollbarThumb(h),top=scrollbarTop(h,thumb);drawRect(x+1,top,x+5,top+thumb,0xFFE0E0E0);}
    private int scrollbarThumb(int h){return Math.max(14,h*rows()/files.length);}
    private int scrollbarTop(int h,int thumb){return 60+(h-thumb)*scroll/Math.max(1,files.length-rows());}
    private void setScrollFromThumb(int top){int h=rows()*ROW_H,thumb=scrollbarThumb(h),range=Math.max(1,h-thumb);scroll=Math.max(0,Math.min(Math.round((top-60)*(float)Math.max(0,files.length-rows())/range),Math.max(0,files.length-rows())));}
    @Override protected void mouseClicked(int x,int y,int button){super.mouseClicked(x,y,button);search.mouseClicked(x,y,button);int right=split()-8,h=rows()*ROW_H;if(button==0&&files.length>rows()&&x>=right-14&&x<right-4&&y>=60&&y<60+h){int thumb=scrollbarThumb(h),top=scrollbarTop(h,thumb);if(y>=top&&y<top+thumb){draggingScrollbar=true;scrollbarDragOffset=y-top;}else{setScrollFromThumb(y-thumb/2);}return;}if(x>=18&&x<split()-14&&y>=60&&y<60+rows()*ROW_H){int index=Math.min(scroll,Math.max(0,files.length-rows()))+(y-60)/ROW_H;if(index<files.length)select(files[index]);}}
    @Override protected void mouseMovedOrUp(int x,int y,int button){if(draggingScrollbar){if(button==0)draggingScrollbar=false;else if(button==-1)setScrollFromThumb(y-scrollbarDragOffset);}super.mouseMovedOrUp(x,y,button);}
    @Override public void handleMouseInput(){super.handleMouseInput();int wheel=Mouse.getEventDWheel();if(wheel!=0){scroll-=wheel>0?1:-1;scroll=Math.max(0,Math.min(scroll,Math.max(0,files.length-rows())));}}
    @Override public void updateScreen(){search.updateCursorCounter();}
    @Override public void onGuiClosed(){Keyboard.enableRepeatEvents(false);}
    @Override protected void keyTyped(char c,int key){if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}if(key==Keyboard.KEY_RETURN){loadSelected();return;}if(search.textboxKeyTyped(c,key)){files=findFiles(search.getText());scroll=0;select(null);return;}super.keyTyped(c,key);}
    private static String baseName(File f){String n=f.getName();int d=n.lastIndexOf('.');return d>0?n.substring(0,d):n;}
    @Override public boolean doesGuiPauseGame(){return false;}
    private static final class CheckButton extends GuiButton {private final String label;private final boolean checked;CheckButton(int id,int x,int y,String label,boolean checked){super(id,x,y,0,18,"");this.label=label;this.checked=checked;this.width=net.minecraft.client.Minecraft.getMinecraft().fontRenderer.getStringWidth(label)+20;}@Override public void drawButton(net.minecraft.client.Minecraft m,int mx,int my){if(!drawButton)return;GuiScreen.drawRect(xPosition,yPosition,xPosition+15,yPosition+15,0xFFE0E0E0);GuiScreen.drawRect(xPosition+2,yPosition+2,xPosition+13,yPosition+13,0xFF202020);if(checked)m.fontRenderer.drawStringWithShadow("x",xPosition+4,yPosition+3,0xFF55FF55);m.fontRenderer.drawStringWithShadow(label,xPosition+20,yPosition+3,0xFFFFFF);}}
    private static final class FooterIconButton extends GuiButton {private final String label;private final int u,v;FooterIconButton(int id,int x,int y,String label,int u,int v){super(id,x,y,0,20,"");this.label=label;this.u=u;this.v=v;this.width=net.minecraft.client.Minecraft.getMinecraft().fontRenderer.getStringWidth(label)+30;}@Override public void drawButton(net.minecraft.client.Minecraft m,int mx,int my){super.drawButton(m,mx,my);if(!drawButton)return;GL11.glColor4f(1F,1F,1F,1F);m.renderEngine.bindTexture(WIDGETS);drawTexturedModalRect(xPosition+7,yPosition+3,u+14,v,14,14);m.fontRenderer.drawStringWithShadow(label,xPosition+27,yPosition+6,0xFFFFFF);}}
}
