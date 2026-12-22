package local.runes;

import java.util.*;

public class EffectChecks {
    public static void main(String[] args) throws ReflectiveOperationException {
        for (var rune : RuneSim.Rune.values()) {
            var field = RuneConfig.class.getField(rune.name());
            var button = RuneConfig.class.getMethod("preview"+rune.name());
            var toggle = field.getAnnotation(org.polyfrost.oneconfig.api.config.v1.annotations.Switch.class);
            var action = button.getAnnotation(org.polyfrost.oneconfig.api.config.v1.annotations.Button.class);
            assert field.getType()==boolean.class && toggle!=null && action!=null;
            assert toggle.category().equals(action.category());
            assert toggle.subcategory().equals(action.subcategory());
        }
        var gate = new Effects.DeathGate();
        Object mob = new Object();
        assert !gate.accept(mob,false,0,16);
        assert !gate.accept(mob,true,257,16);
        assert gate.accept(mob,true,256,16);
        assert !gate.accept(mob,true,1,16);
        assert gate.accept(new Object(),true,1,16);
        var q = new Effects.Sequence<String>();
        var notes = new ArrayList<Effects.Note<String>>();
        assert Effects.melodies.size()==12;
        for (var m : Effects.melodies) {
            notes.clear();
            q.start(null,m,notes::add);
            assert notes.size()==1;
            for (int t=1;t<=8;t++) {
                q.advance(notes::add);
                assert notes.size()==(t<m.middleTick()?1:t<m.lastTick()?2:3);
            }
            assert notes.stream().map(Effects.Note::pitch).toList().equals(List.of(m.first(),m.second(),m.third()));
            assert notes.stream().allMatch(n -> n.multiplier()>=.5f && n.multiplier()<=2f);
        }
        notes.clear();
        q.start("mob",Effects.melodies.get(0),notes::add);
        q.advance(notes::add);
        q.start("other",Effects.melodies.get(1),notes::add);
        for (int i=0;i<7;i++) q.advance(notes::add);
        assert notes.stream().map(Effects.Note::pitch).toList().equals(List.of(62,59,64,62,64,71));
        q.start("cancel",Effects.melodies.get(0),notes::add);
        q.clear();
        for (int i=0;i<8;i++) q.advance(notes::add);
        assert notes.size()==7;
        for (int i=0;i<360;i++) {
            double a=Math.toRadians(i);
            assert Effects.heartY(a)>.22 && Math.abs(Effects.heartX(a))<=.53;
        }
        assert Effects.crimson("§7Area: §cCrimson Isle");
        assert !Effects.crimson("Travel to Crimson Isle");
    }
}
