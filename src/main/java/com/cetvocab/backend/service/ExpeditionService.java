package com.cetvocab.backend.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.cetvocab.backend.mapper.ExpeditionRunMapper;
import com.cetvocab.backend.mapper.WordMapper;
import com.cetvocab.backend.model.ExpeditionAnswerRequest;
import com.cetvocab.backend.model.ExpeditionBlueprintDto;
import com.cetvocab.backend.model.ExpeditionRunRequest;
import com.cetvocab.backend.model.ExpeditionRunRow;
import com.cetvocab.backend.model.ExpeditionSummaryDto;
import com.cetvocab.backend.model.ExpeditionWordDto;
import com.cetvocab.backend.model.Word;
import com.cetvocab.backend.model.WordRow;

@Service
public class ExpeditionService {

    public static final int TARGET_COUNT = 16;
    private static final int REVIEW_CANDIDATE_LIMIT = 128;
    private static final int MAX_WORD_RESULTS = 64;

    private final WordMapper wordMapper;
    private final WordService wordService;
    private final ExpeditionRunMapper expeditionRunMapper;

    public ExpeditionService(WordMapper wordMapper,
                             WordService wordService,
                             ExpeditionRunMapper expeditionRunMapper) {
        this.wordMapper = wordMapper;
        this.wordService = wordService;
        this.expeditionRunMapper = expeditionRunMapper;
    }

    public ExpeditionBlueprintDto blueprint(Long userId) {
        List<ExpeditionWordDto> targets = new ArrayList<>();
        Set<Long> selectedIds = new HashSet<>();

        addTargets(targets, selectedIds, wordMapper.findDueWordRows(userId, TARGET_COUNT), "due");

        int remaining = TARGET_COUNT - targets.size();
        if (remaining > 0) {
            addTargets(targets, selectedIds,
                    wordMapper.findRandomNewRows(userId, remaining), "new");
        }

        remaining = TARGET_COUNT - targets.size();
        if (remaining > 0) {
            List<WordRow> soonest = wordMapper.findSoonestWordRows(userId, REVIEW_CANDIDATE_LIMIT);
            for (WordRow row : soonest) {
                if (remaining == 0) break;
                if (selectedIds.add(row.getId())) {
                    targets.add(toDto(row, "review"));
                    remaining--;
                }
            }
        }

        if (targets.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "词库为空，无法开启远征");
        }
        return new ExpeditionBlueprintDto(targets);
    }

    @Transactional
    public ExpeditionSummaryDto submitRun(Long userId, ExpeditionRunRequest request) {
        validate(request);

        // 同一个 clientRunId 的重试是幂等的：不重复写入复习记录，也不重复计入统计。
        if (expeditionRunMapper.countByClientRunId(userId, request.clientRunId()) > 0) {
            return summary(userId);
        }

        List<ExpeditionAnswerRequest> results = request.wordResults();
        for (ExpeditionAnswerRequest answer : results) {
            if (wordMapper.findById(answer.wordId()) == null) {
                throw badRequest("包含不存在的单词: " + answer.wordId());
            }
        }

        // 每个词只把本局第一次作答写回原有 SM-2 进度；
        // 同一局里的“回响”重答只影响战斗，不会重复推进或重置复习间隔。
        for (ExpeditionAnswerRequest answer : results) {
            wordService.markState(userId, answer.wordId(), answer.known() ? "known" : "unknown");
        }

        ExpeditionRunRow row = new ExpeditionRunRow();
        row.setUserId(userId);
        row.setClientRunId(request.clientRunId());
        row.setCleared(request.cleared());
        row.setVictory(request.victory());
        row.setHpRemaining(request.hpRemaining());
        row.setQuestions(request.questions());
        row.setFirstTryCorrect(request.firstTryCorrect());
        row.setWordsReviewed(results.size());
        row.setMaxCombo(request.maxCombo());
        expeditionRunMapper.insert(row);

        return summary(userId);
    }

    public ExpeditionSummaryDto summary(Long userId) {
        List<LocalDate> dates = expeditionRunMapper.findCompletedDates(userId).stream()
                .map(LocalDate::parse)
                .sorted()
                .toList();

        return new ExpeditionSummaryDto(
                expeditionRunMapper.countTotal(userId),
                expeditionRunMapper.countVictories(userId),
                expeditionRunMapper.findBestCleared(userId),
                expeditionRunMapper.countToday(userId),
                currentStreak(dates, LocalDate.now()),
                bestStreak(dates),
                expeditionRunMapper.sumQuestions(userId),
                expeditionRunMapper.sumFirstTryCorrect(userId),
                expeditionRunMapper.sumWordsReviewed(userId),
                expeditionRunMapper.findBestCombo(userId)
        );
    }

    private void addTargets(List<ExpeditionWordDto> targets,
                            Set<Long> selectedIds,
                            List<WordRow> rows,
                            String source) {
        for (WordRow row : rows) {
            if (targets.size() >= TARGET_COUNT) break;
            if (selectedIds.add(row.getId())) {
                targets.add(toDto(row, source));
            }
        }
    }

    private ExpeditionWordDto toDto(WordRow row, String source) {
        Word word = wordService.toWord(row);
        return new ExpeditionWordDto(
                word.getId(),
                word.getText(),
                word.getPhonetic(),
                word.getMeanings(),
                word.getExample(),
                word.getLevel(),
                source
        );
    }

    private void validate(ExpeditionRunRequest request) {
        if (request == null) {
            throw badRequest("请求不能为空");
        }

        String clientRunId = request.clientRunId();
        if (clientRunId == null || clientRunId.isBlank() || clientRunId.length() > 64) {
            throw badRequest("clientRunId 不合法");
        }
        if (request.cleared() < 0 || request.cleared() > 3) {
            throw badRequest("cleared 必须在 0 到 3 之间");
        }
        if (request.victory() && request.cleared() != 3) {
            throw badRequest("胜利时必须通过全部三境");
        }
        if (!request.victory() && request.cleared() >= 3) {
            throw badRequest("失败时不能已通过全部三境");
        }
        if (request.hpRemaining() < 0 || request.hpRemaining() > 100) {
            throw badRequest("hpRemaining 不合法");
        }
        if (request.victory() && request.hpRemaining() <= 0) {
            throw badRequest("胜利时必须保留生命值");
        }
        if (!request.victory() && request.hpRemaining() != 0) {
            throw badRequest("失败时生命值应为 0");
        }
        if (request.questions() < 1 || request.questions() > 1000) {
            throw badRequest("questions 不合法");
        }
        if (request.maxCombo() < 0 || request.maxCombo() > request.questions()) {
            throw badRequest("maxCombo 不合法");
        }

        List<ExpeditionAnswerRequest> results = request.wordResults();
        if (results == null || results.isEmpty() || results.size() > MAX_WORD_RESULTS) {
            throw badRequest("wordResults 数量不合法");
        }
        if (request.questions() < results.size()) {
            throw badRequest("题目数量与作答结果不一致");
        }
        if (request.firstTryCorrect() < 0 || request.firstTryCorrect() > results.size()) {
            throw badRequest("firstTryCorrect 不合法");
        }

        Set<Long> ids = new LinkedHashSet<>();
        for (ExpeditionAnswerRequest answer : results) {
            if (answer == null || answer.wordId() == null || answer.known() == null) {
                throw badRequest("wordResults 包含不完整的条目");
            }
            if (!ids.add(answer.wordId())) {
                throw badRequest("wordResults 不能包含重复单词");
            }
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    static int currentStreak(List<LocalDate> dates, LocalDate today) {
        Set<LocalDate> set = new HashSet<>(dates);
        LocalDate cursor = today;
        if (!set.contains(cursor)) {
            cursor = cursor.minusDays(1);
        }
        int streak = 0;
        while (set.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    static int bestStreak(List<LocalDate> dates) {
        int best = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate date : dates) {
            if (previous != null && date.equals(previous.plusDays(1))) {
                run++;
            } else {
                run = 1;
            }
            best = Math.max(best, run);
            previous = date;
        }
        return best;
    }
}
