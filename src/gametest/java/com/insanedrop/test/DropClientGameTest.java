package com.insanedrop.test;

import com.insanedrop.InsaneDropClient.Config;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

@SuppressWarnings("UnstableApiUsage")
public class DropClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext sp = context.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            System.out.println("MODTEST world loaded");
            sp.getServer().runCommand("tp @a ~ ~ ~ 0 50");
            sp.getServer().runCommand("summon item ^-0.8 ^ ^2.5 {Item:{id:\"minecraft:diamond_sword\",count:1},PickupDelay:32767}");
            sp.getServer().runCommand("summon item ^ ^ ^2.5 {Item:{id:\"minecraft:grass_block\",count:1},PickupDelay:32767}");
            sp.getServer().runCommand("summon item ^0.8 ^ ^2.5 {Item:{id:\"minecraft:apple\",count:1},PickupDelay:32767}");
            context.waitTicks(60);
            context.runOnClient(mc -> { Config.get().enabled = true; });
            context.waitTicks(5);
            context.takeScreenshot("insane-drop-on");
            context.runOnClient(mc -> { Config.get().enabled = false; });
            context.waitTicks(5);
            context.takeScreenshot("insane-drop-off");
            System.out.println("MODTEST screenshots taken");
        }
    }
}
