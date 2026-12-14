package com.example.be.core.media.repository;

import com.example.be.entity.MediaAsset;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MediaAssetRepository extends JpaRepository<MediaAsset, String> {
    Optional<MediaAsset> findBySha256(String sha256);

    /**
     * Metadata-only projection so listing media assets never materializes MEDIUMBLOB bytes on the heap.
     */
    interface MediaAssetSummaryProjection {
        String getId();
        String getSha256();
        String getContentType();
        Long getSizeBytes();
        String getEtag();
        Integer getWidth();
        Integer getHeight();
        String getOriginalFilename();
        String getCreatedBy();
        Long getCreatedAt();
    }

    @Query("""
            SELECT m.id AS id,
                   m.sha256 AS sha256,
                   m.contentType AS contentType,
                   m.sizeBytes AS sizeBytes,
                   m.etag AS etag,
                   m.width AS width,
                   m.height AS height,
                   m.originalFilename AS originalFilename,
                   m.createdBy AS createdBy,
                   m.createdAt AS createdAt
            FROM MediaAsset m
            ORDER BY m.createdAt DESC
            """)
    Page<MediaAssetSummaryProjection> findAllSummaries(Pageable pageable);
}
