package br.labprog.fluxarte.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class FotoPerfilService {
    private static final int DIMENSAO_FOTO = 512;
    private final Path diretorio;

    public FotoPerfilService(@Value("${fluxarte.perfil.fotos-diretorio:.local/fotos-perfil}") Path diretorio) {
        this.diretorio = diretorio;
    }

    public byte[] buscar(UUID usuarioId) throws IOException {
        try {
            return Files.readAllBytes(caminho(usuarioId));
        } catch (NoSuchFileException excecao) {
            return null;
        }
    }

    public void salvar(UUID usuarioId, MultipartFile arquivo) throws IOException {
        ImagemUpload.gravarPng(arquivo, caminho(usuarioId), DIMENSAO_FOTO);
    }

    private Path caminho(UUID usuarioId) {
        return diretorio.resolve(usuarioId.toString() + ".png");
    }
}
