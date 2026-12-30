package poderes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class Fogo {
    private static final float[] DANO = {1f, 1.5f, 2.2f};
    private static final double[] AREA = {1, 1.3, 1.7};

    static void usar(ServerWorld w, ServerPlayerEntity p, int n, int lv) {
        float d = DANO[lv - 1];
        double a = AREA[lv - 1];
        switch (n) {
            case 0 -> bola(w, p, lv, d, a);
            case 1 -> rastro(w, p, lv, d, a);
            case 2 -> lancaChamas(w, p, lv, d, a);
            case 3 -> escudo(w, p, lv, d, a);
            default -> inferno(w, p);
        }
    }

    private static void efeito(LivingEntity e, RegistryEntry<StatusEffect> tipo, int ticks, int amp) {
        e.addStatusEffect(new StatusEffectInstance(tipo, ticks, amp, false, false));
    }

    private static void som(ServerWorld w, Vec3d c, SoundEvent s, float vol, float tom) {
        w.playSound(null, c.x, c.y, c.z, s, SoundCategory.PLAYERS, vol, tom);
    }

    private static void part(ServerWorld w, ParticleEffect tipo, Vec3d c, int qtd, double raio) {
        w.spawnParticles(tipo, c.x, c.y, c.z, qtd, raio, raio, raio, 0.01);
    }

    private static List<LivingEntity> perto(ServerWorld w, Vec3d c, double r, Entity dono) {
        return w.getEntitiesByClass(LivingEntity.class, new Box(c, c).expand(r),
                e -> e != dono && e.isAlive() && !(e instanceof ArmorStandEntity) && e.getPos().distanceTo(c) <= r);
    }

    private static void ferir(ServerWorld w, ServerPlayerEntity p, LivingEntity e, float dano, int fogo, Vec3d de, double forca) {
        e.damage(w.getDamageSources().playerAttack(p), dano);
        e.setOnFireFor(fogo);
        if (forca > 0) {
            e.takeKnockback(forca, de.x - e.getX(), de.z - e.getZ());
            e.velocityModified = true;
        }
    }

    /** Fogo temporário: some sozinho. */
    private static void acender(ServerWorld w, Vec3d c, int ticks, double chance) {
        BlockPos pos = BlockPos.ofFloored(c);
        BlockState fogo = Blocks.FIRE.getDefaultState();
        if (w.random.nextDouble() > chance || !w.getBlockState(pos).isAir() || !fogo.canPlaceAt(w, pos)) return;
        w.setBlockState(pos, fogo);
        Tarefas.depois(ticks, () -> {
            if (w.getBlockState(pos).isOf(Blocks.FIRE)) w.removeBlock(pos, false);
        });
    }

    private static void bola(ServerWorld w, ServerPlayerEntity p, int lv, float d, double a) {
        efeito(p, StatusEffects.FIRE_RESISTANCE, 120, 0);
        som(w, p.getPos(), SoundEvents.ENTITY_BLAZE_SHOOT, 1, 1.2f - 0.2f * lv);
        Vec3d dir = p.getRotationVector();
        Vec3d[] pos = {p.getEyePos().add(dir)};
        Tarefas.repetir(t -> {
            boolean bateu = false;
            for (int i = 0; i < 2 && !bateu; i++) {
                pos[0] = pos[0].add(dir.multiply(0.8));
                bateu = !w.getBlockState(BlockPos.ofFloored(pos[0])).getCollisionShape(w, BlockPos.ofFloored(pos[0])).isEmpty()
                        || !perto(w, pos[0], 1.2 + 0.2 * lv, p).isEmpty();
            }
            part(w, ParticleTypes.FLAME, pos[0], 6 * lv, 0.1 * lv);
            part(w, ParticleTypes.SMOKE, pos[0], 2, 0.1);
            if (!bateu && t * 1.6 < 32 * a) return true;
            if (bateu) {
                Vec3d c = pos[0].subtract(dir.multiply(0.5));
                som(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 0.8f + 0.1f * lv, 1.3f);
                part(w, ParticleTypes.EXPLOSION, c, 2, 0.5);
                part(w, ParticleTypes.FLAME, c, 12 + 8 * lv, 3 * a / 2);
                for (int i = 0; i < 10; i++) acender(w, c.add(w.random.nextGaussian() * a, 0, w.random.nextGaussian() * a), 150, 0.55);
                for (LivingEntity e : perto(w, c, 3 * a, p)) ferir(w, p, e, 7 * d, 4 + lv, c, 0.9);
            }
            return false;
        });
    }

    private static void rastro(ServerWorld w, ServerPlayerEntity p, int lv, float d, double a) {
        efeito(p, StatusEffects.FIRE_RESISTANCE, 160, 0);
        som(w, p.getPos(), SoundEvents.ENTITY_BLAZE_SHOOT, 1, 0.7f);
        Vec3d o = p.getPos(), f = Vec3d.fromPolar(0, p.getYaw()), lado = new Vec3d(-f.z, 0, f.x);
        int tamanho = (int) Math.round(12 * a);
        Set<LivingEntity> atingidos = new HashSet<>();
        Tarefas.repetir(t -> {
            Vec3d c = o.add(f.multiply(t + 1));
            for (int l = -1; l <= 1; l++) {
                Vec3d q = c.add(lado.multiply(l));
                acender(w, q, 170, l == 0 ? 0.45 : 0.22);
                part(w, ParticleTypes.FLAME, q.add(0, 0.4, 0), 4, 0.2);
            }
            for (LivingEntity e : perto(w, c, 2, p)) if (atingidos.add(e)) ferir(w, p, e, 5 * d, 5 + lv, c, 0);
            return t + 1 < tamanho;
        });
    }

    private static void lancaChamas(ServerWorld w, ServerPlayerEntity p, int lv, float d, double a) {
        int duracao = 40 + 12 * lv;
        double alcance = 9 * a;
        efeito(p, StatusEffects.FIRE_RESISTANCE, duracao + 80, 0);
        som(w, p.getPos(), SoundEvents.ENTITY_GHAST_SHOOT, 1, 0.6f);
        Tarefas.repetir(t -> {
            if (!p.isAlive() || p.getServerWorld() != w) return false;
            Vec3d v = p.getRotationVector(), o = p.getEyePos().add(v.multiply(0.9)).add(0, -0.3, 0);
            for (int i = 0; i < 6 + lv; i++) {
                double dist = 0.2 + w.random.nextDouble() * alcance;
                part(w, i % 3 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, o.add(v.multiply(dist)), 3, dist * 0.08);
            }
            if (t % 5 == 0) {
                som(w, o, SoundEvents.BLOCK_FIRE_AMBIENT, 1.2f, 0.7f);
                acender(w, o.add(v.multiply(1.5 + w.random.nextDouble() * alcance)), 340, 0.85);
                for (LivingEntity e : perto(w, o, alcance + 1.5, p)) {
                    Vec3d r = e.getPos().add(0, 0.9, 0).subtract(o);
                    if (r.length() > 1.8 && r.normalize().dotProduct(v) < 0.78) continue;
                    ferir(w, p, e, 2.5f * d, 6, p.getPos(), 0.25);
                }
            }
            return t + 1 < duracao;
        });
    }

    private static void anel(ServerWorld w, Vec3d c, double r) {
        int pontos = (int) (r * 7) + 6;
        for (int i = 0; i < pontos; i++) {
            double g = Math.PI * 2 * i / pontos;
            part(w, ParticleTypes.FLAME, c.add(Math.cos(g) * r, 0.5, Math.sin(g) * r), 1, 0.05);
        }
    }

    private static void escudo(ServerWorld w, ServerPlayerEntity p, int lv, float d, double a) {
        int duracao = 100 + 40 * lv;
        efeito(p, StatusEffects.FIRE_RESISTANCE, duracao + 100, 0);
        efeito(p, StatusEffects.RESISTANCE, duracao, 1);
        som(w, p.getPos(), SoundEvents.ITEM_FIRECHARGE_USE, 1.2f, 0.6f);
        Tarefas.repetir(t -> {
            if (!p.isAlive() || p.getServerWorld() != w) return false;
            Vec3d c = p.getPos();
            for (int s = 0; s < 3; s++) for (int j = 0; j < 4; j++) {
                double g = t * 0.35 + s * 2.094 + j * 0.55, h = ((t * 0.06 + j * 0.25 + s * 0.33) % 1) * 2.4;
                part(w, ParticleTypes.FLAME, c.add(Math.cos(g) * 1.8, h, Math.sin(g) * 1.8), 1, 0);
            }
            w.getEntitiesByClass(ProjectileEntity.class, p.getBoundingBox().expand(2.5), x -> x.getOwner() != p)
                    .forEach(Entity::discard);
            if (t % 8 == 0) for (LivingEntity e : perto(w, c, 2.8, p)) ferir(w, p, e, 3 * d, 5, c, 0.9);
            if (t + 1 < duracao) return true;
            som(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1.2f, 0.7f);
            for (int r = 1; r <= Math.ceil(5 * a); r++) anel(w, c, r);
            for (LivingEntity e : perto(w, c, 5 * a + 1, p)) ferir(w, p, e, 8 * d, 8, c, 1.6);
            return false;
        });
    }

    /** Versão sem a dimensão do Inferno: anéis, magma temporário e dano na área. */
    private static void inferno(ServerWorld w, ServerPlayerEntity p) {
        Vec3d c = p.getPos();
        efeito(p, StatusEffects.FIRE_RESISTANCE, 400, 0);
        som(w, c, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1, 0.7f);
        Set<LivingEntity> atingidos = new HashSet<>();
        Tarefas.repetir(t -> {
            double r = 2 + t * 0.5;
            anel(w, c, r);
            for (LivingEntity e : perto(w, c, r + 1.5, p)) if (atingidos.add(e)) ferir(w, p, e, 12, 8, c, 1.8);
            return r < 14;
        });
        for (int i = 0; i < 60; i++) {
            double g = w.random.nextDouble() * Math.PI * 2, r = 3 + w.random.nextDouble() * 11;
            BlockPos base = BlockPos.ofFloored(c.add(Math.cos(g) * r, 0, Math.sin(g) * r));
            for (int y = 3; y >= -3; y--) {
                BlockPos pos = base.up(y);
                BlockState antes = w.getBlockState(pos);
                if (antes.isAir() || !antes.getFluidState().isEmpty() || !w.getBlockState(pos.up()).isAir()) continue;
                if (antes.isFullCube(w, pos) && antes.getHardness(w, pos) >= 0 && w.getBlockEntity(pos) == null) {
                    w.setBlockState(pos, Blocks.MAGMA_BLOCK.getDefaultState());
                    Tarefas.depois(400, () -> {
                        if (w.getBlockState(pos).isOf(Blocks.MAGMA_BLOCK)) w.setBlockState(pos, antes);
                    });
                }
                break;
            }
        }
    }
}
