package com.funchive.storageservice.executable;

import com.funchive.storageservice.executable.model.dto.ExecutableMetadata;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface ExecutableService {
    ExecutableMetadata uploadExecutable(MultipartFile executable);
    Resource downloadExecutable(String executableId);
    ExecutableMetadata getExecutableMetadata(String executableId);
    ExecutableMetadata updateExecutable(String executableId, MultipartFile executable);
    void deleteExecutable(String executableId);
} 