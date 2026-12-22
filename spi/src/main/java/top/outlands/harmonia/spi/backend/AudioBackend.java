package top.outlands.harmonia.spi.backend;

import top.outlands.harmonia.api.audio.AudioBuffer;
import top.outlands.harmonia.api.format.PcmFormat;
import top.outlands.harmonia.api.lifecycle.ContextGeneration;
import top.outlands.harmonia.api.playback.PlaybackRequest;

public interface AudioBackend {
    String name();

    BackendDevice openDevice() throws Exception;

    BackendContext createContext(BackendDevice device, ContextGeneration generation) throws Exception;

    BackendBuffer createBuffer(BackendContext context, AudioBuffer buffer) throws Exception;

    BackendChannel createChannel(BackendContext context, BackendBuffer buffer, PlaybackRequest request) throws Exception;

    default BackendStreamingChannel createStreamingChannel(
            BackendContext context,
            PcmFormat format,
            PlaybackRequest request
    ) throws Exception {
        throw new UnsupportedOperationException("Streaming channels are not supported by this backend");
    }
}
