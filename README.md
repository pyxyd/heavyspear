# HeavySpear+（pyxyd fork）

Fork of [lyingice/heavyspear](https://github.com/lyingice/heavyspear)，在 **Minecraft 1.21.1 / NeoForge** 上做了本地玩法与 HUD 增强。

## 改动概览

- **突进支持 Y 轴**：「突进」附魔触发时按视线方向推进，不再只有水平分量。
- **滑翔突进**：滑翔中也能触发突进；滑翔时由本模组补上水平/竖直推进和消耗。
- **按仰角衰减速度**：3 级时速度为 `1.95 - 仰角 / 150`（平视 1.95，垂直 1.35），其他等级按等级等比缩放。
- **向上戳刺耐久倍率**：`max(1, floor(仰角 / 25))` 倍，作用于这次攻击原本消耗的耐久。
- **向下保持原本突进**：向下戳刺只推水平（Y=0），不做仰角减速/向上耐久倍率。
- **「无冷却」附魔**：新增数据驱动附魔 `heavyspear:no_cooldown`，可附在任意带攻击冷却的物品上（剑/斧/镐/锹/锄/重锤/三叉戟/所有长矛），带上后该物品不再有攻击冷却，可以连续攻击。
- **鞘翅加速 HUD**：滑翔中检测速度增量（突进/烟花/其它飞行模组），右上角显示倒计时；`Right Shift` 拖动调整位置，`Right Shift + Right Ctrl` 重置到右上角。
- **中英文本地化**：`assets/heavyspear/lang/zh_cn.json` / `en_us.json`。

## 构建

仓库保留上游 Gradle / MCreator 工程结构，依赖 `libs/` 下的 jar：

```bash
./gradlew build
```

- Java 21
- NeoForge 21.1.217
- 编译期依赖 `libs/spearcore-*.jar`（Spear Core）

## HUD 配置

首次运行会生成 `config/heavyspear-hud.properties`：

```properties
enabled=true
showSpeed=false
offsetX=4
offsetY=4
windowTicks=40
accelThreshold=0.5
```

- `offsetX` / `offsetY`：距屏幕右/上边缘的 GUI 像素；拖动 HUD 会自动写入。
- `windowTicks`：检测到加速后的显示窗口（40 = 2 秒）。
- `accelThreshold`：每 tick 速度增量阈值；越低越灵敏。

## 「无冷却」附魔

### 附魔定义（纯数据驱动，和 Spear Core 的「突进」一样）

`src/main/resources/data/heavyspear/enchantment/no_cooldown.json`：

```json
{
  "description": { "translate": "enchantment.heavyspear.no_cooldown" },
  "supported_items": "#heavyspear:no_cooldown",
  "primary_items": "#heavyspear:no_cooldown",
  "weight": 8,
  "max_level": 1,
  "max_cost": { "base": 30, "per_level_above_first": 50 },
  "min_cost": { "base": 10, "per_level_above_first": 50 },
  "anvil_cost": 2,
  "slots": [ "any" ],
  "exclusive_set": []
}
```

可附魔的物品由 `src/main/resources/data/heavyspear/tags/item/no_cooldown.json` 决定：

```json
{
  "replace": false,
  "values": [
    "#minecraft:enchantable/weapon",
    "#minecraft:enchantable/mining",
    "#minecraft:enchantable/trident",
    "#spearcore:spear"
  ]
}
```

即：剑、斧、重锤、镐、锹、锄、三叉戟，以及 Spear Core 的全部长矛和重矛。
想扩展到别的物品，往这个标签里加即可。

### 生效逻辑

`src/main/java/net/minecraft/heavyspear/mixin/NoCooldownEnchantmentMixin.java`：

```java
@Mixin(Player.class)
public class NoCooldownEnchantmentMixin {
    @Inject(method = "getAttackStrengthScale", at = @At("HEAD"), cancellable = true)
    private void heavyspear$noCooldown(float baseValue, CallbackInfoReturnable<Float> cir) {
        if (baseValue > 0.0F) {
            return;   // 只改“是否可攻击”的查询
        }
        Player self = (Player)(Object)this;
        if (hasNoCooldown(self.getMainHandItem())) {
            cir.setReturnValue(1.0F);
        }
    }
}
```

攻击冷却由 `Player#getAttackStrengthScale(0.0F)` 判定，Spear Core 的戳刺也用它
（客户端 `SpearCooldownAttackMixin` 在冷却中取消左键，服务端 `canPlayerPerformStab` 拒绝戳刺）。
主手物品带「无冷却」时把该查询固定为 `1.0F`，即可连续出手。

只影响 `baseValue <= 0` 的查询：伤害倍率（`0.5F`）和挥手动画（`1.0F`）保持原版表现。
每个目标仍有 Spear Core 自带的接触冷却（`getContactCooldownTicks()`），本 fork 没有改这一项。
本附魔只处理**攻击冷却**；弓/弩这类物品自身的使用冷却（`ItemCooldowns`）是另一套机制，没有改动。

想彻底关闭这个附魔：删掉 `heavyspear.mixins.json` 里的 `NoCooldownEnchantmentMixin` 一行即可。

## 说明

- 本 fork 的 `HeavySpearItem.java` 基于上游源码修改，已在 Spear Core 2.0.4 与 3.2.1 下编译验证。
- HUD 为客户端功能；服务端与客户端需安装同一 jar。
