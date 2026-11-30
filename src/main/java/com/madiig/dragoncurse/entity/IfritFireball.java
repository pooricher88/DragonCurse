package com.madiig.dragoncurse.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Великий вогняний снаряд 1-ї фази. Його можна відбити ударом назад в Іфрита — це ламає щит. */
public class IfritFireball extends LargeFireball {
    private boolean brokeShield = false;

    public IfritFireball(Level level, LivingEntity owner, double dx, double dy, double dz) {
        super(level, owner, dx, dy, dz, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel sl && tickCount % 2 == 0) {
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 3, 0.25, 0.25, 0.25, 0.01);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide) return;
        Entity hit = result.getEntity();
        Entity owner = getOwner();
        if (hit instanceof MegaIfrit ifrit) {
            if (owner instanceof Player player) {
                ifrit.breakShield(player);
                brokeShield = true;
            }
            return;
        }
        if (hit == owner) return;
        super.onHitEntity(result);
    }

    @Override
    protected void onHit(HitResult result) {
        HitResult.Type type = result.getType();
        if (type == HitResult.Type.ENTITY) {
            onHitEntity((EntityHitResult) result);
        } else if (type == HitResult.Type.BLOCK) {
            onHitBlock((BlockHitResult) result);
        }
        if (!level().isClientSide) {
            if (!brokeShield) {
                level().explode(this, getX(), getY(), getZ(), 1.6f, false, Level.ExplosionInteraction.NONE);
            }
            discard();
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
