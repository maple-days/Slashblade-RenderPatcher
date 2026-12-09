package com.mfn233.slashbladerenderpatcher;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import zone.rong.mixinbooter.ILateMixinLoader;

import java.util.Collections;
import java.util.List;

/**
 * 向 Cleanroom 自带的 mixinbooter 注册本 mod 的 mixin 配置。
 *
 * <h2>为什么需要这个类</h2>
 * 在 Cleanroom 上，清单里的 {@code MixinConfigs} 属性**不会**被读取
 * （未进游戏的日志里，168 个 mixin 配置都是通过 mixinbooter 的 early/late loader
 * 或 coremod 注册的，没有一个来自清单属性）。包里 {@code slashblade_addon} 的做法是：
 *
 * <pre>
 * public class MixinInit implements zone.rong.mixinbooter.ILateMixinLoader {
 *     public List&lt;String&gt; getMixinConfigs() { ... }
 * }
 * </pre>
 *
 * 与它一致地实现 {@link ILateMixinLoader}，由 mixinbooter 在 mod 加载阶段发现并调用，
 * 日志里会出现 {@code Loading late loader [...] for its mixins} 与
 * {@code Adding [mixins.slashbladerenderpatcher.json] mixin configuration}。
 *
 * <h2>为什么用 late 而不是 early</h2>
 * 目标 {@code LayerSlashBlade} 是第三方 mod 的类，不属于原版/mixin 早期需要变换的类；
 * late loader 在 mod 容器就绪、类即将被加载前注册即可，且不需要 coremod。
 */
public class SlashbladeRenderPatcherMixinLoader implements ILateMixinLoader {

    private static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    /** 与 build.gradle 的 mixin_configs、以及 resources 下的文件名保持一致 */
    private static final String MIXIN_CONFIG = "mixins.slashbladerenderpatcher.json";

    @Override
    public List<String> getMixinConfigs() {
        LOGGER.info("{} registering mixin config {}", Tags.MOD_NAME, MIXIN_CONFIG);
        return Collections.singletonList(MIXIN_CONFIG);
    }
}
