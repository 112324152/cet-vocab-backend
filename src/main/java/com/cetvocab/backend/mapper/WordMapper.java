package com.cetvocab.backend.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.cetvocab.backend.model.WordRow;

@Mapper
public interface WordMapper {

    @Select("SELECT id, text, phonetic, meanings, example, level FROM word ORDER BY id")
    List<WordRow> findAll();

    @Select("SELECT id, text, phonetic, meanings, example, level FROM word WHERE id = #{id}")
    WordRow findById(@Param("id") Long id);

    @Select("SELECT w.id FROM word w "
            + "LEFT JOIN word_state ws ON ws.word_id = w.id AND ws.user_id = #{userId} "
            + "WHERE ws.word_id IS NULL AND w.id <> #{excludeId} "
            + "ORDER BY RAND() LIMIT 1")
    Long findRandomNew(@Param("userId") Long userId, @Param("excludeId") Long excludeId);

    @Select("SELECT w.id, w.text, w.phonetic, w.meanings, w.example, w.level "
            + "FROM word w "
            + "LEFT JOIN word_state ws ON ws.word_id = w.id AND ws.user_id = #{userId} "
            + "WHERE ws.word_id IS NULL "
            + "ORDER BY RAND() LIMIT #{limit}")
    List<WordRow> findRandomNewRows(@Param("userId") Long userId, @Param("limit") int limit);

    @Select("SELECT w.id, w.text, w.phonetic, w.meanings, w.example, w.level "
            + "FROM word w JOIN word_state ws ON ws.word_id = w.id "
            + "WHERE ws.user_id = #{userId} AND ws.next_review_at <= NOW() "
            + "ORDER BY ws.next_review_at ASC, ws.word_id ASC LIMIT #{limit}")
    List<WordRow> findDueWordRows(@Param("userId") Long userId, @Param("limit") int limit);

    @Select("SELECT w.id, w.text, w.phonetic, w.meanings, w.example, w.level "
            + "FROM word w JOIN word_state ws ON ws.word_id = w.id "
            + "WHERE ws.user_id = #{userId} "
            + "ORDER BY ws.next_review_at ASC, ws.word_id ASC LIMIT #{limit}")
    List<WordRow> findSoonestWordRows(@Param("userId") Long userId, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM word")
    long countTotal();
}
