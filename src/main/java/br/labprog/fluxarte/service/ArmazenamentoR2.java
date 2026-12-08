package br.labprog.fluxarte.service;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.net.URI;

/**
 * Armazenamento de imagens no Cloudflare R2 (compativel com a API S3).
 * Fica desligado (ativo() == false) quando FLUXARTE_R2_BUCKET nao esta definido;
 * nesse caso os servicos de imagem gravam em disco, como no desenvolvimento local.
 */
@Component
public class ArmazenamentoR2 {

    private final String bucket;
    private final S3Client cliente;

    ArmazenamentoR2(@Value("${fluxarte.r2.account-id:}") String contaId,
                    @Value("${fluxarte.r2.access-key-id:}") String chaveId,
                    @Value("${fluxarte.r2.secret-access-key:}") String segredo,
                    @Value("${fluxarte.r2.bucket:}") String bucket) {
        this.bucket = bucket == null ? "" : bucket.trim();
        if (this.bucket.isEmpty()) {
            this.cliente = null;
            return;
        }
        if (vazio(contaId) || vazio(chaveId) || vazio(segredo)) {
            throw new IllegalStateException(
                    "R2 configurado pela metade: defina FLUXARTE_R2_ACCOUNT_ID, "
                            + "FLUXARTE_R2_ACCESS_KEY_ID e FLUXARTE_R2_SECRET_ACCESS_KEY.");
        }
        this.cliente = S3Client.builder()
                .endpointOverride(URI.create("https://" + contaId.trim() + ".r2.cloudflarestorage.com"))
                .region(Region.of("auto"))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(chaveId.trim(), segredo.trim())))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .build();
    }

    public boolean ativo() {
        return cliente != null;
    }

    void gravar(String chave, byte[] png) {
        cliente.putObject(
                PutObjectRequest.builder().bucket(bucket).key(chave).contentType("image/png").build(),
                RequestBody.fromBytes(png));
    }

    /** Devolve null quando o objeto nao existe. */
    byte[] ler(String chave) {
        try {
            return cliente.getObjectAsBytes(
                    GetObjectRequest.builder().bucket(bucket).key(chave).build()).asByteArray();
        } catch (NoSuchKeyException excecao) {
            return null;
        }
    }

    void remover(String chave) {
        cliente.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(chave).build());
    }

    @PreDestroy
    void fechar() {
        if (cliente != null) {
            cliente.close();
        }
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}