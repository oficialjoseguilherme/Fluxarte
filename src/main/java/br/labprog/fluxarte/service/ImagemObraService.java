package br.labprog.fluxarte.service;

import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

@Slf4j
@Service
public class ImagemObraService {
    public enum Tipo {
        POSTER, BANNER;

        public static Tipo daRota(String tipo) {
            return switch (tipo) {
                case "poster" -> POSTER;
                case "banner" -> BANNER;
                default -> throw new RecursoNaoEncontradoException("Imagem da obra não encontrada.");
            };
        }

        String segmento() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Path diretorio;

    public ImagemObraService(@Value("${fluxarte.obras.imagens-diretorio:.local/imagens-obras}") Path diretorio) {
        this.diretorio = diretorio;
    }

    static String rota(Long obraId, Tipo tipo) {
        return "/api/obras/" + obraId + "/imagens/" + tipo.segmento();
    }

    void salvar(Long obraId, Tipo tipo, MultipartFile arquivo) throws IOException {
        Path destino = caminho(obraId, tipo);
        ImagemUpload.gravarPng(arquivo, destino, 1920);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) remover(destino);
            }
        });
    }

    Resource buscar(Long obraId, Tipo tipo) {
        var recurso = new FileSystemResource(caminho(obraId, tipo));
        if (!recurso.isReadable()) {
            throw new RecursoNaoEncontradoException("Imagem da obra não encontrada.");
        }
        return recurso;
    }

    void removerAposExclusao(Long obraId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                for (Tipo tipo : Tipo.values()) {
                    remover(caminho(obraId, tipo));
                }
            }
        });
    }

    private Path caminho(Long obraId, Tipo tipo) {
        return diretorio.resolve(obraId + "-" + tipo.segmento() + ".png");
    }

    private void remover(Path arquivo) {
        try {
            Files.deleteIfExists(arquivo);
        } catch (IOException excecao) {
            log.warn("Não foi possível remover a imagem da obra {}", arquivo.getFileName(), excecao);
        }
    }
}
