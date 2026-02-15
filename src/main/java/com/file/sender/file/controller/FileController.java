package com.file.sender.file.controller;

import com.file.sender.file.domain.File;
import com.file.sender.file.dto.FileReqDTO;
import com.file.sender.file.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/upload")
    public ResponseEntity<?> uploadMultipleFile(@RequestParam("files") List<MultipartFile> req) {
        fileService.uploadFile(req);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/list")
    public ResponseEntity<List<File>> getFileList() {
        return ResponseEntity.ok(fileService.getFileList());
    }

    /**
     * Receiver가 트리거를 보내면 TUS로 파일 전송
     */
    @PostMapping("/send")
    public ResponseEntity<?> sendFileToReceiver(@RequestBody FileReqDTO req) {
        fileService.sendFileToReceiver(req.getFileId(), req.getUserId());
        return ResponseEntity.ok().build();
    }


}
