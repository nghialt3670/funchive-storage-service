package com.funchive.storageservice.value;

import com.funchive.storageservice.value.model.dto.ValueMetadata;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface ValueService {
    ValueMetadata uploadValue(MultipartFile value);
    Resource downloadValue(String valueId);
    ValueMetadata getValueMetadata(String valueId);
    ValueMetadata updateValue(String valueId, MultipartFile value);
    void deleteValue(String valueId);
}
