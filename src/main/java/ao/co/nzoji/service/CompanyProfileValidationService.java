package ao.co.nzoji.service;

import ao.co.nzoji.model.Company;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class CompanyProfileValidationService {

    public List<String> getMissingFields(Company company) {

        List<String> missing = new ArrayList<>();

        if (isBlank(company.getLegalName()))
            missing.add("Nome legal da empresa");

        if (isBlank(company.getNif()))
            missing.add("NIF");

        if (isBlank(company.getBusinessSector()))
            missing.add("Sector de actividade");

        if (isBlank(company.getProvince()))
            missing.add("Província");

        if (isBlank(company.getMunicipality()))
            missing.add("Município");

        if (isBlank(company.getAddress()))
            missing.add("Endereço");

        if (isBlank(company.getPhone()))
            missing.add("Telefone");

        if (isBlank(company.getRepresentativeName()))
            missing.add("Nome do responsável");

        if (isBlank(company.getRepresentativePosition()))
            missing.add("Cargo do responsável");

        if (isBlank(company.getRegistrationDocumentPath()))
            missing.add("Comprovativo de registo da empresa");

        if (isBlank(company.getNifDocumentPath()))
            missing.add("Documento fiscal");

        return missing;
    }

    public boolean isComplete(Company company) {
        return getMissingFields(company).isEmpty();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
