package com.megumihand;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Megumi's Hand.
 * Right-click: cast the selected move. Shift + right-click: switch to the next move.
 */
public class MegumiHandItem extends Item {
    private static final String TAG_MOVE = "Move";
    private static final String TAG_COOLDOWN_PREFIX = "cd_";

    public MegumiHandItem(Properties properties) {
        super(properties);
    }

    public static Move getSelected(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        int index = tag == null ? 0 : tag.getInt(TAG_MOVE);
        return Move.byIndex(index);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        ServerLevel serverLevel = (ServerLevel) level;

        Move selected = getSelected(stack);

        // Shift + right-click: switch move
        if (serverPlayer.isShiftKeyDown()) {
            Move next = selected.next();
            stack.getOrCreateTag().putInt(TAG_MOVE, next.ordinal());
            serverLevel.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                    SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.6F, 1.5F);
            serverPlayer.displayClientMessage(
                    Component.translatable("message." + MegumiHandMod.MODID + ".selected", next.displayName())
                            .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return InteractionResultHolder.success(stack);
        }

        // Per-move cooldown, stored on the stack
        CompoundTag tag = stack.getOrCreateTag();
        String cdKey = TAG_COOLDOWN_PREFIX + selected.id();
        long now = serverLevel.getGameTime();
        long readyAt = tag.getLong(cdKey);
        if (readyAt > now + selected.cooldownTicks()) {
            readyAt = 0L; // stale value (e.g. stack from another world)
        }
        if (now < readyAt) {
            int seconds = (int) Math.ceil((readyAt - now) / 20.0D);
            serverPlayer.displayClientMessage(
                    Component.translatable("message." + MegumiHandMod.MODID + ".cooldown",
                            selected.displayName(), seconds).withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }

        boolean cast = Moves.cast(selected, serverPlayer, serverLevel);
        if (!cast) {
            return InteractionResultHolder.fail(stack);
        }

        // Inside the domain the technique is amplified: cooldowns are much shorter.
        boolean inDomain = serverPlayer.getPersistentData().getLong(Moves.DOMAIN_KEY) > now
                && selected != Move.CHIMERA_SHADOW_GARDEN;
        int cooldown = inDomain ? Math.max(20, selected.cooldownTicks() * 2 / 5) : selected.cooldownTicks();
        tag.putLong(cdKey, now + cooldown);
        serverPlayer.getCooldowns().addCooldown(this, 6);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip." + MegumiHandMod.MODID + ".description")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip." + MegumiHandMod.MODID + ".use")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip." + MegumiHandMod.MODID + ".cycle")
                .withStyle(ChatFormatting.GRAY));
        Move selected = getSelected(stack);
        for (Move move : Move.values()) {
            boolean isSelected = move == selected;
            tooltip.add(Component.literal(isSelected ? "> " : "   ")
                    .append(move.displayName())
                    .withStyle(isSelected ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY));
        }
    }
}
