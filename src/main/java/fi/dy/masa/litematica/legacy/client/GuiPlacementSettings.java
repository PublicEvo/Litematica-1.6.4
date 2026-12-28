package fi.dy.masa.litematica.legacy.client;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.Placement;

/**
 * Placement name on the left and persistent placement controls in the right-side column.
 */
public final class GuiPlacementSettings extends GuiScreen {
    private final GuiScreen parent;
    private final Placement placement;
    private GuiTextField nameField, xField, yField, zField;
    private int rightX;
    private static final int PANEL_WIDTH = 170;

    public GuiPlacementSettings(GuiScreen parent, Placement placement) { this.parent=parent; this.placement=placement; }
    @Override public void initGui() {
        // Opening or changing this panel makes this placement the active one
        // for the stick tool, exactly like the modern placement list.
        LegacyLitematica.placements.select(placement);
        this.buttonList.clear(); this.rightX = this.width - PANEL_WIDTH - 12;
        // A 16 px input is vertically centered in the adjacent 20 px button.
        this.nameField = field(12, 32, Math.max(180, this.rightX - 330), 16, placement.getDisplayName(), 64);
        this.xField = field(this.rightX + 22, 108, 104, 16, String.valueOf(placement.x), 12);
        this.yField = field(this.rightX + 22, 126, 104, 16, String.valueOf(placement.y), 12);
        this.zField = field(this.rightX + 22, 144, 104, 16, String.valueOf(placement.z), 12);
        this.xField.setEnabled(!placement.locked); this.yField.setEnabled(!placement.locked); this.zField.setEnabled(!placement.locked);

        int renameX = 18 + this.nameField.getWidth();
        buttonList.add(new GuiButton(1, renameX, 30, 130, 20, "Переименовать"));
        buttonList.add(new StateButton(2, rightX, 24, PANEL_WIDTH, "Голограмма: ", placement.enabled));
        buttonList.add(new StateButton(4, rightX, 45, PANEL_WIDTH, "Фиксация: ", placement.locked));
        buttonList.add(new StateButton(6, rightX, 66, PANEL_WIDTH, "Скрыть сущности: ", placement.ignoreEntities));

        delta(20, this.rightX + 132, 106); delta(21, this.rightX + 132, 124); delta(22, this.rightX + 132, 142);
        buttonList.add(new GuiButton(26, rightX, 164, PANEL_WIDTH, 18, "К игроку"));
        buttonList.add(new GuiButton(27, rightX, 184, PANEL_WIDTH, 18, "Поворот: " + rotationName()));
        buttonList.add(new GuiButton(28, rightX, 204, PANEL_WIDTH, 18, "Отразить: " + (placement.mirrored ? "X" : "NONE")));
        buttonList.add(new GuiButton(29, rightX, 230, PANEL_WIDTH, 18, "Сброс всех компонентов"));
        buttonList.add(new GuiButton(30, rightX, 250, PANEL_WIDTH, 18, "Список материалов"));
        buttonList.add(new GuiButton(32, rightX, this.height - 26, PANEL_WIDTH, 20, "Размещённые голограммы"));
    }
    private GuiTextField field(int x,int y,int w,int h,String value,int limit) {
        GuiTextField f=new GuiTextField(this.fontRenderer,x,y,w,h);f.setText(value);f.setMaxStringLength(limit);return f;
    }
    private void delta(int id,int x,int y){SpinnerButton b=new SpinnerButton(id,x,y);b.enabled=!placement.locked;buttonList.add(b);}
    @Override public void updateScreen(){nameField.updateCursorCounter();xField.updateCursorCounter();yField.updateCursorCounter();zField.updateCursorCounter();}

    @Override protected void actionPerformed(GuiButton b) {
        LegacyLitematica.placements.select(placement);
        applyCoordinates();
        if(b.id==1){placement.name=nameField.getText().trim();if(placement.name.length()==0)placement.name=placement.data.name;}
        if(b.id==2||b.id==4||b.id==6){
            if(b.id==2)placement.enabled=!placement.enabled;
            if(b.id==4)placement.locked=!placement.locked;
            if(b.id==6)placement.ignoreEntities=!placement.ignoreEntities;
        }
        if(b.id==26&&mc.thePlayer!=null&&!placement.locked){placement.x=(int)Math.floor(mc.thePlayer.posX);placement.y=(int)Math.floor(mc.thePlayer.posY);placement.z=(int)Math.floor(mc.thePlayer.posZ);}
        if(b.id==27)placement.rotation=(placement.rotation+1)&3;
        if(b.id==28)placement.mirrored=!placement.mirrored;
        if(b.id==29){placement.rotation=0;placement.mirrored=false;placement.locked=false;placement.ignoreEntities=false;}
        LegacyLitematica.placements.save();
        if(b.id==30){mc.displayGuiScreen(new GuiMaterialList(this,placement));return;}
        if(b.id==32){mc.displayGuiScreen(parent);return;}
        this.initGui();
    }
    private void applyCoordinates(){if(!placement.locked){placement.x=number(xField.getText(),placement.x);placement.y=number(yField.getText(),placement.y);placement.z=number(zField.getText(),placement.z);}}
    private static int number(String text,int fallback){try{return Integer.parseInt(text.trim());}catch(Exception e){return fallback;}}
    private String rotationName(){return placement.rotation==0?"NONE":(placement.rotation*90)+"°";}

    @Override public void drawScreen(int mx,int my,float tick) {
        drawWorldBackground(0);
        drawString(fontRenderer,"Litematica v0.1.0 => Управление голограммами => Настройка голограммы",22,10,0xFFFFFF);
        drawString(fontRenderer,"Привязка голограммы",rightX,92,0xFFFFFF);
        drawString(fontRenderer,"X:",rightX,111,0xFFFFFF);drawString(fontRenderer,"Y:",rightX,129,0xFFFFFF);drawString(fontRenderer,"Z:",rightX,147,0xFFFFFF);
        nameField.drawTextBox();xField.drawTextBox();yField.drawTextBox();zField.drawTextBox();
        super.drawScreen(mx,my,tick);
    }
    @Override protected void mouseClicked(int x,int y,int button){super.mouseClicked(x,y,button);nameField.mouseClicked(x,y,button);xField.mouseClicked(x,y,button);yField.mouseClicked(x,y,button);zField.mouseClicked(x,y,button);}
    @Override public void handleMouseInput() {
        super.handleMouseInput();
        int wheel=Mouse.getEventDWheel();
        if(wheel==0)return;
        int x=Mouse.getEventX()*this.width/this.mc.displayWidth;
        int y=this.height-Mouse.getEventY()*this.height/this.mc.displayHeight-1;
        if(!placement.locked&&x>=rightX+132&&x<rightX+156){
            applyCoordinates();
            int delta=(wheel>0?1:-1)*(isShiftKeyDown()?10:1);
            if(y>=106&&y<126)placement.x+=delta;
            else if(y>=124&&y<144)placement.y+=delta;
            else if(y>=142&&y<162)placement.z+=delta;
            else return;
            LegacyLitematica.placements.save();
            this.initGui();
        }
    }
    @Override protected void keyTyped(char c,int key){if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}if(key==Keyboard.KEY_RETURN){applyCoordinates();LegacyLitematica.placements.save();this.initGui();return;}if(nameField.textboxKeyTyped(c,key)||xField.textboxKeyTyped(c,key)||yField.textboxKeyTyped(c,key)||zField.textboxKeyTyped(c,key))return;super.keyTyped(c,key);}
    @Override public boolean doesGuiPauseGame(){return false;}

    private static final class StateButton extends GuiButton {
        private final String prefix;private final boolean value;
        StateButton(int id,int x,int y,int w,String prefix,boolean value){super(id,x,y,w,20,"");this.prefix=prefix;this.value=value;}
        @Override public void drawButton(net.minecraft.client.Minecraft m,int mx,int my){super.drawButton(m,mx,my);int x=xPosition+5;m.fontRenderer.drawStringWithShadow(prefix,x,yPosition+6,0xFFFFFF);m.fontRenderer.drawStringWithShadow(value?"Вкл":"Выкл",x+m.fontRenderer.getStringWidth(prefix),yPosition+6,value?0xFF55FF55:0xFFFF5555);}
    }
    private static final class SpinnerButton extends GuiButton {
        SpinnerButton(int id,int x,int y){super(id,x,y,24,16,"");}
        @Override public void drawButton(net.minecraft.client.Minecraft m,int mx,int my){
            if(!this.drawButton)return;
            // Icons.BUTTON_PLUS_MINUS_16 from the original Litematica sheet.
            GL11.glColor4f(1.0F,1.0F,1.0F,1.0F);
            m.renderEngine.bindTexture(new net.minecraft.util.ResourceLocation("litematica","textures/gui/gui_widgets.png"));
            drawTexturedModalRect(xPosition+4,yPosition,0,128,16,16);
        }
    }
}
