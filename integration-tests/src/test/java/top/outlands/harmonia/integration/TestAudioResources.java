package top.outlands.harmonia.integration;

import top.outlands.harmonia.api.resource.AudioResourceResolver;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Base64;
import java.util.Map;

final class TestAudioResources {
    private TestAudioResources() {
    }

    static byte[] wavMono16(int frames, int sampleRate) {
        int dataSize = frames * 2;
        var output = new java.io.ByteArrayOutputStream();
        try {
            output.write("RIFF".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            output.write(intBytes(36 + dataSize, ByteOrder.LITTLE_ENDIAN));
            output.write("WAVE".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            output.write("fmt ".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            output.write(intBytes(16, ByteOrder.LITTLE_ENDIAN));
            output.write(shortBytes((short) 1, ByteOrder.LITTLE_ENDIAN));
            output.write(shortBytes((short) 1, ByteOrder.LITTLE_ENDIAN));
            output.write(intBytes(sampleRate, ByteOrder.LITTLE_ENDIAN));
            output.write(intBytes(sampleRate * 2, ByteOrder.LITTLE_ENDIAN));
            output.write(shortBytes((short) 2, ByteOrder.LITTLE_ENDIAN));
            output.write(shortBytes((short) 16, ByteOrder.LITTLE_ENDIAN));
            output.write("data".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            output.write(intBytes(dataSize, ByteOrder.LITTLE_ENDIAN));
            var pcm = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < frames; i++) {
                double time = i / (double) sampleRate;
                pcm.putShort((short) (Math.sin(2.0D * Math.PI * 440.0D * time) * 12_000.0D));
            }
            output.write(pcm.array());
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static byte[] oggTone() throws IOException {
        try (InputStream input = TestAudioResources.class.getResourceAsStream("/audio/test-tone.ogg.b64")) {
            if (input == null) {
                throw new IOException("Missing test-tone.ogg.b64");
            }
            String encoded = new String(input.readAllBytes(), java.nio.charset.StandardCharsets.US_ASCII)
                    .replaceAll("\\s", "");
            return Base64.getDecoder().decode(encoded);
        }
    }

    static AudioResourceResolver resolver(Map<String, byte[]> resources) {
        return key -> {
            byte[] data = resources.get(key.path());
            if (data == null) {
                throw new IOException("Missing resource " + key);
            }
            return new ByteArrayInputStream(data);
        };
    }

    private static byte[] intBytes(int value, ByteOrder order) {
        return ByteBuffer.allocate(4).order(order).putInt(value).array();
    }

    private static byte[] shortBytes(short value, ByteOrder order) {
        return ByteBuffer.allocate(2).order(order).putShort(value).array();
    }
}
