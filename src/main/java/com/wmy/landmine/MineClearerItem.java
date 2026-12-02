package com.wmy.landmine;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * 地雷清除器：右键使用，安全拆除以玩家为中心、水平八方向各一格
 * （含玩家脚下）范围内的所有地雷方块，不会引发爆炸。
 */
public class MineClearerItem extends Item {
    // 以玩家所在方块为中心的 3x3 水平区域（八个方向一格 + 中心）
    private static final BlockPos[] CLEAR_OFFSETS = {
            BlockPos.ZERO,
            new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0),
            new BlockPos(0, 0, 1), new BlockPos(0, 0, -1),
            new BlockPos(1, 0, 1), new BlockPos(1, 0, -1),
            new BlockPos(-1, 0, 1), new BlockPos(-1, 0, -1)
    };

    public MineClearerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return clearAround(context.getLevel(), context.getPlayer(), context.getHand());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return clearAround(level, player, hand);
    }

    private InteractionResult clearAround(Level level, Player player, InteractionHand hand) {
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            // 客户端不做预测，交由服务端确认后同步
            return InteractionResult.SUCCESS;
        }

        BlockPos center = player.blockPosition();
        int cleared = 0;
        for (BlockPos offset : CLEAR_OFFSETS) {
            BlockPos pos = center.offset(offset);
            if (level.getBlockState(pos).is(LandmineBlocks.LANDMINE)) {
                // 直接移除，不触发 explode()，实现"安全清除"
                level.removeBlock(pos, false);
                cleared++;
            }
        }

        if (cleared > 0) {
            level.playSound(null, center, SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 1.0F, 1.2F);
            if (!player.getAbilities().instabuild) {
                player.getItemInHand(hand).shrink(1);
            }
        }
        // 无论是否清到地雷都返回 SUCCESS，避免与放置方块等交互冲突
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
