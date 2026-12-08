package br.labprog.fluxarte.service;

import br.labprog.fluxarte.exceptions.RegraNegocioException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class FotoPerfilService {
    private static final int LIMITE_BYTES = 1024 * 1024;
    private static final int LIMITE_DIMENSAO = 4096;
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
        if (arquivo.isEmpty() || arquivo.getSize() > LIMITE_BYTES) {
            throw new RegraNegocioException("Envie uma imagem de até 1 MB.");
        }
        var foto = redimensionar(lerImagem(arquivo));
        Files.createDirectories(diretorio);
        Path temporario = Files.createTempFile(diretorio, "foto-", ".png");
        try {
            if (!ImageIO.write(foto, "png", temporario.toFile())) {
                throw new IOException("Codificador PNG indisponível.");
            }
            Files.move(temporario, caminho(usuarioId), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporario);
        }
    }

    private Path caminho(UUID usuarioId) {
        return diretorio.resolve(usuarioId.toString() + ".png");
    }

    private BufferedImage lerImagem(MultipartFile arquivo) {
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

    private RegraNegocioException imagemInvalida() {
        return new RegraNegocioException("Envie uma imagem PNG ou JPEG válida.");
    }

    private BufferedImage redimensionar(BufferedImage imagem) {
        double escala = Math.min(1, (double) DIMENSAO_FOTO / Math.max(imagem.getWidth(), imagem.getHeight()));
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
