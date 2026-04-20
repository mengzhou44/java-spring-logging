package com.example.javaspringlogs.otel;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.exporter.otlp.logs.OtlpGrpcLogRecordExporter;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.export.BatchLogRecordProcessor;
import io.opentelemetry.sdk.resources.Resource;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

@Configuration
public class OpenTelemetryLogsConfiguration {

    private OpenTelemetrySdk openTelemetrySdk;

    @Bean
    OpenTelemetrySdk openTelemetrySdk(
            @Value("${otel.service.name}") String serviceName,
            @Value("${otel.exporter.otlp.endpoint}") String endpoint) {

        Resource resource =
                Resource.getDefault()
                        .merge(
                                Resource.create(
                                        Attributes.of(
                                                AttributeKey.stringKey("service.name"),
                                                serviceName)));

        OtlpGrpcLogRecordExporter logExporter =
                OtlpGrpcLogRecordExporter.builder().setEndpoint(endpoint).build();

        SdkLoggerProvider loggerProvider =
                SdkLoggerProvider.builder()
                        .setResource(resource)
                        .addLogRecordProcessor(
                                BatchLogRecordProcessor.builder(logExporter).build())
                        .build();

        this.openTelemetrySdk =
                OpenTelemetrySdk.builder().setLoggerProvider(loggerProvider).build();
        return this.openTelemetrySdk;
    }

    @Bean
    @Order(0)
    ApplicationRunner installOpenTelemetryAppender(OpenTelemetrySdk sdk) {
        return args -> OpenTelemetryAppender.install(sdk);
    }

    @PreDestroy
    public void shutdown() {
        if (openTelemetrySdk != null) {
            openTelemetrySdk.getSdkLoggerProvider().close();
            openTelemetrySdk.close();
        }
    }
}
