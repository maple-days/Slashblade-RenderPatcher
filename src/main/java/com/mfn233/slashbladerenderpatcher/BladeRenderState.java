package com.mfn233.slashbladerenderpatcher;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;

import java.lang.reflect.Field;

/**
 * 读取 SlashBlade 的渲染状态。
 *
 * <p>{@code mods.flammpfeil.slashblade.client.model.BladeModel} 里把「当前正在被渲染的
 * 刀与持有者」存在**静态字段**里：
 *
 * <pre>
 * static ItemStack targetStack;
 * static ItemSlashBlade itemBlade;
 * static EntityLivingBase user;
 * static ItemCameraTransforms.TransformType type;
 * </pre>
 *
 * 这些字段是包私有（package-private），本 mod 在另一个包，所以用反射读。
 * 反射结果缓存一次；拿不到就退回原行为（返回 true），绝不能因为读不到状态
 * 就把刀整个弄没。
 */
public final class BladeRenderState {

    private static final String BLADE_MODEL = "mods.flammpfeil.slashblade.client.model.BladeModel";
    private static final String USER_FIELD = "user";

    private static Field userField;
    private static boolean resolved;

    private BladeRenderState() {
    }

    /**
     * 当前这次渲染是不是「本地玩家自己的手」。
     *
     * <p>{@code BladeModel.user} 是最近一次 item 模型解析时传进来的持有者：
     * 渲染自己手上那把刀时它是 {@code mc.player}；渲染女仆/朋友手里的刀时它是那个实体。
     */
    public static boolean isRenderingLocalPlayer() {
        Field field = resolve();
        if (field == null) {
            // 读不到状态就保持原行为，宁可重复也不要丢刀
            return true;
        }
        try {
            EntityLivingBase user = (EntityLivingBase) field.get(null);
            return user != null && user == Minecraft.getMinecraft().player;
        } catch (Throwable t) {
            return true;
        }
    }

    private static synchronized Field resolve() {
        if (resolved) {
            return userField;
        }
        resolved = true;
        try {
            Class<?> bladeModel = Class.forName(BLADE_MODEL);
            Field field = bladeModel.getDeclaredField(USER_FIELD);
            field.setAccessible(true);
            userField = field;
            SlashbladeRenderPatcher.LOGGER.info("Resolved BladeModel.{} for the first-person guard", USER_FIELD);
        } catch (Throwable t) {
            SlashbladeRenderPatcher.LOGGER.warn(
                    "Cannot resolve {}.{} - the duplicate-blade fix falls back to vanilla behaviour",
                    BLADE_MODEL, USER_FIELD, t);
        }
        return userField;
    }
}
