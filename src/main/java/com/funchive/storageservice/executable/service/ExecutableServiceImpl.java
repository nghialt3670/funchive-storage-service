package com.funchive.storageservice.executable.service;

import com.funchive.storageservice.executable.ExecutableService;
import com.funchive.storageservice.executable.model.dto.ExecutableMetadata;
import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.model.GridFSFile;

import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HexFormat;

@Slf4j
@Service
public class ExecutableServiceImpl implements ExecutableService {

    private final GridFsTemplate gridFsTemplate;
    private final GridFSBucket gridFSBucket;
    private final Tika tika = new Tika();

    public ExecutableServiceImpl(
            @Qualifier("executableGridFsTemplate") GridFsTemplate gridFsTemplate,
            @Qualifier("executableGridFsBucket") GridFSBucket gridFSBucket
    ) {
        this.gridFsTemplate = gridFsTemplate;
        this.gridFSBucket = gridFSBucket;
    }

    @Override
    public ExecutableMetadata uploadExecutable(MultipartFile executable) {
        try {
            String filename = executable.getOriginalFilename();
            String contentType = detectContentType(executable);
            
            // Get input stream once and calculate checksum during storage
            byte[] fileBytes = executable.getBytes();
            String checksum = calculateChecksum(fileBytes);
            
            // Create metadata
            Document metadata = new Document()
                    .append("filename", filename)
                    .append("contentType", contentType)
                    .append("size", executable.getSize())
                    .append("uploadDate", LocalDateTime.now())
                    .append("checksum", checksum);

            // Store file in GridFS
            ObjectId fileId = gridFsTemplate.store(
                    new java.io.ByteArrayInputStream(fileBytes),
                    filename,
                    contentType,
                    metadata
            );

            log.info("Successfully uploaded executable with ID: {}", fileId.toString());

            return ExecutableMetadata.builder()
                    .id(fileId.toString())
                    .name(filename)
                    .contentType(contentType)
                    .size(executable.getSize())
                    .uploadDate(LocalDateTime.now())
                    .checksum(checksum)
                    .build();

        } catch (IOException e) {
            log.error("Failed to upload executable", e);
            throw new RuntimeException("Failed to upload executable", e);
        }
    }

    @Override
    public Resource downloadExecutable(String executableId) {
        try {
            Query query = new Query(Criteria.where("_id").is(new ObjectId(executableId)));
            GridFSFile gridFSFile = gridFsTemplate.findOne(query);
            
            if (gridFSFile == null) {
                throw new RuntimeException("Executable not found with ID: " + executableId);
            }

            GridFsResource resource = gridFsTemplate.getResource(gridFSFile);
            log.info("Successfully retrieved executable with ID: {}", executableId);
            
            return resource;

        } catch (Exception e) {
            log.error("Failed to download executable with ID: {}", executableId, e);
            throw new RuntimeException("Failed to download executable", e);
        }
    }

    @Override
    public ExecutableMetadata getExecutableMetadata(String executableId) {
        try {
            Query query = new Query(Criteria.where("_id").is(new ObjectId(executableId)));
            GridFSFile gridFSFile = gridFsTemplate.findOne(query);
            
            if (gridFSFile == null) {
                throw new RuntimeException("Executable not found with ID: " + executableId);
            }

            Document metadata = gridFSFile.getMetadata();
            
            return ExecutableMetadata.builder()
                    .id(gridFSFile.getObjectId().toString())
                    .name(gridFSFile.getFilename())
                    .contentType(metadata != null ? metadata.getString("contentType") : null)
                    .size(gridFSFile.getLength())
                    .uploadDate(metadata != null ? convertDateToLocalDateTime(metadata.get("uploadDate")) : null)
                    .checksum(metadata != null ? metadata.getString("checksum") : null)
                    .build();

        } catch (Exception e) {
            log.error("Failed to get executable metadata for ID: {}", executableId, e);
            throw new RuntimeException("Failed to get executable metadata", e);
        }
    }

    @Override
    public ExecutableMetadata updateExecutable(String executableId, MultipartFile executable) {
        try {
            // Delete existing file
            deleteExecutable(executableId);
            
            // Upload new file with same ID (actually creates new ID, but logically updates)
            ExecutableMetadata newMetadata = uploadExecutable(executable);
            
            log.info("Successfully updated executable with ID: {}", executableId);
            return newMetadata;

        } catch (Exception e) {
            log.error("Failed to update executable with ID: {}", executableId, e);
            throw new RuntimeException("Failed to update executable", e);
        }
    }

    @Override
    public void deleteExecutable(String executableId) {
        try {
            Query query = new Query(Criteria.where("_id").is(new ObjectId(executableId)));
            gridFsTemplate.delete(query);
            
            log.info("Successfully deleted executable with ID: {}", executableId);

        } catch (Exception e) {
            log.error("Failed to delete executable with ID: {}", executableId, e);
            throw new RuntimeException("Failed to delete executable", e);
        }
    }

    private String detectContentType(MultipartFile file) {
        try {
            String detectedType = tika.detect(file.getInputStream(), file.getOriginalFilename());
            return detectedType != null ? detectedType : file.getContentType();
        } catch (IOException e) {
            log.warn("Failed to detect content type, using provided type: {}", file.getContentType());
            return file.getContentType();
        }
    }

    private String calculateChecksum(byte[] fileBytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            digest.update(fileBytes);
            return HexFormat.of().formatHex(digest.digest());
            
        } catch (NoSuchAlgorithmException e) {
            log.warn("Failed to calculate checksum", e);
            return null;
        }
    }

    private LocalDateTime convertDateToLocalDateTime(Object dateObj) {
        if (dateObj == null) {
            return null;
        }
        if (dateObj instanceof LocalDateTime) {
            return (LocalDateTime) dateObj;
        }
        if (dateObj instanceof Date) {
            return ((Date) dateObj).toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        }
        log.warn("Unexpected date type: {}", dateObj.getClass());
        return null;
    }
}
