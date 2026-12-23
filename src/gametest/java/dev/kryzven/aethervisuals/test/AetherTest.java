package dev.kryzven.aethervisuals.test;

import dev.kryzven.aethervisuals.Look;
import dev.kryzven.aethervisuals.ServerRules;
import dev.kryzven.aethervisuals.client.Config;
import dev.kryzven.aethervisuals.client.gui.ConfigScreen;
import dev.kryzven.aethervisuals.client.gui.HudEditorScreen;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

@SuppressWarnings("UnstableApiUsage")
public class AetherTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
        System.out.println("AETHERTEST ok: " + what);
    }

    private static void logicChecks() {
        try {
            Path file = Files.createTempFile("aether", ".json");
            Config c = new Config().fix();
            c.look.wingStyle = Look.WingStyle.CRYSTAL;
            c.look.customTitle = "Tester";
            c.hud.elements.get(Config.HudId.FPS).x = 0.5f;
            c.anim.reducedMotion = true;
            c.save(file);
            Config back = Config.load(file);
            check(back.look.wingStyle == Look.WingStyle.CRYSTAL && back.look.customTitle.equals("Tester")
                && back.hud.elements.get(Config.HudId.FPS).x == 0.5f && back.anim.reducedMotion, "config save and load");
            Files.writeString(file, "{not json");
            check(Config.load(file).look.wingStyle == Look.WingStyle.ANGEL, "broken config falls back to defaults");
            Files.writeString(file, "{\"look\":{\"wingSize\":99,\"wingStyle\":\"NOPE\"},\"hud\":null}");
            back = Config.load(file);
            check(back.look.wingSize == 1.8f && back.look.wingStyle == Look.WingStyle.ANGEL && back.hud.elements.size() == 6,
                "out-of-range values are repaired");
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        check(Look.fromJson("garbage[") == null, "server rejects invalid look data");
        Look evil = Look.fromJson("{\"wingSize\":1000,\"customTitle\":\"§4Ad min\\n aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\",\"titlePreset\":\"CUSTOM\",\"title\":true}");
        check(evil.wingSize == 1.8f && evil.customTitle.length() <= 24 && !evil.customTitle.contains("§"), "network data is clamped");
        new ServerRules().apply(evil);
        check(!evil.title && evil.customTitle.isEmpty(), "server blocks forbidden titles");
        check(ConfigScreen.checkFields() > 60, "every menu option exists");
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        logicChecks();
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            world.getServer().runCommand("time set 6000");
            world.getServer().runCommand("gamerule advance_time false");
            world.getServer().runCommand("item replace entity @p armor.head with minecraft:diamond_helmet");
            context.runOnClient(mc -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.player.setXRot(10);
                Config.reset();
                Look l = Config.get().look;
                l.halo = true;
                l.title = true;
            });
            context.waitTicks(60);
            context.takeScreenshot("01-angel-cape");

            look(context, l -> {
                l.wingStyle = Look.WingStyle.DEMON;
                l.capeStyle = Look.CapeStyle.ROYAL;
                l.halo = false;
                l.horns = true;
                l.aura = true;
                l.auraStyle = Look.AuraStyle.FIRE;
                l.auraColor = 0xFF8C32;
            });
            context.takeScreenshot("02-demon-fire");
            look(context, l -> {
                l.wingStyle = Look.WingStyle.DRAGON;
                l.wingColor = 0x55CC77;
                l.cape = false;
                l.horns = false;
                l.crown = true;
                l.backDeco = true;
                l.backStyle = Look.BackStyle.BLADES;
                l.auraStyle = Look.AuraStyle.ELECTRIC;
                l.auraColor = 0x66CCFF;
            });
            context.takeScreenshot("03-dragon-crown");
            look(context, l -> {
                l.wingStyle = Look.WingStyle.BUTTERFLY;
                l.wingColor = 0xFF9ED8;
                l.crown = false;
                l.backStyle = Look.BackStyle.RUNES;
                l.auraStyle = Look.AuraStyle.ICE;
            });
            context.takeScreenshot("04-butterfly");
            look(context, l -> {
                l.wingStyle = Look.WingStyle.CRYSTAL;
                l.wingGlow = true;
                l.cape = true;
                l.capeStyle = Look.CapeStyle.CRYSTAL;
                l.capeColor = 0x55DDEE;
                l.backStyle = Look.BackStyle.ORBS;
                l.auraStyle = Look.AuraStyle.VOID;
                l.auraColor = 0xAA55FF;
            });
            context.takeScreenshot("05-crystal");
            look(context, l -> {
                l.wings = false;
                l.aura = false;
                l.backDeco = false;
                l.capeStyle = Look.CapeStyle.STARS;
                l.capeColor = 0x3B3F9E;
                l.capePattern = Look.CapePattern.RUNES;
            });
            context.getInput().holdKey(options -> options.keyUp);
            context.waitTicks(30);
            context.takeScreenshot("05b-cape-walking");
            context.getInput().releaseKey(options -> options.keyUp);
            look(context, l -> l.wings = l.aura = true);

            world.getServer().runCommand("effect give @p minecraft:speed 60 1");
            world.getServer().runCommand("effect give @p minecraft:fire_resistance 60");
            world.getServer().runCommand("effect give @p minecraft:night_vision 60");
            context.waitTicks(5);
            context.takeScreenshot("06-effects-hud");

            world.getServer().runCommand("effect give @p minecraft:invisibility 60");
            context.waitTicks(10);
            context.takeScreenshot("07-invisible");
            world.getServer().runCommand("effect clear @p");

            context.runOnClient(mc -> {
                Config c = Config.get();
                c.look.wings = c.look.cape = c.look.aura = c.look.halo = c.look.crown = c.look.horns = c.look.backDeco = c.look.title = false;
                c.hud.enabled = false;
                c.sky.sunsets = c.sky.colors = c.sky.starfield = c.sky.shootingStars = c.sky.aurora = false;
                c.effects.potionRing = c.effects.speedTrail = c.effects.fireResistance = c.effects.nightVision = false;
            });
            context.waitTicks(20);
            context.takeScreenshot("08-all-off");

            context.runOnClient(mc -> {
                Config.reset();
                Config.get().sky.aurora = true;
                Config.get().anim.cameraBob = true;
                Config.get().anim.itemSway = true;
                mc.player.setXRot(-25);
            });
            world.getServer().runCommand("time set 18000");
            context.waitTicks(40);
            context.takeScreenshot("09-night-third");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            context.waitTicks(10);
            context.takeScreenshot("10-night-sky");
            context.runOnClient(mc -> {
                mc.player.setYRot(180);
                mc.player.setXRot(-25);
            });
            context.waitTicks(30);
            context.takeScreenshot("10b-aurora-north");
            world.getServer().runCommand("time set 12800");
            context.runOnClient(mc -> {
                mc.player.setXRot(-5);
                mc.player.setYRot(90);
            });
            context.waitTicks(30);
            context.takeScreenshot("11-sunset");

            world.getServer().runCommand("time set 6000");
            context.runOnClient(mc -> {
                Config.get().look.halo = true;
                Config.get().look.title = true;
            });
            for (ConfigScreen.Category category : ConfigScreen.Category.values()) {
                context.setScreen(() -> new ConfigScreen(category));
                context.waitTicks(3);
                context.takeScreenshot("menu-" + category.name().toLowerCase());
            }
            context.setScreen(() -> new HudEditorScreen(null));
            context.waitTicks(3);
            context.takeScreenshot("hud-editor");
            context.setScreen(() -> null);
            context.runOnClient(mc -> mc.options.guiScale().set(4));
            context.setScreen(() -> new ConfigScreen(ConfigScreen.Category.COSMETICS));
            context.waitTicks(3);
            context.takeScreenshot("menu-large-gui");
            context.setScreen(() -> null);

            // the real key binding opens the menu
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_V);
            context.waitForScreen(ConfigScreen.class);
            check(true, "V opens the menu");
            context.setScreen(() -> null);
            check(Files.exists(Config.file()), "config written when the menu closes");
        }
    }

    private static void look(ClientGameTestContext context, java.util.function.Consumer<Look> change) {
        context.runOnClient(mc -> change.accept(Config.get().look));
        context.waitTicks(25);
    }
}
