package com.funchive.storageservice.executable.controller;

import com.funchive.storageservice.common.model.dto.ResponseBody;
import com.funchive.storageservice.executable.ExecutableService;
import com.funchive.storageservice.executable.model.dto.ExecutableMetadata;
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
@RequestMapping("/executables")
@RequiredArgsConstructor
public class ExecutableController {

    private final ExecutableService executableService;

    @PostMapping("/upload")
    public ResponseBody<ExecutableMetadata> uploadExecutable(@RequestParam("file") MultipartFile executable) {
        return ResponseBody.of(executableService.uploadExecutable(executable));
    }

    @GetMapping("/{executableId}/download")
    public ResponseEntity<Resource> downloadExecutable(@PathVariable String executableId) {
        Resource executable = executableService.downloadExecutable(executableId);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + executable.getFilename() + "\"")
                .body(executable);
    }

    @GetMapping("/{executableId}")
    public ResponseBody<ExecutableMetadata> getExecutableMetadata(@PathVariable String executableId) {
        return ResponseBody.of(executableService.getExecutableMetadata(executableId));
    }

    @PutMapping("/{executableId}")
    public ResponseBody<ExecutableMetadata> updateExecutable(
            @PathVariable String executableId,
            @RequestParam("file") MultipartFile executable
    ) {
        return ResponseBody.of(executableService.updateExecutable(executableId, executable));
    }

    @DeleteMapping("/{executableId}")
    public ResponseBody<ObjectUtils.Null> deleteExecutable(@PathVariable String executableId) {
        executableService.deleteExecutable(executableId);
        return ResponseBody.ok();
    }

}
