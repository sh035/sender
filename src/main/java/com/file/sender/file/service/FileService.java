package com.file.sender.file.service;

import com.file.sender.file.domain.File;
import com.file.sender.file.domain.Upload;
import com.file.sender.file.domain.UploadStatus;
import com.file.sender.file.repository.FileRepository;
import com.file.sender.file.repository.UploadRepository;
import io.tus.java.client.TusClient;
import io.tus.java.client.TusUpload;
import io.tus.java.client.TusUploader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    private final FileRepository fileRepository;
    private final UploadRepository uploadRepository;
    private final DBTusURLStore dbTusURLStore;

    @Value("${receiver.tus.url}")
    private String receiverTusUrl;

    @Transactional
    public void uploadFile(List<MultipartFile> req) {
        try {
            Path uploadPath = Paths.get(System.getProperty("user.home"), "Desktop");
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            for (MultipartFile multipartFile : req) {
                String originalFileNm = multipartFile.getOriginalFilename();
                String extension = originalFileNm != null && originalFileNm.contains(".")
                        ? originalFileNm.substring(originalFileNm.lastIndexOf(".")) : "";

                String fileNm = UUID.randomUUID().toString() + extension;

                Path filePath = uploadPath.resolve(fileNm);
                Files.copy(multipartFile.getInputStream(), filePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

                File file = File.builder()
                        .originalFileNm(originalFileNm)
                        .fileNm(fileNm)
                        .filePath(filePath.toString())
                        .fileSize(multipartFile.getSize())
                        .contentType(multipartFile.getContentType())
                        .build();

                fileRepository.save(file);
            }
        } catch (Exception e) {
            throw new RuntimeException("파일 저장 실패: " + e.getMessage(), e);
        }
    }

    @Transactional(readOnly = true)
    public List<File> getFileList() {
        return fileRepository.findAll();
    }

    @Transactional
    public String createOrGetUpload(Long fileId, Long userId) {
        File fileInfo = fileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("파일을 찾을 수 없습니다: " + fileId));

        return uploadRepository
                .findUploadInProgress(fileId, userId, UploadStatus.PROGRESS)
                .map(Upload::getUploadId)
                .orElseGet(() -> {
                    String uploadId = UUID.randomUUID().toString();
                    Upload upload = Upload.builder()
                            .uploadId(uploadId)
                            .file(fileInfo)
                            .userId(userId)
                            .status(UploadStatus.PROGRESS)
                            .build();
                    uploadRepository.save(upload);
                    return uploadId;
                });
    }

    public void sendFileToReceiver(Long fileId, Long userId) {
        File fileInfo = fileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("파일을 찾을 수 없습니다: " + fileId));

        String uploadId = createOrGetUpload(fileId, userId);

        try {
            java.io.File file = new java.io.File(fileInfo.getFilePath());

            TusClient client = new TusClient();
            client.setUploadCreationURL(new URL(receiverTusUrl));
            client.enableResuming(dbTusURLStore);

            TusUpload tusUpload = new TusUpload(file);
            tusUpload.setFingerprint(uploadId); // uploadId(PK:UUID)를 fingerprint로 사용
            tusUpload.setMetadata(java.util.Map.of(
                    "filename", fileInfo.getOriginalFileNm(),
                    "filetype", fileInfo.getContentType() != null ? fileInfo.getContentType() : "application/octet-stream"
            ));
            // resumeOrCreateUpload가 자동으로
            // 1. store.get(uploadId) 호출 → tusUploadId 있으면 URL 조합 → 재개
            // 2. 없으면 → 새로 생성 → store.set(uploadId, URL) 호출
            TusUploader uploader = client.resumeOrCreateUpload(tusUpload);

            uploader.setChunkSize(100 * 1024);
            long totalBytes = fileInfo.getFileSize();

            while (uploader.uploadChunk() > -1) {
                long uploadedBytes = uploader.getOffset();
                double percentage = (uploadedBytes * 100.0 / totalBytes);
                log.info("[TUS] 진행: {}/{} bytes ({}%)", uploadedBytes, totalBytes, String.format("%.2f", percentage));
            }

            uploader.finish();

            Upload upload = uploadRepository.findById(uploadId)
                    .orElseThrow(() -> new IllegalArgumentException("해당 업로드를 찾을 수 없습니다: " + uploadId));
            upload.updateStatus(UploadStatus.COMPLETED);
            uploadRepository.save(upload);
        } catch (Exception e) {
            Upload upload = uploadRepository.findById(uploadId)
                    .orElseThrow(() -> new IllegalArgumentException("해당 업로드를 찾을 수 없습니다: " + uploadId));
            upload.updateStatus(UploadStatus.FAILED);
            uploadRepository.save(upload);
            throw new IllegalStateException("TUS 파일 전송 실패: " + e.getMessage(), e);
        }
    }
}
