package top.outlands.harmonia.core.source;

import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.core.command.AudioCommand;
import top.outlands.harmonia.spi.backend.BackendChannel;

@FunctionalInterface
public interface SourceCommandSink {
    void accept(AudioCommand command);
}
