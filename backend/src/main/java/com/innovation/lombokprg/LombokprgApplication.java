package com.innovation.lombokprg;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.UserRepository;

@SpringBootApplication
@EnableScheduling
public class LombokprgApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                LombokprgApplication.class,
                args
        );
    }

    /**
     * Demo accounts
     */
    @Bean
    CommandLineRunner seedDemoUsers(
            UserRepository repo,
            PasswordEncoder encoder
    ) {
        return args -> {

            repo.findAll().forEach(user -> {
                if ("USER".equalsIgnoreCase(user.getRole())) {
                    user.setRole("CITIZEN");
                    repo.save(user);
                }
            });

            if (repo.findByUsername("admin").orElse(null) == null) {

                User admin = new User();

                admin.setUsername("admin");
                admin.setPassword(
                        encoder.encode("admin123")
                );
                admin.setRole("ADMIN");
                admin.setFullName(
                        "MahaCare Administrator"
                );

                repo.save(admin);
            }

            if (repo.findByUsername("asha").orElse(null) == null) {

                User asha = new User();

                asha.setUsername("asha");
                asha.setPassword(
                        encoder.encode("asha123")
                );
                asha.setRole("ASHA");
                asha.setFullName(
                        "Demo ASHA Worker"
                );

                repo.save(asha);
            }
        };
    }
}