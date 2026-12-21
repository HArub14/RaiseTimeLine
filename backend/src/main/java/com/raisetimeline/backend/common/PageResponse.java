package com.raisetimeline.backend.common;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record PageResponse<T>(
        @Schema(description = "取得した要素")
        List<T> content,
        @Schema(description = "ページ番号（0 始まり）", example = "0")
        int page,
        @Schema(description = "1 ページの件数", example = "20")
        int size,
        @Schema(description = "次のページがあるか")
        boolean hasNext
) {}
