package com.raisetimeline.backend.upload;

import com.raisetimeline.backend.upload.dto.PresignRequest;
import com.raisetimeline.backend.upload.dto.PresignResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class PresignController {

    private final PresignService presignService;

    @PostMapping("/presign")
    public ResponseEntity<PresignResponse> presign(@Valid @RequestBody PresignRequest request) {
        PresignService.PresignResult result = presignService.presign(
                request.folder(), request.fileName(), request.contentType()
        );
        return ResponseEntity.ok(new PresignResponse(result.uploadUrl(), result.imageUrl()));
    }
}
