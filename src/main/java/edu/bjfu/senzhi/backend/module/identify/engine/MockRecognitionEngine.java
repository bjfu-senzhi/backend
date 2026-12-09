package edu.bjfu.senzhi.backend.module.identify.engine;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 模拟识别引擎：不调用真实模型，也不读文件内容。
 *
 * <p>规则只有一条：用 fileId 对候选池长度取模，决定从池子的第几个物种开始取 3 个候选。
 * 所以同一个 fileId 每次识别都得到同一组候选，答辩时结果稳定、可复现。</p>
 */
@Component
public class MockRecognitionEngine implements RecognitionEngine {

    /** 三个候选的固定分值，从高到低。 */
    private static final double[] SCORES = {95.0, 88.5, 81.0};

    /** 动物候选池：中文名 + 学名。 */
    private static final String[][] ANIMALS = {
            {"大熊猫", "Ailuropoda melanoleuca"},
            {"朱鹮", "Nipponia nippon"},
            {"麋鹿", "Elaphurus davidianus"},
            {"褐马鸡", "Crossoptilon mantchuricum"},
            {"中华鬣羚", "Capricornis milneedwardsii"},
            {"白鹇", "Lophura nycthemera"}
    };

    /** 植物候选池。 */
    private static final String[][] PLANTS = {
            {"银杏", "Ginkgo biloba"},
            {"水杉", "Metasequoia glyptostroboides"},
            {"珙桐", "Davidia involucrata"},
            {"金钱松", "Pseudolarix amabilis"},
            {"鹅掌楸", "Liriodendron chinense"},
            {"红豆杉", "Taxus wallichiana"}
    };

    /** 鸟类候选池（声音辨识用）。 */
    private static final String[][] BIRDS = {
            {"大山雀", "Parus cinereus"},
            {"白头鹎", "Pycnonotus sinensis"},
            {"乌鸫", "Turdus mandarinus"},
            {"灰喜鹊", "Cyanopica cyanus"},
            {"珠颈斑鸠", "Spilopelia chinensis"},
            {"黑枕黄鹂", "Oriolus chinensis"}
    };

    @Override
    public String getCode() {
        return "MOCK";
    }

    @Override
    public boolean isMock() {
        return true;
    }

    @Override
    public List<RecognitionCandidate> recognize(RecognitionRequest request) throws RecognitionException {
        if (request == null || request.getFileId() == null) {
            throw new RecognitionException("识别缺少文件ID");
        }
        // 演示用：人为制造一次失败，方便展示 FAILED 状态和重试
        if (request.isSimulateFail()) {
            throw new RecognitionException("模拟识别失败：已触发演示失败分支");
        }
        if ("DRONE_COUNT".equals(request.getIdentifyType())) {
            return droneCount(request);
        }

        String[][] pool = poolOf(request.getIdentifyType());
        // 关键一行：fileId 决定从哪个物种开始取
        int start = (int) (Math.abs(request.getFileId()) % pool.length);
        List<RecognitionCandidate> candidates = new ArrayList<>(3);
        for (int i = 0; i < 3; i++) {
            String[] species = pool[(start + i) % pool.length];
            RecognitionCandidate candidate = new RecognitionCandidate();
            candidate.setSpeciesName(species[0]);
            candidate.setLatinName(species[1]);
            candidate.setScore(BigDecimal.valueOf(SCORES[i]));
            if ("INDIVIDUAL".equals(request.getIdentifyType()) && i == 0) {
                candidate.setIndividualCode("BJFU-" + (request.getFileId() % 50 + 1));
            }
            if ("AUDIO".equals(request.getIdentifyType())) {
                candidate.setExtraJson("{\"durationSec\":12,\"note\":\"示意声谱，非真实模型输出\"}");
            }
            candidates.add(candidate);
        }
        return candidates;
    }

    /** 选候选池：音频用鸟、动物用兽、其余（植物/个体比对）用植物与动物。 */
    private String[][] poolOf(String identifyType) {
        if ("AUDIO".equals(identifyType)) {
            return BIRDS;
        }
        if ("ANIMAL".equals(identifyType)) {
            return ANIMALS;
        }
        return PLANTS;
    }

    /**
     * 无人机计数：返回 count 个矩形框。
     * 这里不做任何图像处理，框的位置按序号摆成网格，只用于演示“计数结果”的结构。
     */
    private List<RecognitionCandidate> droneCount(RecognitionRequest request) throws RecognitionException {
        int count = request.getTargetCount() == null ? 5 : request.getTargetCount();
        if (count < 1 || count > 100) {
            throw new RecognitionException("计数目标数量需在 1-100 之间");
        }
        List<RecognitionCandidate> candidates = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            RecognitionCandidate candidate = new RecognitionCandidate();
            candidate.setScore(BigDecimal.valueOf(80.0));
            candidate.setBboxJson("[{\"x\":" + (i % 5) * 20 + ",\"y\":" + (i / 5) * 20 + ",\"w\":20,\"h\":20}]");
            candidates.add(candidate);
        }
        return candidates;
    }
}
