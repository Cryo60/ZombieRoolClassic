package me.cryo.zombieroolclassic;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;

public final class ClassicExplosive extends ThrowableItemProjectile {
    private boolean rocket,ray,bodyImpact;
    private java.util.UUID directVictim;
    private int fuse = 45;
    private float damage = 16;
    public static float grenadeDamage(float flat,float health,double distance,double radius){return (float)((flat+health*.25f)*Math.max(0,1-.7*distance/radius));}
    public ClassicExplosive(EntityType<? extends ClassicExplosive> type, Level level) { super(type, level); }
    public static void launch(ServerPlayer owner, boolean rocket, float damage) {
        var projectile = Content.EXPLOSIVE.get().create(owner.level());
        projectile.setOwner(owner); projectile.rocket = rocket; projectile.damage = damage; projectile.fuse = rocket ? 60 : 45;
        projectile.setPos(owner.getX(), owner.getEyeY() - .1, owner.getZ());
        projectile.setItem(new ItemStack(rocket ? Items.FIRE_CHARGE : Content.GRENADE.get()));
        projectile.shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0, rocket ? 1.7f : .8f, .5f);
        owner.level().addFreshEntity(projectile);
    }
    public static void launchRay(ServerPlayer owner,float damage){
        var p=Content.EXPLOSIVE.get().create(owner.level());p.setOwner(owner);p.rocket=true;p.ray=true;p.damage=damage;p.fuse=50;
        p.setPos(owner.getX(),owner.getEyeY()-.1,owner.getZ());p.setItem(new ItemStack(Items.SLIME_BALL));p.shootFromRotation(owner,owner.getXRot(),owner.getYRot(),0,1.7f,0);owner.level().addFreshEntity(p);
    }
    @Override protected Item getDefaultItem() { return Content.GRENADE.get(); }
    @Override protected float getGravity() { return rocket ? 0 : .035f; }
    @Override public void tick() {
        super.tick();
        if(ray&&level() instanceof ServerLevel server)server.sendParticles(ParticleTypes.HAPPY_VILLAGER,getX(),getY(),getZ(),1,0,0,0,0);
        if (!level().isClientSide && --fuse <= 0) explode();
    }
    @Override protected void onHit(HitResult hit) {
        if (level().isClientSide) return;
        if(rocket&&hit instanceof BlockHitResult block){var state=level().getBlockState(block.getBlockPos());if(state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock||state.is(Content.BROKEN_DOOR.get())||state.getBlock() instanceof TechnicalBlock)return;}
        if (rocket || hit instanceof EntityHitResult){
            if(hit instanceof BlockHitResult block)setPos(hit.getLocation().add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(.08)));
            else if(hit instanceof EntityHitResult entityHit){setPos(hit.getLocation());if(ray){bodyImpact=true;directVictim=entityHit.getEntity().getUUID();if(entityHit.getEntity() instanceof LivingEntity target&&Content.enemy(target)){target.invulnerableTime=0;target.hurt(level().damageSources().thrown(this,getOwner()),damage);}}}
            explode();
        }
        else if(hit instanceof BlockHitResult block){var normal=net.minecraft.world.phys.Vec3.atLowerCornerOf(block.getDirection().getNormal());var velocity=getDeltaMovement();setPos(hit.getLocation().add(normal.scale(.03)));setDeltaMovement(velocity.subtract(normal.scale(2*velocity.dot(normal))).scale(.4));}
    }
    private void explode() {
        if (isRemoved() || !(level() instanceof ServerLevel level)) return;
        double radius = ray?(bodyImpact?.75:2):rocket ? 4 : 3;
        for (var enemy : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), e -> (Content.enemy(e)||e==getOwner()) && e.isAlive())) {
            double distance = Math.sqrt(distanceToSqr(enemy)); if (distance > radius || enemy.getUUID().equals(directVictim)) continue;
            Vec3 eye = enemy.getEyePosition();
            var trace = level.clip(new net.minecraft.world.level.ClipContext(position().add(0,.2,0), eye, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
            if (trace.getType() != HitResult.Type.MISS) continue;
            float power=ray?(float)(damage*(bodyImpact?1:5)*(1-.7*distance/radius)):rocket?(float)(damage*(1-.7*distance/radius)):grenadeDamage(damage,enemy.getMaxHealth(),distance,radius);
            // A self-hit must not be classified as PvP by ServerPlayer while pvp=false.
            var source=enemy==getOwner()?level.damageSources().explosion(this,null):level.damageSources().thrown(this,getOwner());
            enemy.invulnerableTime = 0; enemy.hurt(source,power);
        }
        if(ray)level.sendParticles(ParticleTypes.EXPLOSION,getX(),getY(),getZ(),1,0,0,0,0);
        else level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, blockPosition(), Content.EXPLOSION.get(), SoundSource.PLAYERS, ray?.55f:1, ray?1.4f:1);
        discard();
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putBoolean("rocket", rocket);tag.putBoolean("ray",ray); tag.putInt("fuse", fuse); tag.putFloat("damage", damage); }
    @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); rocket = tag.getBoolean("rocket");ray=tag.getBoolean("ray"); fuse = Math.max(1, Math.min(60, tag.getInt("fuse"))); damage = Math.max(1, Math.min(200, tag.getFloat("damage"))); }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
