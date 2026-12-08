package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.service.FileStorageService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/uploads")
public class UploadController {

    private final FileStorageService fileStorageService;

    public UploadController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @PostMapping(value = "/team-logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadTeamLogo(@RequestParam("file") MultipartFile file) {
        String url = fileStorageService.storeImage(file, "teams");
        return ResponseEntity.ok(ApiResponse.ok("Team logo uploaded", Map.of("url", url)));
    }

    @PostMapping(value = "/player-photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadPlayerPhoto(@RequestParam("file") MultipartFile file) {
        String url = fileStorageService.storeImage(file, "players");
        return ResponseEntity.ok(ApiResponse.ok("Player photo uploaded", Map.of("url", url)));
    }

    @PostMapping(value = "/community-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadCommunityImage(@RequestParam("file") MultipartFile file) {
        String url = fileStorageService.storeImage(file, "community");
        return ResponseEntity.ok(ApiResponse.ok("Community image uploaded", Map.of("url", url)));
    }
}
