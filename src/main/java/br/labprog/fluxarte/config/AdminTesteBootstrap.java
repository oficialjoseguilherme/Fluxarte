package br.labprog.fluxarte.config;

import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.model.enums.TipoUsuario;
import br.labprog.fluxarte.repository.UsuarioRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Locale;

@Configuration
@Profile("admin-bootstrap")
public class AdminTesteBootstrap {
    @Bean
    ApplicationRunner provisionarAdminTeste(UsuarioRepository usuarios, PasswordEncoder encoder,
                                            Environment ambiente, ConfigurableApplicationContext contexto) {
        return args -> {
            String email = ambiente.getRequiredProperty("ADMIN_TEST_EMAIL").strip().toLowerCase(Locale.ROOT);
            String senha = ambiente.getRequiredProperty("ADMIN_TEST_PASSWORD");
            if (email.isBlank() || senha.length() < 16) {
                throw new IllegalArgumentException("Informe o e-mail e uma senha de teste com pelo menos 16 caracteres.");
            }
            if (usuarios.existsByEmail(email)) {
                throw new IllegalStateException("O e-mail da conta de teste já existe. Nenhuma conta foi alterada.");
            }
            usuarios.saveAndFlush(Usuario.builder()
                    .nome("Admin de teste")
                    .nomeExibicao("Admin de teste")
                    .email(email)
                    .senhaHash(encoder.encode(senha))
                    .dataNascimento(LocalDate.of(1990, 1, 1))
                    .ativo(true)
                    .tipoUsuario(TipoUsuario.ADMIN)
                    .build());
            System.exit(SpringApplication.exit(contexto));
        };
    }
}
