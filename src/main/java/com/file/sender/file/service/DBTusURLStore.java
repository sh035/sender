package com.file.sender.file.service;

import com.file.sender.file.domain.Upload;
import com.file.sender.file.repository.UploadRepository;
import io.tus.java.client.TusURLStore;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.net.URL;

@Component
@RequiredArgsConstructor
public class DBTusURLStore implements TusURLStore {

    private final UploadRepository uploadRepository;

    @Value("${receiver.tus.url}")
    private String receiverTusUrl;

    @Override
    @Transactional
    public void set(String fingerprint, URL uploadURL) {
        Upload upload = uploadRepository.findById(fingerprint)
                .orElseThrow(() -> new IllegalArgumentException("해당 업로드를 찾을 수 없습니다: " + fingerprint));

        // URL에서 UUID 추출: http://.../upload/abc-123 → abc-123
        String urlPath = uploadURL.getPath();
        String tusUuid = urlPath.substring(urlPath.lastIndexOf('/') + 1);

        upload.updateTusUploadId(tusUuid);
    }

    @Override
    public URL get(String fingerprint) {
        try {
            String uploadId = fingerprint; // uploadId (UUID)
            Upload upload = uploadRepository.findById(uploadId).orElse(null);

            if (upload != null && upload.getTusUploadId() != null) {
                String fullUrl = receiverTusUrl + "/" + upload.getTusUploadId();
                URL url = new URL(fullUrl);
                return url;
            }
        } catch (Exception e) {
            System.err.println("[TUS] URL 조합 실패: " + e.getMessage());
        }

        return null;
    }

    @Override
    @Transactional
    public void remove(String fingerprint) {
        Upload upload = uploadRepository.findById(fingerprint)
                .orElseThrow(() -> new IllegalArgumentException("해당 업로드를 찾을 수 없습니다: " + fingerprint));

        upload.updateTusUploadId(null);
        System.out.println("[TUS] Upload 정보 제거: uploadId=" + fingerprint);
    }
}
