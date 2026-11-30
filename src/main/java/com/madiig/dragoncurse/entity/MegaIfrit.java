package com.madiig.dragoncurse.entity;

import com.madiig.dragoncurse.item.ModItems;
import com.madiig.dragoncurse.recipe.ExcaliburRecipe;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NbtUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/**
 * Мега Іфрит — міні-бос зали в Пекельній фортеці.
 * 1 фаза: щити (ламаються лише відбитим у нього його ж вогняним снарядом) + виклик всполохів.
 * 2 фаза (≤50% ХП): синій вогонь, без щитів і всполохів, швидші/частіші/сильніші атаки, які не відбити.
 */
public class MegaIfrit extends Blaze {
    private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(MegaIfrit.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SHIELDS = SynchedEntityData.defineId(MegaIfrit.class, EntityDataSerializers.INT);
    public static final int MAX_SHIELDS = 4;

    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.literal("Мега Іфрит"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private BlockPos home;
    private int fireCooldown = 40;
    private int blazeCooldown = 120;
    private int novaCooldown = 100;
    private int meleeCooldown = 0;

    public MegaIfrit(EntityType<? extends MegaIfrit> type, Level level) {
        super(type, level);
        this.xpReward = 200;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 1);
        this.entityData.define(DATA_SHIELDS, MAX_SHIELDS);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new IfritAttackGoal(this));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 24.0f));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public int getPhase() { return entityData.get(DATA_PHASE); }
    public int getShields() { return entityData.get(DATA_SHIELDS); }
    private void setPhase(int p) { entityData.set(DATA_PHASE, p); }
    private void setShields(int s) { entityData.set(DATA_SHIELDS, s); }

    public void setHome(BlockPos pos) { this.home = pos; }

    // ------------------------------------------------------------------ шкода і щити

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        Entity attacker = source.getEntity();
        if (attacker == this) return false;
        if (source.getDirectEntity() instanceof Projectile p && p.getOwner() == this) return false;
        if (attacker instanceof Blaze) return false;
        if (getPhase() == 1 && getShields() > 0) {
            if (!level().isClientSide) {
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.5f, 0.6f);
                if (attacker instanceof Player pl)
                    pl.displayClientMessage(Component.literal("Щити Іфрита непробивні... може, повернути йому його ж вогонь?")
                            .withStyle(ChatFormatting.GOLD), true);
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    public void breakShield(Player by) {
        if (getPhase() != 1 || getShields() <= 0) return;
        int left = getShields() - 1;
        setShields(left);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 2f, 0.5f);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2f, 0.6f);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(0.5), getZ(), 3, 0.6, 0.6, 0.6, 0);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.5), getZ(), 40, 1.2, 1.5, 1.2, 0.3);
        }
        for (Player p : level().players()) {
            if (p.distanceToSqr(this) < 48 * 48)
                p.displayClientMessage(Component.literal(left > 0 ? "Щит Іфрита зламано! Залишилось: " + left
                        : "Усі щити зламано! Іфрит вразливий!").withStyle(ChatFormatting.YELLOW), true);
        }
        setTarget(by);
    }

    private void enterPhaseTwo() {
        setPhase(2);
        setShields(0);
        bossEvent.setColor(BossEvent.BossBarColor.BLUE);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 2f, 1.4f);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(0.5), getZ(), 120, 1.5, 2, 1.5, 0.15);
            sl.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY(0.5), getZ(), 1, 0, 0, 0, 0);
        }
        for (Player p : level().players()) {
            if (p.distanceToSqr(this) < 64 * 64)
                p.displayClientMessage(Component.literal("Мега Іфрит палає синім полум'ям душ!").withStyle(ChatFormatting.AQUA), true);
        }
        fireCooldown = 30;
    }

    // ------------------------------------------------------------------ тік

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            int n = getPhase() == 2 ? 4 : 2;
            for (int i = 0; i < n; i++) {
                level().addParticle(getPhase() == 2 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                        getRandomX(0.8), getRandomY(), getRandomZ(0.8), 0, 0.02, 0);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (home == null) home = blockPosition();

        float frac = getHealth() / getMaxHealth();
        if (getPhase() == 1 && frac <= 0.5f) enterPhaseTwo();
        bossEvent.setProgress(frac);
        String shields = getPhase() == 1 && getShields() > 0 ? "  [щити: " + getShields() + "]" : "";
        bossEvent.setName(Component.literal("Мега Іфрит" + shields)
                .withStyle(getPhase() == 2 ? ChatFormatting.AQUA : ChatFormatting.GOLD));

        if (getPhase() == 1 && getShields() > 0 && tickCount % 4 == 0 && level() instanceof ServerLevel sl) {
            for (int i = 0; i < getShields(); i++) {
                double a = (tickCount * 0.08) + i * (Math.PI * 2 / getShields());
                sl.sendParticles(ParticleTypes.ENCHANTED_HIT, getX() + Math.cos(a) * 1.8, getY(0.5), getZ() + Math.sin(a) * 1.8,
                        2, 0.05, 0.4, 0.05, 0);
            }
        }

        // не відлітає далеко від своєї зали
        if (home != null && distanceToSqr(Vec3.atCenterOf(home)) > 14 * 14) {
            getMoveControl().setWantedPosition(home.getX() + 0.5, home.getY() + 1, home.getZ() + 0.5, 1.2);
        }
        if (meleeCooldown > 0) meleeCooldown--;
    }

    void attackTick(LivingEntity target, boolean canSee, double distSq) {
        if (distSq < 6.0 && canSee && meleeCooldown <= 0) {
            doHurtTarget(target);
            target.setSecondsOnFire(5);
            meleeCooldown = getPhase() == 2 ? 12 : 20;
        }
        if (getPhase() == 1) {
            if (--fireCooldown <= 0 && canSee) {
                shootLarge(target);
                fireCooldown = 50 + random.nextInt(20);
            }
            if (--blazeCooldown <= 0) {
                summonBlazes();
                blazeCooldown = 240;
            }
        } else {
            if (--fireCooldown <= 0 && canSee) {
                shootBurst(target, 5);
                fireCooldown = 22;
            }
            if (--novaCooldown <= 0) {
                nova(14);
                novaCooldown = 90;
            }
        }
    }

    private void shootLarge(LivingEntity t) {
        double dx = t.getX() - getX();
        double dy = t.getY(0.5) - getY(0.6);
        double dz = t.getZ() - getZ();
        IfritFireball fb = new IfritFireball(level(), this, dx, dy, dz);
        Vec3 look = getViewVector(1f);
        fb.setPos(getX() + look.x * 1.6, getY(0.6), getZ() + look.z * 1.6);
        level().addFreshEntity(fb);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.GHAST_SHOOT, SoundSource.HOSTILE, 2f, 0.7f);
    }

    private void shootBurst(LivingEntity t, int count) {
        double dx = t.getX() - getX();
        double dy = t.getY(0.5) - getY(0.6);
        double dz = t.getZ() - getZ();
        double spread = Math.sqrt(Math.sqrt(distanceToSqr(t))) * 0.35;
        for (int i = 0; i < count; i++) {
            SoulFireball f = new SoulFireball(level(), this,
                    dx + random.triangle(0, 2.3 * spread), dy, dz + random.triangle(0, 2.3 * spread), 7f);
            f.setPos(f.getX(), getY(0.6), f.getZ());
            level().addFreshEntity(f);
        }
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 2f, 0.6f);
    }

    private void nova(int count) {
        for (int i = 0; i < count; i++) {
            double a = i * (Math.PI * 2 / count);
            SoulFireball f = new SoulFireball(level(), this, Math.cos(a), -0.05, Math.sin(a), 6f);
            f.setPos(getX(), getY(0.5), getZ());
            level().addFreshEntity(f);
        }
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 3f, 0.5f);
    }

    private void summonBlazes() {
        List<Blaze> near = level().getEntitiesOfClass(Blaze.class, getBoundingBox().inflate(24), b -> !(b instanceof MegaIfrit));
        int toSpawn = Math.min(2, 4 - near.size());
        for (int i = 0; i < toSpawn; i++) {
            Blaze b = EntityType.BLAZE.create(level());
            if (b == null) continue;
            double a = random.nextDouble() * Math.PI * 2;
            b.moveTo(getX() + Math.cos(a) * 3, getY() + 1, getZ() + Math.sin(a) * 3, random.nextFloat() * 360f, 0);
            if (getTarget() != null) b.setTarget(getTarget());
            level().addFreshEntity(b);
            if (level() instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, b.getX(), b.getY() + 1, b.getZ(), 20, 0.4, 0.6, 0.4, 0.02);
        }
        if (toSpawn > 0)
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 2f, 0.6f);
    }

    // ------------------------------------------------------------------ смерть і лут

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) placeLootChest();
    }

    private void placeLootChest() {
        BlockPos pos = home != null ? home : blockPosition();
        while (!level().getBlockState(pos.below()).isSolid() && pos.getY() > level().getMinBuildHeight() + 1) pos = pos.below();
        level().setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
        if (level().getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            ItemStack[] loot = {
                    new ItemStack(ModItems.EXCALIBUR_SCROLL),
                    new ItemStack(Items.GOLD_BLOCK, 2),
                    new ItemStack(Items.DIAMOND, 2),
                    new ItemStack(Items.BLAZE_ROD, 3),
                    randomBook(),
                    new ItemStack(Items.GOLDEN_APPLE, 3),
                    new ItemStack(Items.EXPERIENCE_BOTTLE, 24),
                    new ItemStack(Items.GOLDEN_SWORD)
            };
            int[] slots = {13, 3, 5, 21, 23, 11, 15, 22};
            for (int i = 0; i < loot.length; i++) chest.setItem(slots[i], loot[i]);
        }
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 80, 0.6, 1.0, 0.6, 0.4);
        }
        level().playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.HOSTILE, 1f, 1f);
        for (Player p : level().players()) {
            if (p.distanceToSqr(Vec3.atCenterOf(pos)) < 64 * 64 && p instanceof ServerPlayer sp)
                sp.displayClientMessage(Component.literal("Мега Іфрита переможено! У центрі арени з'явилась скриня...")
                        .withStyle(ChatFormatting.GOLD), false);
        }
    }

    private ItemStack randomBook() {
        return switch (random.nextInt(3)) {
            case 0 -> ExcaliburRecipe.ebook(Enchantments.SMITE);
            case 1 -> ExcaliburRecipe.ebook(Enchantments.SHARPNESS);
            default -> ExcaliburRecipe.ebook(Enchantments.BANE_OF_ARTHROPODS);
        };
    }

    // ------------------------------------------------------------------ босбар / збереження

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("IfritPhase", getPhase());
        tag.putInt("IfritShields", getShields());
        if (home != null) tag.put("IfritHome", NbtUtils.writeBlockPos(home));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("IfritPhase")) setPhase(tag.getInt("IfritPhase"));
        if (tag.contains("IfritShields")) setShields(tag.getInt("IfritShields"));
        if (tag.contains("IfritHome")) home = NbtUtils.readBlockPos(tag.getCompound("IfritHome"));
        if (getPhase() == 2) bossEvent.setColor(BossEvent.BossBarColor.BLUE);
    }

    // ------------------------------------------------------------------ ШІ атаки

    static class IfritAttackGoal extends Goal {
        private final MegaIfrit m;

        IfritAttackGoal(MegaIfrit m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = m.getTarget();
            return t != null && t.isAlive() && m.canAttack(t);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = m.getTarget();
            if (t == null) return;
            boolean see = m.getSensing().hasLineOfSight(t);
            double d = m.distanceToSqr(t);
            m.getLookControl().setLookAt(t, 30f, 30f);
            if (d > 11 * 11) {
                m.getMoveControl().setWantedPosition(t.getX(), t.getY() + 2, t.getZ(), 1.0);
            } else if (d < 5 * 5 && m.getPhase() == 1) {
                Vec3 away = m.position().subtract(t.position()).normalize().scale(4);
                m.getMoveControl().setWantedPosition(m.getX() + away.x, m.getY(), m.getZ() + away.z, 1.0);
            } else if (m.getPhase() == 2 && d > 3 * 3) {
                // у 2 фазі агресивно наближається
                m.getMoveControl().setWantedPosition(t.getX(), t.getY() + 1, t.getZ(), 1.3);
            }
            m.attackTick(t, see, d);
        }
    }

    @SuppressWarnings("unused")
    private static float wrap(float f) {
        return Mth.wrapDegrees(f);
    }
}
