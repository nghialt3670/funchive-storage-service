package com.funchive.storageservice.value.service;

import com.funchive.storageservice.value.ValueService;
import com.funchive.storageservice.value.model.dto.ValueMetadata;
import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.model.GridFSFile;

import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Qualifier;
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
public class ValueServiceImpl implements ValueService {

    private final GridFsTemplate gridFsTemplate;
    private final GridFSBucket gridFSBucket;
    private final Tika tika = new Tika();

    public ValueServiceImpl(
            @Qualifier("valueGridFsTemplate") GridFsTemplate gridFsTemplate,
            @Qualifier("valueGridFsBucket") GridFSBucket gridFSBucket
    ) {
        this.gridFsTemplate = gridFsTemplate;
        this.gridFSBucket = gridFSBucket;
    }

    @Override
    public ValueMetadata uploadValue(MultipartFile value) {
        try {
            String filename = value.getOriginalFilename();
            String contentType = detectContentType(value);
            
            // Get input stream once and calculate checksum during storage
            byte[] fileBytes = value.getBytes();
            String checksum = calculateChecksum(fileBytes);
            
            // Create metadata
            Document metadata = new Document()
                    .append("filename", filename)
                    .append("contentType", contentType)
                    .append("size", value.getSize())
                    .append("uploadDate", LocalDateTime.now())
                    .append("checksum", checksum);

            // Store file in GridFS
            ObjectId fileId = gridFsTemplate.store(
                    new java.io.ByteArrayInputStream(fileBytes),
                    filename,
                    contentType,
                    metadata
            );

            log.info("Successfully uploaded value with ID: {}", fileId.toString());

            return ValueMetadata.builder()
                    .id(fileId.toString())
                    .name(filename)
                    .contentType(contentType)
                    .size(value.getSize())
                    .uploadDate(LocalDateTime.now())
                    .checksum(checksum)
                    .build();

        } catch (IOException e) {
            log.error("Failed to upload value", e);
            throw new RuntimeException("Failed to upload value", e);
        }
    }

    @Override
    public Resource downloadValue(String valueId) {
        try {
            Query query = new Query(Criteria.where("_id").is(new ObjectId(valueId)));
            GridFSFile gridFSFile = gridFsTemplate.findOne(query);
            
            if (gridFSFile == null) {
                throw new RuntimeException("Value not found with ID: " + valueId);
            }

            GridFsResource resource = gridFsTemplate.getResource(gridFSFile);
            log.info("Successfully retrieved value with ID: {}", valueId);
            
            return resource;

        } catch (Exception e) {
            log.error("Failed to download value with ID: {}", valueId, e);
            throw new RuntimeException("Failed to download value", e);
        }
    }

    @Override
    public ValueMetadata getValueMetadata(String valueId) {
        try {
            Query query = new Query(Criteria.where("_id").is(new ObjectId(valueId)));
            GridFSFile gridFSFile = gridFsTemplate.findOne(query);
            
            if (gridFSFile == null) {
                throw new RuntimeException("Value not found with ID: " + valueId);
            }

            Document metadata = gridFSFile.getMetadata();
            
            return ValueMetadata.builder()
                    .id(gridFSFile.getObjectId().toString())
                    .name(gridFSFile.getFilename())
                    .contentType(metadata != null ? metadata.getString("contentType") : null)
                    .size(gridFSFile.getLength())
                    .uploadDate(metadata != null ? convertDateToLocalDateTime(metadata.get("uploadDate")) : null)
                    .checksum(metadata != null ? metadata.getString("checksum") : null)
                    .build();

        } catch (Exception e) {
            log.error("Failed to get value metadata for ID: {}", valueId, e);
            throw new RuntimeException("Failed to get value metadata", e);
        }
    }

    @Override
    public ValueMetadata updateValue(String valueId, MultipartFile value) {
        try {
            // Delete existing file
            deleteValue(valueId);
            
            // Upload new file with same ID (actually creates new ID, but logically updates)
            ValueMetadata newMetadata = uploadValue(value);
            
            log.info("Successfully updated value with ID: {}", valueId);
            return newMetadata;

        } catch (Exception e) {
            log.error("Failed to update value with ID: {}", valueId, e);
            throw new RuntimeException("Failed to update value", e);
        }
    }

    @Override
    public void deleteValue(String valueId) {
        try {
            Query query = new Query(Criteria.where("_id").is(new ObjectId(valueId)));
            gridFsTemplate.delete(query);
            
            log.info("Successfully deleted value with ID: {}", valueId);

        } catch (Exception e) {
            log.error("Failed to delete value with ID: {}", valueId, e);
            throw new RuntimeException("Failed to delete value", e);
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