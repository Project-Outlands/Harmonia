package top.outlands.harmonia.core.command;

import top.outlands.harmonia.api.audio.*;
import top.outlands.harmonia.api.lifecycle.ReloadReason;
import top.outlands.harmonia.api.lifecycle.StopReason;
import top.outlands.harmonia.api.playback.PlaybackHandle;
import top.outlands.harmonia.api.playback.PlaybackRequest;

import java.util.concurrent.CompletableFuture;

public sealed interface AudioCommand permits
        AudioCommand.InitializeCommand,
        AudioCommand.PlayCommand,
        AudioCommand.StopCommand,
        AudioCommand.PauseCommand,
        AudioCommand.ResumeCommand,
        AudioCommand.SetVolumeCommand,
        AudioCommand.SetPitchCommand,
        AudioCommand.SetPositionCommand,
        AudioCommand.SetVelocityCommand,
        AudioCommand.SetAttenuationCommand,
        AudioCommand.SetRolloffCommand,
        AudioCommand.SetLoopingCommand,
        AudioCommand.SetPriorityCommand,
        AudioCommand.SeekCommand,
        AudioCommand.FeedRawAudioDataCommand,
        AudioCommand.FinishRawInputCommand,
        AudioCommand.SetMasterVolumeCommand,
        AudioCommand.SetListenerPositionCommand,
        AudioCommand.SetListenerOrientationCommand,
        AudioCommand.SetListenerVelocityCommand,
        AudioCommand.UpdateCommand,
        AudioCommand.ReloadCommand,
        AudioCommand.SuspendCommand,
        AudioCommand.ResumeEngineCommand,
        AudioCommand.CloseCommand,
        AudioCommand.TaskCommand {

    record InitializeCommand() implements AudioCommand {
    }

    record PlayCommand(PlaybackHandle handle, PlaybackRequest request) implements AudioCommand {
    }

    record StopCommand(PlaybackHandle handle, StopReason reason) implements AudioCommand {
    }

    record PauseCommand(PlaybackHandle handle) implements AudioCommand {
    }

    record ResumeCommand(PlaybackHandle handle) implements AudioCommand {
    }

    record SetVolumeCommand(PlaybackHandle handle, float volume) implements AudioCommand {
    }

    record SetPitchCommand(PlaybackHandle handle, float pitch) implements AudioCommand {
    }

    record SetPositionCommand(PlaybackHandle handle, AudioPosition position) implements AudioCommand {
    }

    record SetVelocityCommand(PlaybackHandle handle, AudioVelocity velocity) implements AudioCommand {
    }

    record SetAttenuationCommand(PlaybackHandle handle, AttenuationModel attenuation) implements AudioCommand {
    }

    record SetRolloffCommand(PlaybackHandle handle, RolloffModel rolloff) implements AudioCommand {
    }

    record SetLoopingCommand(PlaybackHandle handle, boolean looping) implements AudioCommand {
    }

    record SetPriorityCommand(PlaybackHandle handle, float priority) implements AudioCommand {
    }

    record SeekCommand(PlaybackHandle handle, long frameIndex) implements AudioCommand {
    }

    record FeedRawAudioDataCommand(PlaybackHandle handle, byte[] pcmData) implements AudioCommand {
    }

    record FinishRawInputCommand(PlaybackHandle handle) implements AudioCommand {
    }

    record SetMasterVolumeCommand(float volume) implements AudioCommand {
    }

    record SetListenerPositionCommand(float x, float y, float z) implements AudioCommand {
    }

    record SetListenerOrientationCommand(float x, float y, float z, float upX, float upY, float upZ) implements AudioCommand {
    }

    record SetListenerVelocityCommand(float x, float y, float z) implements AudioCommand {
    }

    record UpdateCommand(long gameTimeNanos) implements AudioCommand {
    }

    record ReloadCommand(ReloadReason reason) implements AudioCommand {
    }

    record SuspendCommand() implements AudioCommand {
    }

    record ResumeEngineCommand() implements AudioCommand {
    }

    record CloseCommand() implements AudioCommand {
    }

    record TaskCommand<T>(AudioTask<T> task, CompletableFuture<T> completion) implements AudioCommand {
    }
}
