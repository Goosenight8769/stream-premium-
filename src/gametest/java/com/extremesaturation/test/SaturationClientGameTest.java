package com.extremesaturation.test;

import com.extremesaturation.ExtremeSaturationClient;
import com.extremesaturation.ExtremeSaturationClient.Config;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

@SuppressWarnings("UnstableApiUsage")
public class SaturationClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            singleplayer.getConnection().waitForChunksRender();

            context.runOnClient(mc -> { Config.get().enabled = false; });
            context.waitTicks(5);
            context.takeScreenshot("1-off");

            for (int pct : new int[]{180, 300}) {
                final int p = pct;
                context.runOnClient(mc -> { Config.get().enabled = true; Config.get().percent = p; });
                context.waitTicks(10);
                String applied = context.computeOnClient(mc -> mc.gameRenderer.getAppliedPostEffects().toString());
                System.out.println("EXTREMESAT CHECK " + p + "% wanted=" + ExtremeSaturationClient.currentEffect() + " applied=" + applied);
                context.takeScreenshot("2-saturation-" + p);
            }
        }
    }
}
