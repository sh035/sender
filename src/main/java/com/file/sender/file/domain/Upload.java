package com.file.sender.file.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Upload {
    @Id
    private String uploadId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id")
    private File file;

    private Long userId;

    private String tusUploadId; // receiver의 TUS가 생성한 UUID

    @Enumerated(EnumType.STRING)
    private UploadStatus status;

    public void updateTusUploadId(String tusUploadId) {
        this.tusUploadId = tusUploadId;
    }

    public void updateStatus(UploadStatus status) {
        this.status = status;
    }
}
