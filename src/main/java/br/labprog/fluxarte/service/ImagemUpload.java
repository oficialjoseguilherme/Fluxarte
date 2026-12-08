package br.labprog.fluxarte.service;

import br.labprog.fluxarte.exceptions.RegraNegocioException;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.io.ByteArrayOutputStream;

final class ImagemUpload {
    private static final int LIMITE_BYTES = 1024 * 1024;
    private static final int LIMITE_DIMENSAO = 4096;

    private ImagemUpload() {
    }

    static void gravarPng(MultipartFile arquivo, Path destino, int dimensao) throws IOException {
        if (arquivo.isEmpty() || arquivo.getSize() > LIMITE_BYTES) {
            throw new RegraNegocioException("Envie uma imagem de até 1 MB.");
        }
        var foto = redimensionar(lerImagem(arquivo), dimensao);
        Path diretorio = destino.getParent();
        Files.createDirectories(diretorio);
        Path temporario = Files.createTempFile(diretorio, "imagem-", ".png");
        try {
            if (!ImageIO.write(foto, "png", temporario.toFile())) {
                throw new IOException("Codificador PNG indisponível.");
            }
            Files.move(temporario, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporario);
        }
    }

    static byte[] converterPng(MultipartFile arquivo, int dimensao) throws IOException {
        if (arquivo.isEmpty() || arquivo.getSize() > LIMITE_BYTES) {
            throw new RegraNegocioException("Envie uma imagem de até 1 MB.");
        }
        var foto = redimensionar(lerImagem(arquivo), dimensao);
        var saida = new ByteArrayOutputStream();
        if (!ImageIO.write(foto, "png", saida)) {
            throw new IOException("Codificador PNG indisponível.");
        }
        return saida.toByteArray();
    }

    private static BufferedImage lerImagem(MultipartFile arquivo) {
        try (var original = arquivo.getInputStream(); var entrada = new MemoryCacheImageInputStream(original)) {
            var leitores = ImageIO.getImageReaders(entrada);
            if (!leitores.hasNext()) throw imagemInvalida();
            ImageReader leitor = leitores.next();
            try {
                String formato = leitor.getFormatName();
                if (!"JPEG".equalsIgnoreCase(formato) && !"PNG".equalsIgnoreCase(formato)) throw imagemInvalida();
                leitor.setInput(entrada, true, true);
                if (leitor.getWidth(0) > LIMITE_DIMENSAO || leitor.getHeight(0) > LIMITE_DIMENSAO) {
                    throw new RegraNegocioException("A imagem deve ter até 4096 pixels de largura e altura.");
                }
                return leitor.read(0);
            } finally {
                leitor.dispose();
            }
        } catch (IOException excecao) {
            throw imagemInvalida();
        }
    }

    private static RegraNegocioException imagemInvalida() {
        return new RegraNegocioException("Envie uma imagem PNG ou JPEG válida.");
    }

    private static BufferedImage redimensionar(BufferedImage imagem, int dimensao) {
        double escala = Math.min(1, (double) dimensao / Math.max(imagem.getWidth(), imagem.getHeight()));
        int largura = Math.max(1, (int) Math.round(imagem.getWidth() * escala));
        int altura = Math.max(1, (int) Math.round(imagem.getHeight() * escala));
        var foto = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
        var desenho = foto.createGraphics();
        try {
            desenho.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            desenho.drawImage(imagem, 0, 0, largura, altura, null);
        } finally {
            desenho.dispose();
        }
        return foto;
    }
}
