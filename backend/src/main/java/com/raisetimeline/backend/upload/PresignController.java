package com.raisetimeline.backend.upload;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.raisetimeline.backend.upload.dto.PresignRequest;
import com.raisetimeline.backend.upload.dto.PresignResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "アップロード", description = "画像アップロード")
@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class PresignController {

    private final PresignService presignService;

    @Operation(summary = "アップロード用 URL 取得", description = "返された uploadUrl に画像を PUT し、投稿やプロフィールには imageUrl を指定します。")
    @PostMapping("/presign")
    public ResponseEntity<PresignResponse> presign(@Valid @RequestBody PresignRequest request) {
        PresignService.PresignResult result = presignService.presign(
                request.folder(), request.fileName(), request.contentType()
        );
        return ResponseEntity.ok(new PresignResponse(result.uploadUrl(), result.imageUrl()));
    }
}
