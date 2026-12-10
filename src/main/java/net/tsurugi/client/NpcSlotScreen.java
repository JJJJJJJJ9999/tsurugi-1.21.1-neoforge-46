package net.tsurugi.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.tsurugi.suit.NpcSlotMenu;

/** One-slot panel drawn on the hopper background. */
public class NpcSlotScreen extends AbstractContainerScreen<NpcSlotMenu> {
    private static final ResourceLocation TEX = ResourceLocation.withDefaultNamespace("textures/gui/container/hopper.png");

    public NpcSlotScreen(NpcSlotMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageHeight = 133;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.blit(TEX, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        // hide the hopper's other four slots, the slot we use is the middle one
        g.fill(leftPos + 43, topPos + 19, leftPos + 79, topPos + 37, 0xFFC6C6C6);
        g.fill(leftPos + 97, topPos + 19, leftPos + 133, topPos + 37, 0xFFC6C6C6);
    }
}
