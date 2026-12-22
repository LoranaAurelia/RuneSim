package local.runes;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;
import static net.minecraft.core.particles.ParticleTypes.*;
import static java.lang.Math.*;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.nio.file.*;
import java.util.*;
import java.io.IOException;

public class RuneSim implements ClientModInitializer {
    enum Rune { searing, freezing, fear, enchant, rainy, smitten, spellbound, music, meow }
    static final EnumSet<Rune> active = EnumSet.noneOf(Rune.class);
    static final Path file = FabricLoader.getInstance().getConfigDir().resolve("runesim.txt");
    static final Effects.DeathGate played = new Effects.DeathGate();
    static final Effects.Sequence<Vec3> notes = new Effects.Sequence<>();
    static boolean crimson;
    static java.lang.ref.WeakReference<Object> world = new java.lang.ref.WeakReference<>(null);
    static int radius = 16, ticks;
    static boolean thirdOnly;
    static RuneConfig config;
    static Rune sample;
    static int remaining;
    static boolean openRequested;
    static final ParticleOptions ice = new BlockParticleOption(BLOCK, Blocks.ICE.defaultBlockState());
    static final ParticleOptions red = new DustParticleOptions(0xff1525, 0.62f);

    public void onInitializeClient() {
        if (Files.exists(file)) {
            try {
                for (String s : Files.readAllLines(file)) {
                    if (s.startsWith("radius=")) radius = clamp(Integer.parseInt(s.substring(7)),1,64);
                    else if (s.equals("third")) thirdOnly = true;
                    else active.add(Rune.valueOf(s));
                }
            } catch (IOException | IllegalArgumentException e) { System.err.println("[RuneSim] " + e); }
        }
        config = new RuneConfig();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> {
            var root = literal("runesim").executes(c -> { openRequested=true; return 1; });
            root.then(literal("status").executes(c -> status()));
            for (Rune r : Rune.values()) {
                root.then(literal(r.name()).executes(c -> {
                    config.sync();
                    return change(r.name(), !active.contains(r));
                }).then(literal("on").executes(c -> change(r.name(),true)))
                  .then(literal("off").executes(c -> change(r.name(),false)))
                  .then(literal("test").executes(c -> { preview(r); return 1; })));
            }
            root.then(literal("off").executes(c -> { config.stopAll(); return status(); }));
            root.then(literal("third").executes(c -> change("third",!config.third))
                    .then(literal("on").executes(c -> change("third",true)))
                    .then(literal("off").executes(c -> change("third",false))));
            root.then(literal("radius").then(argument("blocks", IntegerArgumentType.integer(1,64))
                .executes(c -> change("radius",IntegerArgumentType.getInteger(c,"blocks")))));
            root.then(literal("test").executes(c -> { preview(Rune.music); return 1; }));
            dispatcher.register(root);
        });
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            config.sync();
            if (openRequested) { openRequested=false; config.openPanel(); }
            if (world.get()!=mc.level) {
                cancelPreview();
                crimson=false;
                ticks=0;
                if (world.get()!=mc.level) world=new java.lang.ref.WeakReference<>(mc.level);
            }
            notes.advance(RuneSim::playTone);
        });
        ClientTickEvents.END_CLIENT_TICK.register(RuneSim::tick);
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> observe(entity, false));
    }

    static int change(String key,Object value) {
        config.change(key,value);
        return status();
    }

    static int status() {
        config.sync();
        var player = Minecraft.getInstance().player;
        player.sendSystemMessage(Component.literal("§bRuneSim §f" + active + " §7| " + radius + " 格 | "
            + (thirdOnly ? "仅第三人称光环" : "全视角") + "\n/runesim 打开设置 · <符文名> on / off / test"));
        return 1;
    }

    static boolean audio() { return active.contains(Rune.music) || active.contains(Rune.meow); }

    // Several signals can arrive in the same tick. A weak key lasts as long as the entity.
    public static void observe(Entity e, boolean event) {
        if (!audio() || !(e instanceof LivingEntity mob) || e instanceof ArmorStand) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || e == mc.player || e.level() != mc.level) return;
        if (!played.accept(e, event || mob.deathTime > 0 || mob.isDeadOrDying(),
                e.distanceToSqr(mc.player),radius)) return;
        burst(e.position().add(0,1.85,0), active.contains(Rune.music), active.contains(Rune.meow));
    }

    static void cancelPreview() {
        remaining=0;
        sample=null;
        notes.clear();
    }

    static void preview(Rune r) {
        var mc=Minecraft.getInstance();
        mc.execute(() -> {
            if (r==Rune.music || r==Rune.meow) {
                var p=mc.player;
                burst(p==null?null:p.getEyePosition().add(p.getLookAngle().scale(2)),r==Rune.music,r==Rune.meow);
            } else if (mc.level!=null && mc.player!=null) {
                sample=r;
                remaining=100;
            }
        });
    }

    static void burst(Vec3 pos, boolean music, boolean cat) {
        var manager = Minecraft.getInstance().getSoundManager();
        float volume=clamp(config.volume,0,100)/100f;
        if (music) notes.start(pos,Effects.melodies.get((int)(random()*Effects.melodies.size())),RuneSim::playTone);
        if (cat) manager.play(SimpleSoundInstance.forUI(SoundEvents.CAT_AMBIENT_BABY.value(),
                (float)(.9+random()*.2), volume*.7f));
        if (cat && !music && pos!=null) emit(NOTE,pos,0,0,0,random(),0,0);
    }

    static void playTone(Effects.Note<Vec3> n) {
        var mc=Minecraft.getInstance();
        float volume=clamp(config.volume,0,100)/100f;
        if (volume>0) mc.getSoundManager().play(SimpleSoundInstance.forUI(
                SoundEvents.NOTE_BLOCK_HARP.value(),n.multiplier(),volume));
        if (n.position()==null || mc.level==null) return;
        emit(NOTE,n.position(),random()*.32-.16,n.index()*.15,random()*.32-.16,
                (n.pitch()-54)/24.0,0,0);
    }

    static void shaped(ParticleOptions type, Vec3 p, double x,double y,double z,
                       int life,float size,float r,float g,float b,double speed) {
        var particle = Minecraft.getInstance().particleEngine.createParticle(type,
                p.x+x,p.y+y,p.z+z,0,0,0);
        if (particle instanceof net.minecraft.client.particle.SingleQuadParticle quad) {
            quad.setLifetime(life);
            quad.setParticleSpeed(0,speed,0);
            quad.scale(size);
            quad.setColor(r,g,b);
        }
    }

    static void emit(ParticleOptions type, Vec3 p, double x,double y,double z,double dx,double dy,double dz) {
        Minecraft.getInstance().level.addParticle(type,p.x+x,p.y+y,p.z+z,dx,dy,dz);
    }

    static void tick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null || mc.isPaused() || (active.isEmpty() && remaining==0)) return;
        if (audio()) {
            for (var e : mc.level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(radius),
                    e -> e.deathTime > 0 || e.isDeadOrDying())) observe(e,false);
        }
        boolean previewing = remaining>0 && mc.mouseHandler.isMouseGrabbed();
        if (!previewing && thirdOnly && mc.options.getCameraType().isFirstPerson()) return;
        Vec3 v = p.position();
        boolean idle = p.onGround() && p.getDeltaMovement().horizontalDistanceSqr() < .0001;
        double t = ++ticks * .14;
        double yaw = toRadians(p.getYRot());
        double head = p.getBbHeight();
        EnumSet<Rune> visible=active;
        if (previewing) {
            visible=EnumSet.of(sample);
            v=v.add(-sin(yaw)*3,0,cos(yaw)*3);
            idle=true;
            if (--remaining==0) sample=null;
        }
        for (Rune rune : visible) switch (rune) {
            case searing -> {
                if (ticks%20==1) crimson = p.connection.getListedOnlinePlayers().stream()
                    .map(info -> info.getTabListDisplayName()).filter(Objects::nonNull)
                    .anyMatch(name -> Effects.crimson(name.getString()));
                if (idle) {
                    for (int i=0;i<(crimson?4:2);i++) {
                        double a=t*(crimson?1.8:1.2)+i*PI+(i/2)*1.4;
                        double x=.65*cos(a), z=.65*sin(a);
                        emit(FLAME,v,x,.13+.24*(i/2),z,-z*.045,crimson?.065:.035,x*.045);
                    }
                } else if (p.onGround()) {
                    emit(FLAME,v,random()-.5,.15,random()-.5,0,.025,0);
                }
            }
            case fear -> {
                if (idle) {
                    double x=1.35*cos(t), z=1.35*sin(t);
                    emit(WITCH,v,x,.12,z,0,.05,0);
                    emit(FIREWORK,v,-x,.18,-z,z*.025,.055,-x*.025);
                } else if (p.onGround()) {
                    emit(ticks%2==0?WITCH:FIREWORK,v,random()-.5,.2,random()-.5,0,.035,0);
                }
            }
            case freezing -> {
                if (idle) {
                    for (int side=-1;side<=1;side+=2) {
                        double x = side*.78*cos(t), z = side*.78*sin(t);
                        emit(FIREWORK,v,x,.65,z,-z*.04,0,x*.04);
                        emit(ice,v,z*.75,.65,x*.75,0,.015,0);
                    }
                } else if (p.onGround()) {
                    emit(SNOWFLAKE,v,random()-.5,.15,random()-.5,0,.015,0);
                    emit(ice,v,0,.2,0,0,.02,0);
                }
            }
            case enchant -> {
                for (int i=0;i<6;i++) emit(ENCHANT,v,0,.1,0,random()*3-1.5,random()*3,random()*3-1.5);
            }
            case rainy -> {
                float gray=(float)(.43+random()*.17);
                shaped(CLOUD,v,random()-.5,head+1.1+random()*.13,random()-.5,
                        11,.82f,gray,gray,gray+.05f,0);
                for (int i=0;i<2;i++)
                    emit(FALLING_WATER,v,random()-.5,head+.98,random()-.5,0,-.1,0);
            }
            case smitten -> {
                if (!idle) break;
                double a = PI*(ticks%17)/16;
                double x = Effects.heartX(a), y = head + Effects.heartY(a);
                shaped(red,v,x*cos(yaw),y,x*sin(yaw),19,1,1,.06f,.09f,0);
                if (x>.001) shaped(red,v,-x*cos(yaw),y,-x*sin(yaw),19,1,1,.06f,.09f,0);
            }
            case spellbound -> {
                if (idle) for(int i=0;i<3;i++) {
                    double a = t+i*2*PI/3;
                    emit(ENCHANT,v,.4*cos(a),2.15,.4*sin(a),0,0,0);
                }
            }
            default -> {}
        }
    }
}
