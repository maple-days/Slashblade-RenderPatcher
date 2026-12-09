package com.mfn233.slashbladerenderpatcher.mixin;

import com.mfn233.slashbladerenderpatcher.BladeRenderState;
import mods.flammpfeil.slashblade.client.renderer.entity.BladeFirstPersonRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修 SlashBlade 第一人称「看着别人拿刀时，自己手上多一把」。
 *
 * <h2>症状</h2>
 * 自己拿着拔刀剑、摄像头在第一人称，只要视野里出现**另一个拿着拔刀剑的实体**
 * （女仆、别的玩家……），自己手上就会多出一把刀。视场角越大分得越开。
 *
 * <h2>成因</h2>
 * 别人的手持物同样会走 {@code BladeSpecialRender.renderByItem} →
 * {@code render()}，而 {@code render()} 里这一段只按「变换类型」分流，
 * 完全不区分「这是谁的刀」：
 *
 * <pre>
 * if (type == THIRD_PERSON_LEFT_HAND || THIRD_PERSON_RIGHT_HAND
 *         || FIRST_PERSON_LEFT_HAND || FIRST_PERSON_RIGHT_HAND || NONE) {
 *     if (BladeModel.user == null) return false;
 *     ...
 *     if (checkRenderNaked()) renderNaked();
 *     else BladeFirstPersonRender.getInstance().render();   // ← 问题在这
 *     return false;
 * }
 * </pre>
 *
 * 女仆/朋友手里的刀是 {@code THIRD_PERSON_*}，也会走到这一支，于是调用
 * {@code BladeFirstPersonRender.render()}。而它只看「摄像机是不是第一人称」：
 *
 * <pre>
 * if (!(mc.gameSettings.thirdPersonView == 0 &amp;&amp; ...)) return;
 * ...
 * GlStateManager.loadIdentity();      // 直接在当前视口空间里画
 * ...固定位移/旋转/缩放...
 * layer.doRenderLayer(mc.player, ...) // 画的是「本地玩家」的刀
 * </pre>
 *
 * 结果就是：你第一人称看着别人，他手里的刀触发了这次调用，而函数画的是**你的刀**，
 * 于是你的手上出现了第二把。别人自己那把刀不受影响 —— 它由挂在各自
 * {@code RenderLivingBase} 上的 {@code LayerSlashBlade} 绘制
 * （{@code CoreProxyClient} 里对所有 RenderLivingBase 都 addLayer）。
 *
 * <h2>补法</h2>
 * 在调用 {@code BladeFirstPersonRender.render()} 之前确认「当前渲染的确实是本地玩家」，
 * 依据是 {@code BladeModel.user}（渲染自己手上那把刀时等于 {@code mc.player}，
 * 渲染别人时是那个实体）。别人的刀照旧由各自的 layer 绘制，不会丢。
 *
 * <p>{@code remap = false}：目标是第三方 mod 的类，不在映射表里；本 jar 自己的
 * 方法引用由 Gradle 的 {@code reobfJar} 转 SRG。
 */
@Mixin(targets = "mods.flammpfeil.slashblade.client.model.BladeSpecialRender", remap = false)
public class MixinBladeSpecialRender {

    /**
     * 命中 {@code private boolean render()} 里的
     * {@code BladeFirstPersonRender.getInstance().render()} 调用。
     *
     * <p>同一方法里还有一处 {@code renderVR()}（{@code type == NONE} 的 VR 分支），
     * 这里只拦 {@code render()}，不影响 VR 路径。
     */
    @Redirect(
            method = "render()Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lmods/flammpfeil/slashblade/client/renderer/entity/BladeFirstPersonRender;render()V"),
            require = 1)
    private void slashbladeRenderPatcher$onlyForLocalPlayer(BladeFirstPersonRender firstPerson) {
        if (BladeRenderState.isRenderingLocalPlayer()) {
            firstPerson.render();
        }
    }
}
