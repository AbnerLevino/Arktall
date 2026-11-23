package com.arktall.rh.demo;

import com.arktall.rh.company.company.CompanyService;
import com.arktall.rh.identity.person.Person;
import com.arktall.rh.identity.person.PersonDirectory;
import com.arktall.rh.identity.person.RegistrationService;
import com.arktall.rh.platform.PlatformAdmin;
import com.arktall.rh.platform.PlatformAdminService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Semeia dados de demonstração quando o app sobe com o perfil Spring {@code demo} (desenvolvimento e vídeos,
 * MVP-1 passo 1): a pessoa que opera o Painel Arktall, já como {@code platform_admin}, e uma empresa exemplo
 * ainda não ativada — o ponto de partida da história do vídeo (DEC-RH-34). Só roda se a pessoa demo ainda não
 * existir, então subir de novo não duplica nada. Nunca usar este perfil em produção.
 */
@Component
@Profile("demo")
public class DemoDataSeeder implements ApplicationRunner {

    /** CNPJ fictício de exemplo, com dígitos verificadores válidos. */
    static final String DEMO_COMPANY_TAX_ID = "11222333000181";
    static final String DEMO_COMPANY_LEGAL_NAME = "Empresa Demonstração Ltda";
    static final String DEMO_COMPANY_TRADE_NAME = "Empresa Demo";

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final RegistrationService registrationService;
    private final PersonDirectory personDirectory;
    private final PlatformAdminService platformAdminService;
    private final CompanyService companyService;
    private final String adminEmail;
    private final String adminPassword;

    public DemoDataSeeder(RegistrationService registrationService,
                          PersonDirectory personDirectory,
                          PlatformAdminService platformAdminService,
                          CompanyService companyService,
                          @Value("${arktall.demo.admin-email}") String adminEmail,
                          @Value("${arktall.demo.admin-password}") String adminPassword) {
        this.registrationService = registrationService;
        this.personDirectory = personDirectory;
        this.platformAdminService = platformAdminService;
        this.companyService = companyService;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (personDirectory.findIdByEmail(adminEmail).isPresent()) {
            log.info("Dados de demonstração já existem ({}); nada a semear.", adminEmail);
            return;
        }
        Person admin = registrationService.register(adminEmail, adminPassword);
        // Primeira concessão: não há platform_admin anterior, então a pessoa concede a si mesma (V4 aponta
        // granted_by para person justamente por isso).
        PlatformAdmin grant = platformAdminService.grant(admin.getId(), admin.getId());
        companyService.create(DEMO_COMPANY_LEGAL_NAME, DEMO_COMPANY_TRADE_NAME, DEMO_COMPANY_TAX_ID, grant.getId());
        log.info("Dados de demonstração semeados: platform_admin {} e a empresa \"{}\".", adminEmail,
                DEMO_COMPANY_TRADE_NAME);
    }
}
