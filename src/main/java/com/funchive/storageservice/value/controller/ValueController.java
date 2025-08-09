package com.funchive.storageservice.value.controller;

import com.funchive.storageservice.common.model.dto.ResponseBody;
import com.funchive.storageservice.value.ValueService;
import com.funchive.storageservice.value.model.dto.ValueMetadata;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang.ObjectUtils;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Objects;

@RestController
@RequestMapping("/values")
@RequiredArgsConstructor
public class ValueController {

    private final ValueService valueService;

    @PostMapping("/upload")
    public ResponseBody<ValueMetadata> uploadValue(@RequestParam("file") MultipartFile value) {
        return ResponseBody.of(valueService.uploadValue(value));
    }

    @GetMapping("/{valueId}/download")
    public ResponseEntity<Resource> downloadValue(@PathVariable String valueId) {
        Resource value = valueService.downloadValue(valueId);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + value.getFilename() + "\"")
                .body(value);
    }

    @GetMapping("/{valueId}")
    public ResponseBody<ValueMetadata> getValueMetadata(@PathVariable String valueId) {
        return ResponseBody.of(valueService.getValueMetadata(valueId));
    }

    @PutMapping("/{valueId}")
    public ResponseBody<ValueMetadata> updateValue(
            @PathVariable String valueId,
            @RequestParam("file") MultipartFile value
    ) {
        return ResponseBody.of(valueService.updateValue(valueId, value));
    }

    @DeleteMapping("/{valueId}")
    public ResponseBody<ObjectUtils.Null> deleteValue(@PathVariable String valueId) {
        valueService.deleteValue(valueId);
        return ResponseBody.ok();
    }

} 