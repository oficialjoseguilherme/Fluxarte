package br.labprog.fluxarte.service;

import br.labprog.fluxarte.exceptions.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FotoPerfilServiceTest {
    @TempDir Path diretorio;

    @Test
    void salvaFotoPorContaESubstituiAAnteriorSomenteQuandoValida() throws IOException {
        var servico = new FotoPerfilService(diretorio, new ArmazenamentoR2("", "", "", ""));
        UUID conta = UUID.randomUUID();
        UUID outraConta = UUID.randomUUID();
        servico.salvar(conta, imagem(600));
        byte[] anterior = servico.buscar(conta);
        assertEquals(512, ImageIO.read(new ByteArrayInputStream(anterior)).getWidth());
        assertNull(servico.buscar(outraConta));

        assertThrows(RegraNegocioException.class, () -> servico.salvar(conta,
                new MockMultipartFile("foto", "invalida.png", "image/png", new byte[]{1, 2, 3})));
        assertArrayEquals(anterior, servico.buscar(conta));

        servico.salvar(conta, imagem(32));
        assertEquals(32, ImageIO.read(new ByteArrayInputStream(servico.buscar(conta))).getWidth());
    }

    private MockMultipartFile imagem(int largura) throws IOException {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(largura, 20, BufferedImage.TYPE_INT_RGB), "png", bytes);
        return new MockMultipartFile("foto", "perfil.png", "image/png", bytes.toByteArray());
    }
}