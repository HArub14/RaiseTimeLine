package com.raisetimeline.backend.post;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface PostMapper {

    void insert(Post post);

    Optional<PostRow> findById(@Param("id") Long id, @Param("userId") Long userId);

    Long findOwnerById(Long id);

    List<PostRow> findAllTimeline(@Param("userId") Long userId,
                                  @Param("size") int size,
                                  @Param("offset") int offset);

    List<PostRow> findFollowingTimeline(@Param("userId") Long userId,
                                        @Param("size") int size,
                                        @Param("offset") int offset);

    List<PostRow> findByUserId(@Param("profileUserId") Long profileUserId,
                               @Param("userId") Long userId,
                               @Param("size") int size,
                               @Param("offset") int offset);

    int countByUserId(Long profileUserId);

    void update(@Param("id") Long id, @Param("content") String content);

    void delete(Long id);
}
