package local.runes;

import java.util.*;
import static java.lang.Math.*;

final class Effects {
    static double heartX(double a) { return .53*pow(sin(a),3); }
    static double heartY(double a) {
        return .78 + (13*cos(a)-5*cos(2*a)-2*cos(3*a)-cos(4*a))*.032;
    }
    static boolean crimson(String line) {
        return line.replaceAll("§.", "").trim().matches("(?i)(?:Area:\\s*|⏣\\s*)?Crimson Isle");
    }
    static final class DeathGate {
        private final Set<Object> seen = Collections.newSetFromMap(new WeakHashMap<>());
        boolean accept(Object key, boolean dead, double distanceSquared, int radius) {
            return dead && distanceSquared <= radius*radius && seen.add(key);
        }
    }
    // Approximate pitches in MIDI semitones. Vanilla harp at pitch 1 is F#4 (370 Hz).
    record Melody(int first, int second, int third, int middleTick, int lastTick) {}
    static final List<Melody> melodies = List.of(
        new Melody(62,64,71,2,6), new Melody(59,62,64,2,4),
        new Melody(60,64,69,2,6), new Melody(60,64,71,2,6),
        new Melody(54,57,62,2,6), new Melody(67,69,74,2,6),
        new Melody(56,60,63,3,6), new Melody(54,57,59,2,4),
        new Melody(60,64,69,2,4), new Melody(62,64,71,2,4),
        new Melody(60,64,69,2,4), new Melody(54,59,63,2,4));
    record Note<T>(T position, int pitch, int index) {
        float multiplier() { return (float)pow(2,(pitch-66)/12.0); }
    }
    static final class Sequence<T> {
        private record Scheduled<T>(long tick, Note<T> note) {}
        private long clock;
        private final ArrayDeque<Scheduled<T>> pending = new ArrayDeque<>();
        void start(T pos, Melody m, java.util.function.Consumer<Note<T>> play) {
            // Admit the entire phrase or none of it during extreme bursts.
            if (pending.size()>254) return;
            pending.add(new Scheduled<>(clock+m.middleTick,new Note<>(pos,m.second,1)));
            pending.add(new Scheduled<>(clock+m.lastTick,new Note<>(pos,m.third,2)));
            play.accept(new Note<>(pos,m.first,0));
        }
        void advance(java.util.function.Consumer<Note<T>> play) {
            clock++;
            for (int i=pending.size();i>0;i--) {
                var n=pending.remove();
                if (n.tick<=clock) play.accept(n.note);
                else pending.add(n);
            }
        }
        void clear() { pending.clear(); }
    }
}
