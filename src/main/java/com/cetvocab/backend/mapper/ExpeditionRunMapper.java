package com.cetvocab.backend.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.cetvocab.backend.model.ExpeditionRunRow;

@Mapper
public interface ExpeditionRunMapper {

    @Insert("INSERT INTO expedition_run (user_id, client_run_id, cleared, victory, "
            + "hp_remaining, questions, first_try_correct, words_reviewed, max_combo) "
            + "VALUES (#{userId}, #{clientRunId}, #{cleared}, #{victory}, "
            + "#{hpRemaining}, #{questions}, #{firstTryCorrect}, #{wordsReviewed}, #{maxCombo})")
    void insert(ExpeditionRunRow row);

    @Select("SELECT COUNT(*) FROM expedition_run "
            + "WHERE user_id = #{userId} AND client_run_id = #{clientRunId}")
    long countByClientRunId(@Param("userId") Long userId,
                            @Param("clientRunId") String clientRunId);

    @Select("SELECT COUNT(*) FROM expedition_run WHERE user_id = #{userId}")
    long countTotal(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM expedition_run WHERE user_id = #{userId} AND victory = 1")
    long countVictories(@Param("userId") Long userId);

    @Select("SELECT COALESCE(MAX(cleared), 0) FROM expedition_run WHERE user_id = #{userId}")
    int findBestCleared(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM expedition_run "
            + "WHERE user_id = #{userId} AND DATE(completed_at) = CURDATE()")
    long countToday(@Param("userId") Long userId);

    @Select("SELECT COALESCE(SUM(questions), 0) FROM expedition_run WHERE user_id = #{userId}")
    long sumQuestions(@Param("userId") Long userId);

    @Select("SELECT COALESCE(SUM(first_try_correct), 0) FROM expedition_run WHERE user_id = #{userId}")
    long sumFirstTryCorrect(@Param("userId") Long userId);

    @Select("SELECT COALESCE(SUM(words_reviewed), 0) FROM expedition_run WHERE user_id = #{userId}")
    long sumWordsReviewed(@Param("userId") Long userId);

    @Select("SELECT COALESCE(MAX(max_combo), 0) FROM expedition_run WHERE user_id = #{userId}")
    int findBestCombo(@Param("userId") Long userId);

    @Select("SELECT DISTINCT DATE_FORMAT(completed_at, '%Y-%m-%d') AS run_day "
            + "FROM expedition_run WHERE user_id = #{userId} ORDER BY run_day ASC")
    List<String> findCompletedDates(@Param("userId") Long userId);
}
