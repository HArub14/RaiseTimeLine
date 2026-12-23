package com.raisetimeline.backend.support;

import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import java.lang.annotation.*;

/**
 * Mapper（SQL）テスト用のメタアノテーション。
 * <p>
 * application-test.yml のインメモリ H2（PostgreSQL モード）を使い、Flyway の実マイグレーションを適用する。
 * 各テストはトランザクション内で実行され、終了時にロールバックされる。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
public @interface MapperTest {
}
