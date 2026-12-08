package edu.bjfu.senzhi.backend.module.identify.engine;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 模拟识别引擎的单元测试：不连数据库、不起 Spring，只验证“可复现”的规则。
 */
class MockRecognitionEngineTest {

    private final MockRecognitionEngine engine = new MockRecognitionEngine();

    @Test
    void 同一个文件每次识别结果相同() throws Exception {
        List<RecognitionCandidate> first = engine.recognize(request(101L, "PLANT"));
        List<RecognitionCandidate> second = engine.recognize(request(101L, "PLANT"));

        assertEquals(3, first.size(), "默认返回 3 个候选");
        assertEquals(first.get(0).getSpeciesName(), second.get(0).getSpeciesName());
        assertEquals(first.get(1).getSpeciesName(), second.get(1).getSpeciesName());
        assertEquals(0, first.get(0).getScore().compareTo(second.get(0).getScore()));
    }

    @Test
    void 音频走鸟类候选池() throws Exception {
        List<RecognitionCandidate> candidates = engine.recognize(request(104L, "AUDIO"));

        assertEquals(3, candidates.size());
        assertNotNull(candidates.get(0).getExtraJson(), "音频候选带声谱说明");
        assertTrue(candidates.get(0).getSpeciesName().matches("大山雀|白头鹎|乌鸫|灰喜鹊|珠颈斑鸠|黑枕黄鹂"));
    }

    @Test
    void 演示失败分支抛出异常() {
        RecognitionRequest request = request(105L, "ANIMAL");
        request.setSimulateFail(true);

        RecognitionException ex = assertThrows(RecognitionException.class, () -> engine.recognize(request));
        assertTrue(ex.getMessage().contains("模拟识别失败"));
    }

    @Test
    void 无人机计数按目标数量返回矩形框() throws Exception {
        RecognitionRequest request = request(103L, "DRONE_COUNT");
        request.setTargetCount(4);

        List<RecognitionCandidate> candidates = engine.recognize(request);
        assertEquals(4, candidates.size());
        assertTrue(candidates.get(0).getBboxJson().startsWith("[{\"x\":0"));
    }

    @Test
    void 计数目标数量越界时报错() {
        RecognitionRequest request = request(103L, "DRONE_COUNT");
        request.setTargetCount(0);

        assertThrows(RecognitionException.class, () -> engine.recognize(request));
    }

    private RecognitionRequest request(Long fileId, String identifyType) {
        RecognitionRequest request = new RecognitionRequest();
        request.setFileId(fileId);
        request.setIdentifyType(identifyType);
        return request;
    }
}
