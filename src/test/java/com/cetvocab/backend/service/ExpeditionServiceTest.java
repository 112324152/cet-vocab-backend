package com.cetvocab.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.cetvocab.backend.mapper.ExpeditionRunMapper;
import com.cetvocab.backend.mapper.WordMapper;
import com.cetvocab.backend.model.ExpeditionAnswerRequest;
import com.cetvocab.backend.model.ExpeditionBlueprintDto;
import com.cetvocab.backend.model.ExpeditionRunRequest;
import com.cetvocab.backend.model.ExpeditionRunRow;
import com.cetvocab.backend.model.Word;
import com.cetvocab.backend.model.WordRow;

@ExtendWith(MockitoExtension.class)
class ExpeditionServiceTest {

    @Mock
    private WordMapper wordMapper;

    @Mock
    private WordService wordService;

    @Mock
    private ExpeditionRunMapper expeditionRunMapper;

    private ExpeditionService service;

    @BeforeEach
    void setUp() {
        service = new ExpeditionService(wordMapper, wordService, expeditionRunMapper);
    }

    @Test
    void blueprintTakesDueWordsFirstThenNewWords() {
        List<WordRow> due = new ArrayList<>();
        for (long id = 1; id <= 2; id++) due.add(row(id));
        List<WordRow> fresh = new ArrayList<>();
        for (long id = 3; id <= 16; id++) fresh.add(row(id));

        when(wordMapper.findDueWordRows(7L, 16)).thenReturn(due);
        when(wordMapper.findRandomNewRows(7L, 14)).thenReturn(fresh);
        when(wordService.toWord(any(WordRow.class))).thenAnswer(invocation -> toWord(invocation.getArgument(0)));

        ExpeditionBlueprintDto blueprint = service.blueprint(7L);

        assertEquals(16, blueprint.targets().size());
        assertEquals("due", blueprint.targets().get(0).source());
        assertEquals("due", blueprint.targets().get(1).source());
        assertEquals("new", blueprint.targets().get(2).source());
        verify(wordMapper, never()).findSoonestWordRows(anyLong(), anyInt());
    }

    @Test
    void blueprintFallsBackToSoonestReviewsWithoutDuplicates() {
        WordRow due = row(1);
        WordRow fresh = row(2);
        WordRow review1 = row(3);
        WordRow review2 = row(4);

        when(wordMapper.findDueWordRows(7L, 16)).thenReturn(List.of(due));
        when(wordMapper.findRandomNewRows(7L, 15)).thenReturn(List.of(fresh));
        when(wordMapper.findSoonestWordRows(eq(7L), anyInt()))
                .thenReturn(List.of(due, fresh, review1, review2));
        when(wordService.toWord(any(WordRow.class))).thenAnswer(invocation -> toWord(invocation.getArgument(0)));

        ExpeditionBlueprintDto blueprint = service.blueprint(7L);

        assertEquals(4, blueprint.targets().size());
        assertEquals(List.of("due", "new", "review", "review"),
                blueprint.targets().stream().map(item -> item.source()).toList());
        assertEquals(List.of(1L, 2L, 3L, 4L),
                blueprint.targets().stream().map(item -> item.id()).toList());
    }

    @Test
    void submitRunWritesFirstAttemptsToOriginalSrsAndStoresSummary() {
        when(expeditionRunMapper.countByClientRunId(7L, "run-1")).thenReturn(0L);
        when(wordMapper.findById(10L)).thenReturn(row(10));
        when(wordMapper.findById(11L)).thenReturn(row(11));
        when(expeditionRunMapper.findCompletedDates(7L)).thenReturn(List.of("2026-12-17"));
        when(expeditionRunMapper.countTotal(7L)).thenReturn(1L);
        when(expeditionRunMapper.countVictories(7L)).thenReturn(0L);
        when(expeditionRunMapper.findBestCleared(7L)).thenReturn(2);
        when(expeditionRunMapper.countToday(7L)).thenReturn(1L);
        when(expeditionRunMapper.sumQuestions(7L)).thenReturn(6L);
        when(expeditionRunMapper.sumFirstTryCorrect(7L)).thenReturn(1L);
        when(expeditionRunMapper.sumWordsReviewed(7L)).thenReturn(2L);
        when(expeditionRunMapper.findBestCombo(7L)).thenReturn(3);

        ExpeditionRunRequest request = new ExpeditionRunRequest(
                "run-1", 2, false, 0, 6, 1, 3,
                List.of(new ExpeditionAnswerRequest(10L, true), new ExpeditionAnswerRequest(11L, false)));

        var summary = service.submitRun(7L, request);

        verify(wordService).markState(7L, 10L, "known");
        verify(wordService).markState(7L, 11L, "unknown");
        ArgumentCaptor<ExpeditionRunRow> captor = ArgumentCaptor.forClass(ExpeditionRunRow.class);
        verify(expeditionRunMapper).insert(captor.capture());
        ExpeditionRunRow inserted = captor.getValue();
        assertEquals(7L, inserted.getUserId());
        assertEquals("run-1", inserted.getClientRunId());
        assertEquals(2, inserted.getCleared());
        assertFalse(inserted.isVictory());
        assertEquals(2, inserted.getWordsReviewed());
        assertEquals(1, inserted.getFirstTryCorrect());
        assertEquals(3, inserted.getMaxCombo());
        assertEquals(1L, summary.totalRuns());
        assertEquals(1, summary.currentStreak());
        assertEquals(1, summary.bestStreak());
        assertEquals(2L, summary.wordsReviewed());
        assertEquals(3, summary.bestCombo());
    }

    @Test
    void duplicateClientRunIdIsIdempotent() {
        when(expeditionRunMapper.countByClientRunId(7L, "run-1")).thenReturn(1L);

        ExpeditionRunRequest request = new ExpeditionRunRequest(
                "run-1", 3, true, 21, 14, 1, 7,
                List.of(new ExpeditionAnswerRequest(10L, true)));

        service.submitRun(7L, request);

        verifyNoInteractions(wordMapper);
        verify(wordService, never()).markState(anyLong(), anyLong(), anyString());
        verify(expeditionRunMapper, never()).insert(any(ExpeditionRunRow.class));
    }

    @Test
    void rejectsInconsistentOrDuplicateResults() {
        ExpeditionRunRequest badVictory = new ExpeditionRunRequest(
                "run-1", 2, true, 10, 6, 1, 2,
                List.of(new ExpeditionAnswerRequest(10L, true)));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.submitRun(7L, badVictory));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        ExpeditionRunRequest duplicate = new ExpeditionRunRequest(
                "run-2", 1, false, 0, 4, 1, 1,
                List.of(new ExpeditionAnswerRequest(10L, true), new ExpeditionAnswerRequest(10L, false)));
        assertThrows(ResponseStatusException.class, () -> service.submitRun(7L, duplicate));

        ExpeditionRunRequest tooManyCorrect = new ExpeditionRunRequest(
                "run-3", 1, false, 0, 4, 3, 1,
                List.of(new ExpeditionAnswerRequest(10L, true)));
        assertThrows(ResponseStatusException.class, () -> service.submitRun(7L, tooManyCorrect));
    }

    @Test
    void calculatesCurrentAndBestStreaks() {
        LocalDate today = LocalDate.of(2026, 12, 17);
        List<LocalDate> dates = List.of(
                today.minusDays(9), today.minusDays(8), today.minusDays(7),
                today.minusDays(3), today.minusDays(2), today.minusDays(1),
                today.minusDays(0)
        );

        assertEquals(4, ExpeditionService.currentStreak(dates, today));
        assertEquals(4, ExpeditionService.bestStreak(dates));
        assertTrue(ExpeditionService.currentStreak(List.of(today.minusDays(1)), today) == 1);
        assertEquals(0, ExpeditionService.currentStreak(List.of(today.minusDays(2)), today));
    }

    private static WordRow row(long id) {
        WordRow row = new WordRow();
        row.setId(id);
        row.setText("word" + id);
        row.setPhonetic("phonetic" + id);
        row.setMeanings("[\"meaning " + id + "\"]");
        row.setExample("");
        row.setLevel("CET4,CET6");
        return row;
    }

    private static Word toWord(WordRow row) {
        return new Word(row.getId(), row.getText(), row.getPhonetic(),
                List.of("meaning " + row.getId()), row.getExample(), row.getLevel());
    }
}
