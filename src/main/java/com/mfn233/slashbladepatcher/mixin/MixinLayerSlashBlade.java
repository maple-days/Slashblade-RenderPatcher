package com.mfn233.slashbladepatcher.mixin;

import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修 SlashBlade 第一人称「一把刀被画两次」。
 *
 * <h2>症状</h2>
 * 副手为空、主手拿刀时，放居合 / 突刺这一类连段，画面里会出现两把同样的刀，
 * 角度略有差异；FOV 越大分得越开，默认 FOV 下几乎重叠成一把。
 *
 * <h2>成因（SlashBlade 1.12.2 r33，{@code LayerSlashBlade.render}）</h2>
 * <pre>
 * int handsLoop = 1;
 * if (combo.mainHandCombo != null) {
 *     handsLoop = 2;                       // ← 只看 mainHandCombo
 *     if (!offhand.isEmpty() &amp;&amp; offhand.getItem() instanceof ItemSlashBlade)
 *         doOffhandRender = true;          // ← 副手条件只决定第 0 轮画谁
 * }
 * for (int handsLoopIdx = 0; handsLoopIdx &lt; handsLoop; handsLoopIdx++) {
 *     if (doOffhandRender &amp;&amp; handsLoopIdx == 0) { ...副手... }
 *     else if (handsLoopIdx == 1) { ...主手 mainHandCombo / progress = 1... }
 * }
 * </pre>
 * 副手没有刀时 {@code doOffhandRender} 是 false，但 {@code handsLoop} 仍然是 2：
 * 第 0 轮两个分支都不进，用当前姿态画一次；第 1 轮用 {@code mainHandCombo} 再画一次。
 * 于是同一把刀在同一帧里被画了两遍。
 *
 * <h2>对应字节码（r33）</h2>
 * <pre>
 * 774: iconst_1 / istore 28      handsLoop = 1
 * 777: aload 17
 * 779: getfield mainHandCombo    ← 本补丁改的就是这一处
 * 782: ifnull 810
 * 785: iconst_2 / istore 28      handsLoop = 2
 * </pre>
 * 在「副手没有刀」时让 779 处读到 null，782 直接跳走，{@code handsLoop} 停在 1，
 * 循环只跑一轮。
 *
 * <h2>触发范围</h2>
 * 只有 {@code mainHandCombo} 非空的四个连段会中招：Force1、Force2、Force6、Stinger。
 * 平时挥砍不受影响，这与「只有特定条件才复现」一致。
 *
 * <h2>副作用</h2>
 * 副手确实拿着刀时读取返回原值，双刀连段的行为完全不变。
 * 本补丁只动第一人称那一次渲染，不影响第三人称、物品栏图标与掉落物渲染。
 *
 * <h2>为什么 {@code remap = false}</h2>
 * 目标是第三方 mod 的类，不在 MCP/SRG 映射表里，注解处理器无法为它生成映射，
 * 用默认的 remap 会直接编译失败。本 jar 自身的方法/字段引用（{@code getMinecraft}、
 * {@code getHeldItem} 等）由 Gradle 的 {@code reobfJar} 在打包时做 MCP→SRG 转换，
 * 不依赖 Mixin 的运行时重映射，所以关掉 remap 是正确的。目标类名与
 * {@code mainHandCombo} 都是 mod 自己的名字，本来也不需要映射。
 */
@Mixin(targets = "mods.flammpfeil.slashblade.client.renderer.entity.layers.LayerSlashBlade", remap = false)
public class MixinLayerSlashBlade {

    /**
     * 把 {@code combo.mainHandCombo} 的读取重定向：副手没有刀时返回 null，
     * 让 {@code handsLoop} 保持 1，避免同一把刀被第二遍绘制。
     *
     * <p>用 {@code ordinal = 1} 只命中 <em>第三个</em> 读取前的那个分支判断点。
     * 该方法里 {@code mainHandCombo} 一共被读三处（副手 renderBack 的参数、
     * handsLoop 判断、循环内取 mainHandCombo），按字节码顺序：
     * 0 = renderBack 参数，1 = handsLoop 判断，2 = 循环内赋值。
     */
    @Redirect(
            method = "render(Lnet/minecraft/entity/EntityLivingBase;F)V",
            at = @At(
                    value = "FIELD",
                    target = "Lmods/flammpfeil/slashblade/item/ItemSlashBlade$ComboSequence;mainHandCombo:Lmods/flammpfeil/slashblade/item/ItemSlashBlade$ComboSequence;",
                    opcode = Opcodes.GETFIELD,
                    ordinal = 1),
            require = 1)
    private ItemSlashBlade.ComboSequence slashbladePatcher$skipSecondPass(ItemSlashBlade.ComboSequence combo) {
        return hasOffhandBlade() ? combo.mainHandCombo : null;
    }

    private static boolean hasOffhandBlade() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) {
            return false;
        }
        ItemStack offhand = mc.player.getHeldItem(EnumHand.OFF_HAND);
        return !offhand.isEmpty() && offhand.getItem() instanceof ItemSlashBlade;
    }
}
