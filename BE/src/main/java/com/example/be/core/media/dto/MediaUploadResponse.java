package com.example.be.core.media.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MediaUploadResponse {
    private String id;
    private String url;
    private String contentType;
    private long sizeBytes;
    private String etag;
    private String sha256;
    private Integer width;
    private Integer height;
    private boolean deduplicated;
}
