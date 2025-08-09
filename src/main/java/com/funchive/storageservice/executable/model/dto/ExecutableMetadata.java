package com.funchive.storageservice.executable.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecutableMetadata {
    private String id;
    private String name;
    private String contentType;
    private long size;
    private LocalDateTime uploadDate;
    private String checksum;
}
