package ao.co.nzoji.controller;

import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.ProfileStatus;
import ao.co.nzoji.repository.CompanyRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PublicCompanyController {
    private final CompanyRepository companies;

    public PublicCompanyController(CompanyRepository companies) {
        this.companies = companies;
    }

    public record PublicCompany(Long id, String name, String logoUrl) {}

    @GetMapping("/api/public/companies")
    @Transactional(readOnly = true)
    public List<PublicCompany> listApprovedCompanies() {
        return companies.findByStatusAndUserAccountStatus(
                ProfileStatus.APPROVED, AccountStatus.ACTIVE,
                PageRequest.of(0, 12, Sort.by(Sort.Direction.DESC, "id")))
            .stream()
            .map(company -> {
                String name = company.getTradeName();
                if (name == null || name.isBlank()) name = company.getLegalName();
                if (name == null || name.isBlank()) name = company.getUser().getName();
                return new PublicCompany(company.getId(), name,
                    company.getLogoPath() == null || company.getLogoPath().isBlank()
                        ? null : "/api/companies/" + company.getId() + "/logo");
            })
            .toList();
    }
}
