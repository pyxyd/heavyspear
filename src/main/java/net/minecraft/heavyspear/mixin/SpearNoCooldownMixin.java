package net.minecraft.heavyspear.mixin;

import net.minecraft.spearcore.item.SpearItem;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 取消长矛戳刺的攻击冷却。
 *
 * <p>Spear Core 用 {@code Player#getAttackStrengthScale(0.0F)} 判断“这次戳刺能不能出手”：</p>
 * <ul>
 *   <li>客户端的 {@code SpearCooldownAttackMixin} 在冷却中会直接取消左键攻击，戳刺根本发不出去；</li>
 *   <li>服务端的 {@code SpearItem#canPlayerPerformStab} 也会因此拒绝戳刺。</li>
 * </ul>
 *
 * <p>这里在主手拿着长矛（含重矛）时把该查询固定为 {@code 1.0F}，等价于“永远处于可攻击状态”，
 * 于是戳刺可以连续出手，不再需要等待攻击冷却。</p>
 *
 * <p>只影响 {@code baseValue <= 0} 的“是否可攻击”查询：伤害倍率仍走 {@code (0.5F)}、
 * 挥手动画仍走 {@code (1.0F)}，都保持原版表现；HUD 的攻击冷却图标也会随之消失，
 * 与“无冷却”的观感一致。</p>
 */
@Mixin(Player.class)
public class SpearNoCooldownMixin {
    @Inject(method = "getAttackStrengthScale", at = @At("HEAD"), cancellable = true)
    private void heavyspear$noStabCooldown(float baseValue, CallbackInfoReturnable<Float> cir) {
        if (baseValue > 0.0F) {
            return;
        }
        Player self = (Player)(Object)this;
        if (self.getMainHandItem().getItem() instanceof SpearItem) {
            cir.setReturnValue(1.0F);
        }
    }
}
