package com.raisetimeline.backend.comment;

import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Optional;

@Mapper
public interface CommentMapper {

    @Insert("INSERT INTO comments (post_id, user_id, content) VALUES (#{postId}, #{userId}, #{content})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Comment comment);

    @Select("""
            SELECT c.id, c.content, c.created_at,
                   u.id           AS author_id,
                   u.username     AS author_username,
                   u.display_name AS author_display_name,
                   u.profile_image_url AS author_profile_image_url
            FROM comments c
            JOIN users u ON u.id = c.user_id
            WHERE c.id = #{id}
            """)
    Optional<CommentRow> findById(Long id);

    @Select("SELECT user_id FROM comments WHERE id = #{id}")
    Long findOwnerById(Long id);

    @Select("""
            SELECT c.id, c.content, c.created_at,
                   u.id           AS author_id,
                   u.username     AS author_username,
                   u.display_name AS author_display_name,
                   u.profile_image_url AS author_profile_image_url
            FROM comments c
            JOIN users u ON u.id = c.user_id
            WHERE c.post_id = #{postId}
            ORDER BY c.created_at ASC
            LIMIT #{size} OFFSET #{offset}
            """)
    List<CommentRow> findByPostId(@Param("postId") Long postId,
                                  @Param("size") int size,
                                  @Param("offset") int offset);

    @Select("SELECT COUNT(*) FROM comments WHERE post_id = #{postId}")
    long countByPostId(Long postId);

    @Delete("DELETE FROM comments WHERE id = #{id}")
    void delete(Long id);
}
