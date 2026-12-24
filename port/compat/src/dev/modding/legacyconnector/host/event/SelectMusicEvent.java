package dev.modding.legacyconnector.host.event;

import net.minecraft.sounds.Music;
import net.minecraftforge.eventbus.api.Event;

/** Posted by {@code SelectMusicMixin} before the music manager's tick. A listener can only ask for silence (null). */
public class SelectMusicEvent extends Event {
    private Music music;

    public SelectMusicEvent(Music music) {
        this.music = music;
    }

    public Music getMusic() {
        return music;
    }

    public void setMusic(Music music) {
        this.music = music;
    }
}
