package ao.co.nzoji.controller;

import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.CompanyRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PublicCompanyControllerTest {
    @Test
    void includesApprovedActiveCompaniesEvenWithoutLogos() {
        var repository = mock(CompanyRepository.class);
        var company = mock(Company.class);
        when(company.getId()).thenReturn(7L);
        when(company.getTradeName()).thenReturn("Empresa Exemplo");
        when(company.getLogoPath()).thenReturn("company-logos/logo.png");
        var emptyLogo = new Company();
        emptyLogo.setLogoPath(" ");
        emptyLogo.setLegalName("Empresa sem logótipo");
        var noLogo = new Company();
        noLogo.setLegalName("Nova empresa");
        when(repository.findByStatusAndUserAccountStatus(
            eq(ProfileStatus.APPROVED), eq(AccountStatus.ACTIVE), any(Pageable.class)))
            .thenReturn(List.of(company, emptyLogo, noLogo));

        var result = new PublicCompanyController(repository).listApprovedCompanies();
        assertEquals(3, result.size());
        assertNull(result.get(1).logoUrl());
        assertNull(result.get(2).logoUrl());
        assertEquals("Nova empresa", result.get(2).name());
        assertEquals("Empresa Exemplo", result.getFirst().name());
        assertEquals("/api/companies/7/logo", result.getFirst().logoUrl());
        verify(repository).findByStatusAndUserAccountStatus(
            eq(ProfileStatus.APPROVED), eq(AccountStatus.ACTIVE),
            argThat(page -> page.getPageSize() == 12 && page.getPageNumber() == 0));
    }
}
