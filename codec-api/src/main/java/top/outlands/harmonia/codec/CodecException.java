package top.outlands.harmonia.codec;

import top.outlands.harmonia.api.AudioException;

public class CodecException extends AudioException {
    public CodecException(String message) {
        super(message);
    }

    public CodecException(String message, Throwable cause) {
        super(message, cause);
    }
}
