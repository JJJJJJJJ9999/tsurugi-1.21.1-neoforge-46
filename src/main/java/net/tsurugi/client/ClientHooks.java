package net.tsurugi.client;

import net.minecraft.client.Minecraft;

/** Entry points the common code calls on the client only. */
public final class ClientHooks {
    private ClientHooks() {}

    public static void openSchematic() {
        Minecraft.getInstance().setScreen(new SchematicScreen());
    }
}
