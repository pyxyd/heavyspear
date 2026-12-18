package net.minecraft.heavyspear.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 「无冷却」附魔：让带该附魔的物品取消攻击冷却。
 *
 * <p>攻击冷却由 {@code Player#getAttackStrengthScale(0.0F)} 判定：原版用它决定
 * “这次攻击能不能打出伤害”，Spear Core 也用它判断戳刺能否出手
 * （客户端 {@code SpearCooldownAttackMixin} 会取消左键，服务端
 * {@code SpearItem#canPlayerPerformStab} 会拒绝戳刺）。</p>
 *
 * <p>这里在主手物品带有 {@code heavyspear:no_cooldown} 附魔时，把该查询固定为 {@code 1.0F}，
 * 等价于“永远处于可攻击状态”，于是可以连续出手。</p>
 *
 * <p>只影响 {@code baseValue <= 0} 的“是否可攻击”查询：伤害倍率仍走 {@code (0.5F)}、
 * 挥手动画仍走 {@code (1.0F)}，都保持原版表现。</p>
 */
@Mixin(Player.class)
public class NoCooldownEnchantmentMixin {
   private static final ResourceKey<Enchantment> NO_COOLDOWN = ResourceKey.create(
      Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath("heavyspear", "no_cooldown"));

   @Inject(method = "getAttackStrengthScale", at = @At("HEAD"), cancellable = true)
   private void heavyspear$noCooldown(float baseValue, CallbackInfoReturnable<Float> cir) {
      if (baseValue > 0.0F) {
         return;
      }
      Player self = (Player)(Object)this;
      if (hasNoCooldown(self.getMainHandItem())) {
         cir.setReturnValue(1.0F);
      }
   }

   private static boolean hasNoCooldown(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      }
      for (Holder<Enchantment> holder : stack.getEnchantments().keySet()) {
         if (holder.is(NO_COOLDOWN)) {
            return true;
         }
      }
      return false;
   }
}
