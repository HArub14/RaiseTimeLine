package com.raisetimeline.backend.follow;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FollowMapper {

    void insert(@Param("followerId") Long followerId, @Param("followingId") Long followingId);

    void delete(@Param("followerId") Long followerId, @Param("followingId") Long followingId);

    boolean exists(@Param("followerId") Long followerId, @Param("followingId") Long followingId);

    long countFollowers(Long userId);

    List<FollowUserRow> findFollowing(@Param("userId") Long userId, @Param("currentUserId") Long currentUserId);

    List<FollowUserRow> findFollowers(@Param("userId") Long userId, @Param("currentUserId") Long currentUserId);
}
