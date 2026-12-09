package com.mfn233.slashbladerenderpatcher;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * SlashBlade 客户端渲染修正。
 *
 * 只做一件事：修掉第一人称下"同一把刀被画两次"的问题。
 *
 * 成因见 {@link com.mfn233.slashbladerenderpatcher.mixin.MixinLayerSlashBlade} 的注释。
 * 纯客户端补丁，不注册任何物品/方块/命令，也不改玩法数值。
 */
@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION,
        dependencies = "required-after:flammpfeil.slashblade",
        acceptableRemoteVersions = "*")
public class SlashbladeRenderPatcher {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER.info("{} loaded: first-person double blade fix is active", Tags.MOD_NAME);
    }
}
