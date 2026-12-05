package edu.bjfu.senzhi.backend.module.identify.engine;

/**
 * 识别引擎异常。
 *
 * <p>只承载可以安全返回前端的摘要信息，禁止把外部接口的完整报文或密钥写进 message。</p>
 */
public class RecognitionException extends Exception {

    private static final long serialVersionUID = 1L;

    public RecognitionException(String message) {
        super(message);
    }

    public RecognitionException(String message, Throwable cause) {
        super(message, cause);
    }
}
