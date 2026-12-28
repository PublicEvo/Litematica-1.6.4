package fi.dy.masa.litematica.legacy.client;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.ResourceLocation;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.SelectionState;

/** Two-corner region editor. The corner blocks themselves are rendered in the world. */
public final class GuiAreaSelectionEditor extends GuiScreen {
    private static final ResourceLocation WIDGETS=new ResourceLocation("litematica","textures/gui/gui_widgets.png");
    private static final int[] FIELD_X={30,30,30,206,206,206};
    private static final int[] FIELD_Y={50,76,102,50,76,102};
    private final GuiScreen parent;
    private final GuiTextField[] coordinates=new GuiTextField[6];
    private String status;
    private boolean changed;
    public GuiAreaSelectionEditor(GuiScreen parent){this.parent=parent;}

    @Override public void initGui(){
        Keyboard.enableRepeatEvents(true);fi.dy.masa.litematica.legacy.LegacyConfig.toolMode=1;fi.dy.masa.litematica.legacy.LegacyConfig.save();buttonList.clear();int x=14;
        buttonList.add(new GuiButton(4,x,168,142,20,"Очистить выделение"));
        buttonList.add(new GuiButton(5,x+154,168,142,20,"Сохранить схему"));
        buttonList.add(new GuiButton(6,width-126,height-26,116,20,"Назад"));
        buttonList.add(new GuiButton(7,x,140,132,20,"Угол 1: к игроку"));
        buttonList.add(new GuiButton(8,x+176,140,132,20,"Угол 2: к игроку"));
        SelectionState s=LegacyLitematica.selection;int[] p=values(s);
        for(int i=0;i<coordinates.length;i++){coordinates[i]=new GuiTextField(fontRenderer,FIELD_X[i],FIELD_Y[i],112,18);coordinates[i].setMaxStringLength(11);coordinates[i].setText(String.valueOf(p[i]));}
    }
    private int[] values(SelectionState s){int px=0,py=64,pz=0;if(mc.thePlayer!=null){px=(int)Math.floor(mc.thePlayer.posX);py=(int)Math.floor(mc.thePlayer.posY);pz=(int)Math.floor(mc.thePlayer.posZ);}return new int[]{s.firstSet?s.x1:px,s.firstSet?s.y1:py,s.firstSet?s.z1:pz,s.secondSet?s.x2:px,s.secondSet?s.y2:py,s.secondSet?s.z2:pz};}
    @Override protected void actionPerformed(GuiButton b){
        if(b.id==4){LegacyLitematica.selection.clear();status="Выделение очищено";initGui();return;}
        if(b.id==5){if(changed&&!applyCoordinates())return;if(!LegacyLitematica.selection.firstSet||!LegacyLitematica.selection.secondSet){status="Сначала задайте оба угла";return;}mc.displayGuiScreen(new GuiAreaSelectionSave(this));return;}
        if(b.id==6){mc.displayGuiScreen(parent);return;}
        if(b.id==7||b.id==8){if(mc.thePlayer==null)return;int px=(int)Math.floor(mc.thePlayer.posX),py=(int)Math.floor(mc.thePlayer.posY),pz=(int)Math.floor(mc.thePlayer.posZ);if(b.id==7)LegacyLitematica.selection.setFirst(px,py,pz);else LegacyLitematica.selection.setSecond(px,py,pz);initGui();return;}
    }
    private boolean applyCoordinates(){try{int[] v=new int[6];for(int i=0;i<v.length;i++)v[i]=Integer.parseInt(coordinates[i].getText().trim());LegacyLitematica.selection.setFirst(v[0],v[1],v[2]);LegacyLitematica.selection.setSecond(v[3],v[4],v[5]);changed=false;status="Координаты углов применены";return true;}catch(Exception e){status="Координаты должны быть целыми числами";return false;}}
    @Override public void drawScreen(int mx,int my,float tick){
        drawWorldBackground(0);drawString(fontRenderer,"Редактор региона (простой режим)",22,10,0xFFFFFF);
        drawString(fontRenderer,"Угол 1",14,34,0xE0E0E0);drawString(fontRenderer,"Угол 2",190,34,0xE0E0E0);
        String[] axis={"X:","Y:","Z:"};for(int i=0;i<3;i++){drawString(fontRenderer,axis[i],14,55+i*26,0xFFFFFF);drawString(fontRenderer,axis[i],190,55+i*26,0xFFFFFF);}
        if(status!=null)drawString(fontRenderer,status,14,height-45,status.startsWith("Координаты")||status.startsWith("Выделение")?0xFF55FF55:0xFFFF5555);
        for(int i=0;i<coordinates.length;i++){coordinates[i].drawTextBox();drawSpinner(FIELD_X[i]+115,FIELD_Y[i]);}super.drawScreen(mx,my,tick);
    }
    private void drawSpinner(int x,int y){GL11.glColor4f(1F,1F,1F,1F);mc.renderEngine.bindTexture(WIDGETS);drawTexturedModalRect(x+4,y,0,128,16,16);}
    @Override protected void mouseClicked(int x,int y,int button){super.mouseClicked(x,y,button);for(int i=0;i<coordinates.length;i++)coordinates[i].mouseClicked(x,y,button);}
    @Override public void handleMouseInput(){super.handleMouseInput();int wheel=Mouse.getEventDWheel();if(wheel==0)return;int x=Mouse.getEventX()*width/mc.displayWidth,y=height-Mouse.getEventY()*height/mc.displayHeight-1;for(int i=0;i<coordinates.length;i++)if(x>=FIELD_X[i]+115&&x<FIELD_X[i]+139&&y>=FIELD_Y[i]&&y<FIELD_Y[i]+18){try{int d=(wheel>0?1:-1)*(isShiftKeyDown()?10:1);coordinates[i].setText(String.valueOf(Integer.parseInt(coordinates[i].getText().trim())+d));changed=true;applyCoordinates();}catch(Exception e){status="Координаты должны быть целыми числами";}return;}}
    @Override public void updateScreen(){for(int i=0;i<coordinates.length;i++)coordinates[i].updateCursorCounter();}
    @Override protected void keyTyped(char c,int key){if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}for(int i=0;i<coordinates.length;i++)if(coordinates[i].textboxKeyTyped(c,key)){changed=true;if(key==Keyboard.KEY_RETURN)applyCoordinates();return;}super.keyTyped(c,key);}
    @Override public void onGuiClosed(){Keyboard.enableRepeatEvents(false);}
    private static String point(boolean set,int x,int y,int z){return set?x+", "+y+", "+z:"не задана";}
    @Override public boolean doesGuiPauseGame(){return false;}
}
