package edu.bjfu.senzhi.backend.module.identify.engine;

import edu.bjfu.senzhi.backend.module.identify.enums.IdentifyType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * 本地可复现模拟引擎。
 *
 * <p>设计要点：</p>
 * <ul>
 *   <li>不读取文件内容，也不访问数据库：以 fileId + identifyType 的 SHA-256 作为随机种子，
 *       因此同一文件反复识别得到同一组候选，演示与答辩时结果稳定可复现。</li>
 *   <li>四种识图类型与音频辨识均返回固定物种池中的候选，分值按种子生成；
 *       无人机计数按目标数量生成等量的矩形框。</li>
 *   <li>speciesId 暂为空：M2 的 bio_species 尚未建表，候选只带物种名与学名快照；
 *       待 M2 提供 SpeciesReadService 后再按学名回填真实 ID。</li>
 * </ul>
 */
@Component
public class MockRecognitionEngine implements RecognitionEngine {

    private static final String ENGINE_CODE = "MOCK";

    /** 动物候选池：中文名 + 学名。 */
    private static final String[][] ANIMAL_POOL = {
            {"大熊猫", "Ailuropoda melanoleuca"},
            {"朱鹮", "Nipponia nippon"},
            {"麋鹿", "Elaphurus davidianus"},
            {"褐马鸡", "Crossoptilon mantchuricum"},
            {"中华鬣羚", "Capricornis milneedwardsii"},
            {"白鹇", "Lophura nycthemera"},
            {"猕猴", "Macaca mulatta"},
            {"野猪", "Sus scrofa"}
    };

    /** 植物候选池。 */
    private static final String[][] PLANT_POOL = {
            {"银杏", "Ginkgo biloba"},
            {"水杉", "Metasequoia glyptostroboides"},
            {"珙桐", "Davidia involucrata"},
            {"金钱松", "Pseudolarix amabilis"},
            {"鹅掌楸", "Liriodendron chinense"},
            {"红豆杉", "Taxus wallichiana"},
            {"连香树", "Cercidiphyllum japonicum"},
            {"香果树", "Emmenopterys henryi"}
    };

    /** 鸟类候选池（用于声音辨识）。 */
    private static final String[][] BIRD_POOL = {
            {"大山雀", "Parus cinereus"},
            {"白头鹎", "Pycnonotus sinensis"},
            {"四声杜鹃", "Cuculus micropterus"},
            {"乌鸫", "Turdus mandarinus"},
            {"灰喜鹊", "Cyanopica cyanus"},
            {"珠颈斑鸠", "Spilopelia chinensis"},
            {"黑枕黄鹂", "Oriolus chinensis"},
            {"北红尾鸲", "Phoenicurus auroreus"}
    };

    @Override
    public String getCode() {
        return ENGINE_CODE;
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
        if (request.isSimulateFail()) {
            throw new RecognitionException("模拟识别失败：已触发演示失败分支");
        }
        IdentifyType type = IdentifyType.fromCode(request.getIdentifyType());
        if (type == null) {
            throw new RecognitionException("不支持的识别类型：" + request.getIdentifyType());
        }

        Random random = new Random(seedOf(request.getFileId(), type.getCode()));
        switch (type) {
            case DRONE_COUNT:
                return buildCountCandidates(request, random);
            case AUDIO:
                return buildAudioCandidates(random);
            case INDIVIDUAL:
                return buildIndividualCandidates(random);
            case ANIMAL:
                return buildSpeciesCandidates(ANIMAL_POOL, random);
            case PLANT:
            default:
                return buildSpeciesCandidates(PLANT_POOL, random);
        }
    }

    /** 物种识别：主候选 + 两个次候选，分值依次递减。 */
    private List<RecognitionCandidate> buildSpeciesCandidates(String[][] pool, Random random) {
        List<String[]> picked = pickDistinct(pool, 3, random);
        List<RecognitionCandidate> candidates = new ArrayList<>(picked.size());
        double top = 88.0 + random.nextDouble() * 11.0;
        for (int i = 0; i < picked.size(); i++) {
            RecognitionCandidate candidate = baseCandidate(picked.get(i));
            candidate.setScore(score(top - i * (3.5 + random.nextDouble() * 4.0)));
            candidates.add(candidate);
        }
        return candidates;
    }

    /** 个体比对：在动物池中选主候选，并给出可追溯的个体编号。 */
    private List<RecognitionCandidate> buildIndividualCandidates(Random random) {
        List<RecognitionCandidate> candidates = buildSpeciesCandidates(ANIMAL_POOL, random);
        RecognitionCandidate main = candidates.get(0);
        int number = 1 + random.nextInt(48);
        main.setIndividualCode(String.format(Locale.ROOT, "BJFU-%02d", number));
        return candidates;
    }

    /** 声音辨识：三种候选鸟，附带示意声谱说明，明确标注非真实模型输出。 */
    private List<RecognitionCandidate> buildAudioCandidates(Random random) {
        List<String[]> picked = pickDistinct(BIRD_POOL, 3, random);
        List<RecognitionCandidate> candidates = new ArrayList<>(picked.size());
        double top = 90.0 + random.nextDouble() * 8.5;
        int durationSec = 8 + random.nextInt(20);
        for (int i = 0; i < picked.size(); i++) {
            RecognitionCandidate candidate = baseCandidate(picked.get(i));
            candidate.setScore(score(top - i * (4.0 + random.nextDouble() * 5.0)));
            candidate.setExtraJson("{\"spectrogramSource\":\"MOCK\",\"durationSec\":" + durationSec
                    + ",\"note\":\"示意声谱，非真实模型输出\"}");
            candidates.add(candidate);
        }
        return candidates;
    }

    /**
     * 无人机计数：每个目标一行，带归一化矩形框；数量默认 3-10，可被请求的 targetCount 覆盖。
     * 计数场景不做物种判定，species 相关字段留空。
     */
    private List<RecognitionCandidate> buildCountCandidates(RecognitionRequest request, Random random)
            throws RecognitionException {
        int count = request.getTargetCount() != null ? request.getTargetCount() : 3 + random.nextInt(8);
        if (count < 1 || count > 100) {
            throw new RecognitionException("计数目标数量需在 1-100 之间");
        }
        List<RecognitionCandidate> candidates = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            RecognitionCandidate candidate = new RecognitionCandidate();
            candidate.setScore(score(70.0 + random.nextDouble() * 29.0));
            candidate.setBboxJson(bboxOf(random));
            candidates.add(candidate);
        }
        return candidates;
    }

    private String bboxOf(Random random) {
        double w = 0.04 + random.nextDouble() * 0.10;
        double h = 0.04 + random.nextDouble() * 0.10;
        double x = random.nextDouble() * (1.0 - w);
        double y = random.nextDouble() * (1.0 - h);
        return String.format(Locale.ROOT,
                "[{\"x\":%.4f,\"y\":%.4f,\"w\":%.4f,\"h\":%.4f}]", x, y, w, h);
    }

    private RecognitionCandidate baseCandidate(String[] fixture) {
        RecognitionCandidate candidate = new RecognitionCandidate();
        candidate.setSpeciesName(fixture[0]);
        candidate.setLatinName(fixture[1]);
        return candidate;
    }

    private List<String[]> pickDistinct(String[][] pool, int count, Random random) {
        List<String[]> copy = new ArrayList<>();
        Collections.addAll(copy, pool);
        Collections.shuffle(copy, random);
        return copy.subList(0, Math.min(count, copy.size()));
    }

    private BigDecimal score(double value) {
        double bounded = Math.max(0.0, Math.min(99.99, value));
        return BigDecimal.valueOf(bounded).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 以 fileId + 类型编码生成 64 位稳定种子（取 SHA-256 前 8 字节）。
     */
    private long seedOf(Long fileId, String typeCode) {
        String raw = fileId + ":" + typeCode;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            long seed = 0L;
            for (int i = 0; i < 8; i++) {
                seed = (seed << 8) | (bytes[i] & 0xFFL);
            }
            return seed;
        } catch (NoSuchAlgorithmException e) {
            // JDK 必然支持 SHA-256，这里只做兜底
            return raw.hashCode();
        }
    }
}
