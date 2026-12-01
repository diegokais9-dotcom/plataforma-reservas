package com.reservas.plataformareservas.config;

import com.reservas.plataformareservas.entity.Rol;
import com.reservas.plataformareservas.entity.RolEnum;
import com.reservas.plataformareservas.entity.Usuario;
import com.reservas.plataformareservas.repository.RolRepository;
import com.reservas.plataformareservas.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ADMIN_EMAIL:admin@hotel.com}")
    private String adminEmail;

    @Value("${ADMIN_PASSWORD:Admin1234}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(String... args) {
        Rol rolAdmin = rolRepository.findByNombre(RolEnum.ROLE_ADMIN)
                .orElseGet(() -> rolRepository.save(new Rol(RolEnum.ROLE_ADMIN)));
        rolRepository.findByNombre(RolEnum.ROLE_CLIENTE)
                .orElseGet(() -> rolRepository.save(new Rol(RolEnum.ROLE_CLIENTE)));

        if (!usuarioRepository.existsByEmail(adminEmail)) {
            Usuario admin = new Usuario(adminEmail, "Administrador",
                    passwordEncoder.encode(adminPassword));
            admin.getRoles().add(rolAdmin);
            usuarioRepository.save(admin);
        }
    }
}