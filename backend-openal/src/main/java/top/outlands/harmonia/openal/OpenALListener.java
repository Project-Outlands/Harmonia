package top.outlands.harmonia.openal;

import top.outlands.harmonia.api.audio.AudioPosition;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The listener position every channel measures its distance against, and the channels that have to be told when it
 * moves. A record fades as the player walks away only because this reaches the channels that are playing it.
 */
final class OpenALListener {
    interface Channel {
        void listenerMoved();
    }

    private final List<Channel> channels = new CopyOnWriteArrayList<>();
    private volatile AudioPosition position = AudioPosition.ZERO;

    AudioPosition position() {
        return position;
    }

    void setPosition(float x, float y, float z) {
        position = new AudioPosition(x, y, z);
        for (Channel channel : channels) {
            channel.listenerMoved();
        }
    }

    void register(Channel channel) {
        channels.add(channel);
    }

    void unregister(Channel channel) {
        channels.remove(channel);
    }
}
