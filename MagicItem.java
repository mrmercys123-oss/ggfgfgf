package com.godpower;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class MagicItem extends Item {
    public enum Kind { SCROLL, LIGHTNING, TELEPORT, HEAL }

    private final Kind kind;

    public MagicItem(Kind kind, Settings settings) {
        super(settings);
        this.kind = kind;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (!(user instanceof ServerPlayerEntity player)) return ActionResult.SUCCESS;
        ItemStack stack = player.getStackInHand(hand);
        switch (kind) {
            case SCROLL -> {
                if (player.getCommandTags().contains(Powers.POWER)) {
                    Powers.say(player, "Сила уже с вами");
                    return ActionResult.FAIL;
                }
                player.addCommandTag(Powers.POWER);
                Powers.say(player, "Вы получили материальную силу! R, V, B");
                world.playSound(null, player.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        SoundCategory.PLAYERS, 1f, 1f);
                stack.decrementUnlessCreative(1, player);
            }
            case LIGHTNING -> {
                Powers.lightning(player);
                player.getItemCooldownManager().set(stack, 40);
            }
            case TELEPORT -> {
                Powers.teleport(player);
                player.getItemCooldownManager().set(stack, 40);
            }
            case HEAL -> {
                player.heal(10f);
                player.getItemCooldownManager().set(stack, 200);
            }
        }
        return ActionResult.SUCCESS;
    }
}
