package com.arktall.identity.me;

import com.arktall.company.company.Company;
import com.arktall.company.company.CompanyRepository;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonDirectory;
import com.arktall.membership.membership.Membership;
import com.arktall.membership.membership.MembershipRepository;
import com.arktall.platform.PlatformAdminService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * "Quem sou eu" (passo 1b, MVP-1 §5.3): a pessoa, se é platform_admin e as empresas onde tem vínculo aberto. Os
 * vínculos vêm da função do banco do P-1 ({@link MembershipRepository#findAllOfPerson}), a única forma de ler
 * vínculos de várias empresas sem abrir o RLS (DEC-RH-54).
 */
@Service
public class MeService {

    private final PersonDirectory personDirectory;
    private final PlatformAdminService platformAdminService;
    private final MembershipRepository membershipRepository;
    private final CompanyRepository companyRepository;

    public MeService(PersonDirectory personDirectory, PlatformAdminService platformAdminService,
                     MembershipRepository membershipRepository, CompanyRepository companyRepository) {
        this.personDirectory = personDirectory;
        this.platformAdminService = platformAdminService;
        this.membershipRepository = membershipRepository;
        this.companyRepository = companyRepository;
    }

    @Transactional(readOnly = true)
    public Me me(UUID personId) {
        Person person = personDirectory.find(personId)
                .orElseThrow(() -> new IllegalStateException("Pessoa do token não existe: " + personId));
        List<Membership> open = membershipRepository.findAllOfPerson(personId).stream()
                .filter(Membership::isActive)
                .toList();
        Map<UUID, Company> companies = companyRepository.findAllById(
                        open.stream().map(Membership::getCompanyId).distinct().toList()).stream()
                .collect(Collectors.toMap(Company::getId, Function.identity()));
        List<MyCompany> myCompanies = open.stream()
                .filter(membership -> companies.containsKey(membership.getCompanyId()))
                .map(membership -> new MyCompany(companies.get(membership.getCompanyId()), membership))
                .sorted(Comparator.comparing(myCompany -> myCompany.company().getLegalName()))
                .toList();
        return new Me(person, platformAdminService.findActive(personId).isPresent(), myCompanies);
    }

    public record Me(Person person, boolean platformAdmin, List<MyCompany> companies) {
    }

    public record MyCompany(Company company, Membership membership) {
    }
}
