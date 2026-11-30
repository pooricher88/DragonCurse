package com.madiig.dragoncurse.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/** Синій снаряд 2-ї фази: швидкий, сильний, відбити неможливо. */
public class SoulFireball extends SmallFireball {
    private final float damage;

    public SoulFireball(Level level, LivingEntity owner, double dx, double dy, double dz, float damage) {
        super(level, owner, dx, dy, dz);
        this.damage = damage;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(), 2, 0.1, 0.1, 0.1, 0.005);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide) return;
        Entity e = result.getEntity();
        Entity owner = getOwner();
        if (e == owner || e instanceof Blaze) return;
        e.hurt(damageSources().fireball(this, owner), damage);
        e.setSecondsOnFire(4);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        // не підпалює блоки
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
