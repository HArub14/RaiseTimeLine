package com.raisetimeline.backend.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis の Mapper スキャン設定。
 * <p>
 * アプリケーションクラスに @MapperScan を付けると @WebMvcTest などのスライステストでも
 * Mapper の登録が走って失敗するため、スライステストが読み込まない @Configuration に分離している。
 */
@Configuration
@MapperScan("com.raisetimeline.backend")
public class MyBatisConfig {
}
