package com.file.sender.file.service;

import com.file.sender.file.domain.File;
import com.file.sender.file.repository.FileRepository;
import io.tus.java.client.TusURLStore;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URL;

@Component
@RequiredArgsConstructor
public class DBTusURLStore implements TusURLStore {

    private final FileRepository fileRepository;

    @Value("${receiver.tus.url}")
    private String receiverTusUrl;

    @Override
    public void set(String fingerprint, URL uploadURL) {

        try {
            Long fileId = Long.valueOf(fingerprint);
            File file = fileRepository.findById(fileId).orElse(null);

            if (file != null) {
                // URL에서 UUID 추출: http://.../upload/abc-123 → abc-123
                String urlPath = uploadURL.getPath();
                String tusUuid = urlPath.substring(urlPath.lastIndexOf('/') + 1);

                file.updateTusUploadId(tusUuid);
                fileRepository.save(file);
                System.out.println("[TUS] UUID 저장 완료!");
            } else {
                System.err.println("[TUS] 파일을 찾을 수 없음: fileId=" + fileId);
            }
        } catch (NumberFormatException e) {
            System.err.println("[TUS] fingerprint가 숫자가 아님: " + fingerprint);
        }
    }

    @Override
    public URL get(String fingerprint) {
        System.out.println("[TUS] get() 호출됨!");
        System.out.println("[TUS] fingerprint (fileId): " + fingerprint);

        try {
            Long fileId = Long.valueOf(fingerprint);
            File file = fileRepository.findById(fileId).orElse(null);

            if (file != null && file.getTusUploadId() != null) {
                // UUID로 URL 조합
                String fullUrl = receiverTusUrl + "/" + file.getTusUploadId();
                URL url = new URL(fullUrl);
                return url;
            }
        } catch (Exception e) {
            System.err.println("[TUS] URL 조합 실패: " + e.getMessage());
        }

        return null;
    }

    @Override
    public void remove(String fingerprint) {
        try {
            Long fileId = Long.valueOf(fingerprint);
            File file = fileRepository.findById(fileId).orElse(null);

            if (file != null) {
                file.updateTusUploadId(null);
                fileRepository.save(file);
            }
        } catch (NumberFormatException e) {
            System.err.println("[TUS] fingerprint가 숫자가 아님: " + fingerprint);
        }
    }
}
