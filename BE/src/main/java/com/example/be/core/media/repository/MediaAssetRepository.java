package com.example.be.core.media.repository;

import com.example.be.entity.MediaAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MediaAssetRepository extends JpaRepository<MediaAsset, String> {
    Optional<MediaAsset> findBySha256(String sha256);
}
