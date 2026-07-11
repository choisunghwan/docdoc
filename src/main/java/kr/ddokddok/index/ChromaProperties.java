package kr.ddokddok.index;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "chroma")
public record ChromaProperties(String endpoint, String collectionPrefix, String tenant, String database) {

    public String deliverableCollectionName() {
        return collectionPrefix + "_deliverables";
    }

    public String tenantOrDefault() {
        return tenant == null || tenant.isBlank() ? "default_tenant" : tenant;
    }

    public String databaseOrDefault() {
        return database == null || database.isBlank() ? "default_database" : database;
    }
}
