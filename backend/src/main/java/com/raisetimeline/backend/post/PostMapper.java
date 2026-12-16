package com.raisetimeline.backend.post;

import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Optional;

@Mapper
public interface PostMapper {

    @Insert("INSERT INTO posts (user_id, content) VALUES (#{userId}, #{content})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Post post);

    @Select("""
            SELECT p.id, p.content, p.created_at, p.updated_at,
                   u.id          AS author_id,
                   u.username    AS author_username,
                   u.display_name AS author_display_name,
                   u.profile_image_url AS author_profile_image_url
            FROM posts p
            JOIN users u ON u.id = p.user_id
            WHERE p.id = #{id}
            """)
    Optional<PostRow> findById(Long id);

    @Select("SELECT user_id FROM posts WHERE id = #{id}")
    Long findOwnerById(Long id);

    @Select("""
            SELECT p.id, p.content, p.created_at, p.updated_at,
                   u.id          AS author_id,
                   u.username    AS author_username,
                   u.display_name AS author_display_name,
                   u.profile_image_url AS author_profile_image_url
            FROM posts p
            JOIN users u ON u.id = p.user_id
            ORDER BY p.created_at DESC
            LIMIT #{size} OFFSET #{offset}
            """)
    List<PostRow> findAllTimeline(@Param("size") int size, @Param("offset") int offset);

    @Select("""
            SELECT p.id, p.content, p.created_at, p.updated_at,
                   u.id          AS author_id,
                   u.username    AS author_username,
                   u.display_name AS author_display_name,
                   u.profile_image_url AS author_profile_image_url
            FROM posts p
            JOIN users u ON u.id = p.user_id
            WHERE p.user_id IN (SELECT following_id FROM follows WHERE follower_id = #{userId})
            ORDER BY p.created_at DESC
            LIMIT #{size} OFFSET #{offset}
            """)
    List<PostRow> findFollowingTimeline(@Param("userId") Long userId,
                                        @Param("size") int size,
                                        @Param("offset") int offset);

    @Update("UPDATE posts SET content = #{content}, updated_at = NOW() WHERE id = #{id}")
    void update(@Param("id") Long id, @Param("content") String content);

    @Delete("DELETE FROM posts WHERE id = #{id}")
    void delete(Long id);
}
