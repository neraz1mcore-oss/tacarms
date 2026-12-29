package com.example.tacarms;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;

public class GunItem extends Item {
    public final GunType type;

    public GunItem(GunType type) {
        super(new Item.Properties().stacksTo(1));
        this.type = type;
    }

    public int ammo(ItemStack stack) { return stack.getOrDefault(TacArms.AMMO.get(), 0); }

    public void setAmmo(ItemStack stack, int value) { stack.set(TacArms.AMMO.get(), value); }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) { return false; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal(ammo(stack) + " / " + type.mag));
    }
}
