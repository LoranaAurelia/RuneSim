package local.runes;

import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.annotations.Button;
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI;
import org.polyfrost.oneconfig.api.ui.v1.page.ModConfigTarget;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigDestination;
import local.runes.RuneSim.Rune;

public final class RuneConfig extends Config {
    public RuneConfig() {
        super("runesim.json", "RuneSim", Category.HYPIXEL);
    }

    @Switch(title="仅第三人称显示", category="通用", subcategory="视角", description="不影响音乐、猫叫和手动预览")
    public boolean third = RuneSim.thirdOnly;

    @Button(title="关闭全部符文", text="全部关闭", category="通用", subcategory="快捷操作", description="保留视角、距离和音量设置")
    public void stopAll() {
        for (Rune r : Rune.values()) getProperty(r.name()).setAs(false);
        RuneSim.cancelPreview();
        save();
    }

    @Slider(title="检测半径（格）", category="击杀音效", subcategory="触发范围", min=1, max=64, step=1,
            description="附近生物死亡时触发，也包括其他玩家的击杀")
    public int radius = RuneSim.radius;

    @Slider(title="音量（%）", category="击杀音效", subcategory="触发范围", min=0, max=100, step=1)
    public int volume = 80;

    @Switch(title="Music", description="音符与竖琴", category="击杀音效", subcategory="音符与竖琴")
    public boolean music = RuneSim.active.contains(Rune.music);

    @Button(title="Music 试听", text="试听", category="击杀音效", subcategory="音符与竖琴",
            description="立即播放，不改变开关")
    public void previewmusic() { RuneSim.preview(Rune.music); }

    @Switch(title="Meow Music", description="音符与猫叫", category="击杀音效", subcategory="音符与猫叫")
    public boolean meow = RuneSim.active.contains(Rune.meow);

    @Button(title="Meow Music 试听", text="试听", category="击杀音效", subcategory="音符与猫叫",
            description="立即播放，不改变开关")
    public void previewmeow() { RuneSim.preview(Rune.meow); }

    @Switch(title="Grand Searing", description="火焰螺旋", category="胸甲", subcategory="火焰螺旋")
    public boolean searing = RuneSim.active.contains(Rune.searing);

    @Button(title="Grand Searing 预览", text="预览 5 秒", category="胸甲", subcategory="火焰螺旋",
            description="关闭设置后在前方展示，请在游戏内使用")
    public void previewsearing() { RuneSim.preview(Rune.searing); }

    @Switch(title="Grand Freezing", description="冰晶环绕", category="胸甲", subcategory="冰晶环绕")
    public boolean freezing = RuneSim.active.contains(Rune.freezing);

    @Button(title="Grand Freezing 预览", text="预览 5 秒", category="胸甲", subcategory="冰晶环绕",
            description="关闭设置后在前方展示，请在游戏内使用")
    public void previewfreezing() { RuneSim.preview(Rune.freezing); }

    @Switch(title="Primal Fear", description="女巫粒子与烟花", category="胸甲", subcategory="女巫粒子与烟花")
    public boolean fear = RuneSim.active.contains(Rune.fear);

    @Button(title="Primal Fear 预览", text="预览 5 秒", category="胸甲", subcategory="女巫粒子与烟花",
            description="关闭设置后在前方展示，请在游戏内使用")
    public void previewfear() { RuneSim.preview(Rune.fear); }

    @Switch(title="Enchant", description="附魔文字汇聚", category="胸甲", subcategory="附魔文字汇聚")
    public boolean enchant = RuneSim.active.contains(Rune.enchant);

    @Button(title="Enchant 预览", text="预览 5 秒", category="胸甲", subcategory="附魔文字汇聚",
            description="关闭设置后在前方展示，请在游戏内使用")
    public void previewenchant() { RuneSim.preview(Rune.enchant); }

    @Switch(title="Rainy Day", description="雨云", category="头盔", subcategory="雨云")
    public boolean rainy = RuneSim.active.contains(Rune.rainy);

    @Button(title="Rainy Day 预览", text="预览 5 秒", category="头盔", subcategory="雨云",
            description="关闭设置后在前方展示，请在游戏内使用")
    public void previewrainy() { RuneSim.preview(Rune.rainy); }

    @Switch(title="Smitten", description="红色爱心", category="头盔", subcategory="红色爱心")
    public boolean smitten = RuneSim.active.contains(Rune.smitten);

    @Button(title="Smitten 预览", text="预览 5 秒", category="头盔", subcategory="红色爱心",
            description="关闭设置后在前方展示，请在游戏内使用")
    public void previewsmitten() { RuneSim.preview(Rune.smitten); }

    @Switch(title="Spellbound", description="附魔光环", category="头盔", subcategory="附魔光环")
    public boolean spellbound = RuneSim.active.contains(Rune.spellbound);

    @Button(title="Spellbound 预览", text="预览 5 秒", category="头盔", subcategory="附魔光环",
            description="关闭设置后在前方展示，请在游戏内使用")
    public void previewspellbound() { RuneSim.preview(Rune.spellbound); }

    void openPanel() {
        OneConfigUI.open(new OneConfigDestination.ModConfig(new ModConfigTarget(id,null)));
    }

    void change(String key, Object value) {
        getProperty(key).setAs(value);
        save();
    }

    void sync() {
        RuneSim.radius = Math.clamp(radius,1,64);
        RuneSim.thirdOnly = third;
        var set = RuneSim.active;
        set.clear();
        if (music) set.add(Rune.music);
        if (meow) set.add(Rune.meow);
        if (searing) set.add(Rune.searing);
        if (freezing) set.add(Rune.freezing);
        if (fear) set.add(Rune.fear);
        if (enchant) set.add(Rune.enchant);
        if (rainy) set.add(Rune.rainy);
        if (smitten) set.add(Rune.smitten);
        if (spellbound) set.add(Rune.spellbound);
    }
}
