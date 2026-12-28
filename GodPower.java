package com.godpower;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.argument.ItemStackArgumentType;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class GodPower implements ModInitializer {
    public static final String MOD_ID = "godpower";

    @Override
    public void onInitialize() {
        ModItems.register();

        PayloadTypeRegistry.playC2S().register(ActionPayload.ID, ActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.ID,
                (payload, context) -> Powers.handle(context.player(), payload.action()));

        // сила сохраняется после смерти
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            if (oldPlayer.getCommandTags().contains(Powers.POWER)) newPlayer.addCommandTag(Powers.POWER);
            if (oldPlayer.getCommandTags().contains(Powers.FLY)) newPlayer.addCommandTag(Powers.FLY);
        });

        // полёт восстанавливается после смерти и перезахода
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                if (p.getCommandTags().contains(Powers.FLY) && !p.getAbilities().allowFlying) {
                    p.getAbilities().allowFlying = true;
                    p.sendAbilitiesUpdate();
                }
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
            dispatcher.register(CommandManager.literal("god")
                .then(CommandManager.literal("give")
                    .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(access))
                        .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 64))
                            .executes(ctx -> {
                                ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                if (!player.getCommandTags().contains(Powers.POWER)) {
                                    player.sendMessage(Text.literal("У вас нет силы. Найдите свиток."), false);
                                    return 0;
                                }
                                ItemStack stack = ItemStackArgumentType.getItemStackArgument(ctx, "item")
                                        .createStack(IntegerArgumentType.getInteger(ctx, "count"), false);
                                Powers.give(player, stack);
                                return 1;
                            }))))));
    }
}
