package top.outlands.harmonia.core.resource;

import top.outlands.harmonia.api.AudioException;
import top.outlands.harmonia.api.audio.AudioBuffer;
import top.outlands.harmonia.api.audio.AudioBufferId;
import top.outlands.harmonia.api.resource.AudioResourceKey;
import top.outlands.harmonia.api.resource.AudioResourceResolver;
import top.outlands.harmonia.codec.DecoderRegistry;
import top.outlands.harmonia.spi.codec.DecodedStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicLong;

public final class AudioResourceRepository {
    private final AudioResourceResolver resolver;
    private final DecoderRegistry decoderRegistry;
    private final AtomicLong bufferIds = new AtomicLong();

    public AudioResourceRepository(AudioResourceResolver resolver, DecoderRegistry decoderRegistry) {
        this.resolver = resolver;
        this.decoderRegistry = decoderRegistry;
    }

    public AudioBuffer load(AudioResourceKey key) throws IOException {
        try (DecodedStream stream = openStream(key)) {
            var output = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            while ((read = stream.read(chunk, 0, chunk.length)) != -1) {
                if (read > 0) {
                    output.write(chunk, 0, read);
                }
            }
            return new AudioBuffer(
                    new AudioBufferId(bufferIds.incrementAndGet()),
                    stream.format(),
                    output.toByteArray()
            );
        } catch (AudioException e) {
            throw e;
        } catch (IOException e) {
            throw new AudioException("Failed to load audio resource " + key, e);
        }
    }

    public DecodedStream openStream(AudioResourceKey key) throws IOException {
        try (InputStream input = resolver.resolve(key)) {
            return decoderRegistry.find(key).decode(input);
        } catch (AudioException e) {
            throw e;
        } catch (IOException e) {
            throw new AudioException("Failed to open audio resource " + key, e);
        }
    }
}
