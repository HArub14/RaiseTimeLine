package com.raisetimeline.backend.comment;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface CommentMapper {

    void insert(Comment comment);

    Optional<CommentRow> findById(Long id);

    Long findOwnerById(Long id);

    List<CommentRow> findByPostId(@Param("postId") Long postId,
                                  @Param("size") int size,
                                  @Param("offset") int offset);

    long countByPostId(Long postId);

    void delete(Long id);
}
