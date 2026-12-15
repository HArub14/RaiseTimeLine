package com.raisetimeline.backend.user;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

import java.util.Optional;

@Mapper
public interface UserMapper {

    @Select("SELECT * FROM users WHERE id = #{id}")
    Optional<User> findById(Long id);

    @Select("SELECT * FROM users WHERE email = #{email}")
    Optional<User> findByEmail(String email);

    @Select("SELECT * FROM users WHERE username = #{username}")
    Optional<User> findByUsername(String username);

    @Insert("""
            INSERT INTO users (username, email, password_hash, display_name)
            VALUES (#{username}, #{email}, #{passwordHash}, #{displayName})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(User user);
}
