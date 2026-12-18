package com.raisetimeline.backend.user;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface UserMapper {

    void insert(User user);

    Optional<User> findById(Long id);

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    Optional<UserProfileRow> findProfileByUsername(@Param("username") String username,
                                                    @Param("currentUserId") Long currentUserId);

    void updateProfile(@Param("id") Long id,
                       @Param("displayName") String displayName,
                       @Param("bio") String bio);

    void updateProfileImage(@Param("id") Long id, @Param("profileImageUrl") String profileImageUrl);

    java.util.List<UserSearchRow> search(@Param("q") String q,
                                         @Param("currentUserId") Long currentUserId);
}
