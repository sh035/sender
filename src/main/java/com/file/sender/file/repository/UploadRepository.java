package com.file.sender.file.repository;

import com.file.sender.file.domain.Upload;
import com.file.sender.file.domain.UploadStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UploadRepository extends JpaRepository<Upload, String> {
    @Query("SELECT u FROM Upload u WHERE u.file.fileId = :fileId AND u.userId = :userId AND u.status = :status ORDER BY u.uploadId DESC LIMIT 1")
    Optional<Upload> findUploadInProgress(@Param("fileId") Long fileId,
                                           @Param("userId") Long userId,
                                           @Param("status") UploadStatus status);
}
