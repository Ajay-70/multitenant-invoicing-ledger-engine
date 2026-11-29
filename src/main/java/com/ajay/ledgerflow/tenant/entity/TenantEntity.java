package com.ajay.ledgerflow.tenant.entity;



import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "tenants")
public class TenantEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "currency_code", nullable = false, length = 3, columnDefinition = "bpchar(3)")
    private String currencyCode;

    @Column(name = "webhook_url", length = 500)
    private String webhookUrl;

    @Column(name = "webhook_secret", nullable = false, length = 255)
    private String webhookSecret;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected TenantEntity() {}

    public TenantEntity(UUID id, String name, String currencyCode, String webhookUrl, String webhookSecret) {
        this.id = id;
        this.name = name;
        this.currencyCode = currencyCode;
        this.webhookUrl = webhookUrl;
        this.webhookSecret = webhookSecret;
        this.active = true;
        this.createdAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getCurrencyCode() { return currencyCode; }
    public String getWebhookUrl() { return webhookUrl; }
    public String getWebhookSecret() { return webhookSecret; }
    public boolean isActive() { return active; }
    public OffsetDateTime getCreatedAt() { return createdAt; }

    public void updateWebhookConfig(String webhookUrl, String webhookSecret) {
        this.webhookUrl = webhookUrl;
        this.webhookSecret = webhookSecret;
    }

    public void deactivate() {
        this.active = false;
    }
}
