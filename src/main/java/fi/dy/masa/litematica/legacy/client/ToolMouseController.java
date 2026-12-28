package fi.dy.masa.litematica.legacy.client;

import org.lwjgl.input.Keyboard;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.event.ForgeSubscribe;

/** Handles stick wheel controls before Minecraft consumes the wheel input. */
public final class ToolMouseController {
    @ForgeSubscribe
    public void onMouse(MouseEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.currentScreen != null) return;

        // Litematica-style pick block: unlike vanilla pick block, ghosts do
        // not exist in the real world ray trace, so we trace the placements.
        if (event.button == 2 && event.buttonstate && GhostBlockPicker.pick(minecraft)) {
            event.setCanceled(true);
            return;
        }
        if (!PlacementToolController.isHoldingTool(minecraft)) return;

        if (event.button == 0 && event.buttonstate && PlacementToolController.handleToolLeftClick(minecraft)) {
            event.setCanceled(true);
            return;
        }
        if (event.dwheel == 0) return;

        int direction = event.dwheel > 0 ? 1 : -1;
        if (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)) {
            PlacementToolController.changeMode(direction);
            event.setCanceled(true);
        } else if (Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU)) {
            PlacementToolController.nudgeSelected(minecraft, direction);
            event.setCanceled(true);
        }
    }
}
