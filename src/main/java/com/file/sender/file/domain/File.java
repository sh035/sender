package com.file.sender.file.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.*;

@Entity
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class File {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long FileId;

    private String originalFileNm;

    private String fileNm;

    private String filePath;

    private Long fileSize;

    private String contentType;

    private String tusUploadId; // TUS가 생성한 UUID

    public void updateTusUploadId(String tusUploadId) {
        this.tusUploadId = tusUploadId;
    }
}
