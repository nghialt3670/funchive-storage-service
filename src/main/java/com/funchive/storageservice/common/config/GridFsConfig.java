package com.funchive.storageservice.common.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.GridFSBuckets;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;

@Configuration
public class GridFsConfig {

    @Autowired
    private MongoClient mongoClient;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Bean(name = "executableGridFsTemplate")
    public GridFsTemplate executableGridFsTemplate() {
        return new GridFsTemplate(
                mongoTemplate.getMongoDatabaseFactory(),
                mongoTemplate.getConverter(),
                "executable_fs"
        );
    }

    @Bean(name = "valueGridFsTemplate")
    public GridFsTemplate valueGridFsTemplate() {
        return new GridFsTemplate(
                mongoTemplate.getMongoDatabaseFactory(),
                mongoTemplate.getConverter(),
                "value_fs"
        );
    }

    @Bean(name = "executableGridFsBucket")
    public GridFSBucket executableGridFsBucket() {
        MongoDatabase database = mongoClient.getDatabase(mongoTemplate.getDb().getName());
        return GridFSBuckets.create(database, "executable_fs");
    }

    @Bean(name = "valueGridFsBucket")
    public GridFSBucket valueGridFsBucket() {
        MongoDatabase database = mongoClient.getDatabase(mongoTemplate.getDb().getName());
        return GridFSBuckets.create(database, "value_fs");
    }
} 