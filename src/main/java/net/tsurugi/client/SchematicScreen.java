package net.tsurugi.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import net.tsurugi.net.Packets;

/** The schematic's control panel: pick what the Tsurugi favours. */
public class SchematicScreen extends Screen {
    private static final String[] KEYS = {"speed", "strength", "defense"};

    public SchematicScreen() {
        super(Component.translatable("gui.tsurugi.schematic.title"));
    }

    @Override
    protected void init() {
        int w = 220;
        int x = (width - w) / 2;
        int y = height / 2 - 40;
        for (int i = 0; i < KEYS.length; i++) {
            final int n = i + 1;
            addRenderableWidget(Button.builder(Component.translatable("gui.tsurugi.schematic." + KEYS[i]), b -> {
                PacketDistributor.sendToServer(new Packets.SetStat(n));
                onClose();
            }).bounds(x, y + i * 26, w, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("stat.tsurugi.none"), b -> {
            int n = 0;
            PacketDistributor.sendToServer(new Packets.SetStat(n));
            onClose();
        }).bounds(x, y + 3 * 26, w, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        g.drawCenteredString(font, title, width / 2, height / 2 - 62, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
