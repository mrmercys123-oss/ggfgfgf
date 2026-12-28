package com.godpower;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Powers {
    public static final String POWER = "godpower";
    public static final String FLY = "godpower_fly";
    private static final double RANGE = 64;
    private static final String[] NAMES = {
        "Исчезновение", "Создать блок", "Стереть область 5x5x5", "Копия предмета",
        "Молния", "Взрыв", "Телепорт", "Исцеление", "Защита бога", "Полёт",
        "День / ночь", "Погода"
    };
    private static final Map<UUID, Integer> SELECTED = new HashMap<>();

    /** action: 0 = R, 1 = V, 2 = Shift+V, 3 = B */
    public static void handle(ServerPlayerEntity player, int action) {
        if (player.isSpectator() || !player.isAlive()) return;
        if (!player.getCommandTags().contains(POWER)) {
            say(player, "У вас нет силы. Найдите свиток в магическом храме.");
            return;
        }
        int current = SELECTED.getOrDefault(player.getUuid(), 0);
        switch (action) {
            case 0 -> use(player, current);
            case 1, 2 -> {
                current = Math.floorMod(current + (action == 1 ? 1 : -1), NAMES.length);
                SELECTED.put(player.getUuid(), current);
                say(player, "Способность: " + NAMES[current]);
            }
            case 3 -> vanish(player);
            default -> { }
        }
    }

    private static void use(ServerPlayerEntity player, int power) {
        ServerWorld world = player.getServerWorld();
        switch (power) {
            case 0 -> vanish(player);
            case 1 -> createBlock(player);
            case 2 -> eraseArea(player);
            case 3 -> {
                ItemStack held = player.getOffHandStack();
                if (held.isEmpty()) say(player, "Положите предмет в левую руку");
                else give(player, held.copy());
            }
            case 4 -> lightning(player);
            case 5 -> {
                Vec3d pos = target(player).getPos();
                world.createExplosion(player, pos.x, pos.y, pos.z, 4.0f, World.ExplosionSourceType.TNT);
            }
            case 6 -> teleport(player);
            case 7 -> {
                player.setHealth(player.getMaxHealth());
                player.getHungerManager().setFoodLevel(20);
                player.getHungerManager().setSaturationLevel(10f);
                player.setFireTicks(0);
                say(player, "Вы исцелены");
            }
            case 8 -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 1200, 4));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 1200, 0));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 1200, 3));
                say(player, "Защита бога на 60 секунд");
            }
            case 9 -> toggleFlight(player);
            case 10 -> {
                long time = world.getTimeOfDay();
                long dayStart = time - time % 24000;
                world.setTimeOfDay(time % 24000 < 12000 ? dayStart + 13000 : dayStart + 25000);
            }
            case 11 -> {
                if (world.isRaining()) world.setWeather(12000, 0, false, false);
                else world.setWeather(0, 12000, true, true);
            }
            default -> { }
        }
    }

    /** Блок или существо, на которое смотрит игрок. */
    public static HitResult target(PlayerEntity player) {
        Vec3d start = player.getCameraPosVec(1.0f);
        Vec3d end = start.add(player.getRotationVec(1.0f).multiply(RANGE));
        BlockHitResult block = player.getWorld().raycast(new RaycastContext(
                start, end, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getPos();
        EntityHitResult entity = ProjectileUtil.raycast(player, start, end, new Box(start, end).expand(1.0),
                e -> !e.isSpectator() && e.canHit(), start.squaredDistanceTo(end));
        return entity != null ? entity : block;
    }

    private static boolean erase(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || state.getHardness(world, pos) < 0) return false; // бедрок не трогаем
        return world.removeBlock(pos, false);
    }

    private static void vanish(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        HitResult hit = target(player);
        if (hit instanceof EntityHitResult entityHit) {
            Entity entity = entityHit.getEntity();
            if (entity instanceof PlayerEntity) return;
            effect(world, entity.getPos().add(0, entity.getHeight() / 2, 0));
            entity.discard();
        } else if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            if (erase(world, blockHit.getBlockPos())) effect(world, Vec3d.ofCenter(blockHit.getBlockPos()));
        }
    }

    private static void eraseArea(ServerPlayerEntity player) {
        HitResult hit = target(player);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos c = blockHit.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(c.add(-2, -2, -2), c.add(2, 2, 2))) {
            erase(player.getServerWorld(), pos);
        }
        effect(player.getServerWorld(), Vec3d.ofCenter(c));
    }

    private static void createBlock(ServerPlayerEntity player) {
        HitResult hit = target(player);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) return;
        ServerWorld world = player.getServerWorld();
        BlockPos pos = blockHit.getBlockPos().offset(blockHit.getSide());
        if (!world.getBlockState(pos).isReplaceable()) return;
        BlockState state = player.getOffHandStack().getItem() instanceof BlockItem item
                ? item.getBlock().getDefaultState() : Blocks.STONE.getDefaultState();
        world.setBlockState(pos, state);
        effect(world, Vec3d.ofCenter(pos));
    }

    public static void lightning(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
        if (bolt == null) return;
        bolt.refreshPositionAfterTeleport(target(player).getPos());
        world.spawnEntity(bolt);
    }

    public static void teleport(ServerPlayerEntity player) {
        HitResult hit = target(player);
        if (hit.getType() == HitResult.Type.MISS) return;
        Vec3d pos = hit.getPos();
        if (hit instanceof BlockHitResult blockHit) {
            pos = Vec3d.ofBottomCenter(blockHit.getBlockPos().offset(blockHit.getSide()));
        }
        player.requestTeleport(pos.x, pos.y, pos.z);
        player.fallDistance = 0;
        effect(player.getServerWorld(), pos);
    }

    private static void toggleFlight(ServerPlayerEntity player) {
        if (player.getCommandTags().contains(FLY)) {
            player.removeCommandTag(FLY);
            if (!player.isCreative()) {
                player.getAbilities().allowFlying = false;
                player.getAbilities().flying = false;
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 200, 0));
            }
            say(player, "Полёт выключен");
        } else {
            player.addCommandTag(FLY);
            player.getAbilities().allowFlying = true;
            say(player, "Полёт включён: двойной пробел");
        }
        player.sendAbilitiesUpdate();
    }

    public static void give(ServerPlayerEntity player, ItemStack stack) {
        player.giveItemStack(stack);
        if (!stack.isEmpty()) player.dropItem(stack, false);
    }

    private static void effect(ServerWorld world, Vec3d p) {
        world.spawnParticles(ParticleTypes.PORTAL, p.x, p.y, p.z, 40, 0.3, 0.3, 0.3, 0.2);
        world.playSound(null, BlockPos.ofFloored(p), SoundEvents.ENTITY_ENDERMAN_TELEPORT,
                SoundCategory.PLAYERS, 0.7f, 1.2f);
    }

    public static void say(ServerPlayerEntity player, String text) {
        player.sendMessage(Text.literal(text).formatted(Formatting.GOLD), true);
    }
}
