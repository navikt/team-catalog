package no.nav.data.team.resource;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.data.common.exceptions.NotFoundException;
import no.nav.data.team.resource.domain.Resource;
import no.nav.nom.graphql.model.RessursDto;
import org.springframework.stereotype.Service;

import static java.util.Objects.nonNull;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResourceService {

    private final NomClient nomClient;
    private final NomGraphClient nomGraphClient;

    public Resource getByNavIdent(String navIdent) {
        log.info("Resource get navIdent={}", navIdent);
        var resource = nomClient.getByNavIdent(navIdent).orElseThrow(() -> NotFoundException.resourceNotFound(navIdent));
        RessursDto ressursDto;
        Resource resourceCopy = new Resource(resource);
        try {
            ressursDto = nomGraphClient.getRessurs(navIdent).orElseThrow(() -> NotFoundException.resourceNotFound(navIdent));
        } catch (Exception _) {
            log.error("Feil ved henting av e-post fra NOM GraphQL");
            return resource;
        }
        var nomEmail = ressursDto.getEpost();

        if (nonNull(nomEmail) && !nomEmail.isBlank()) {
            resourceCopy.setEmail(ressursDto.getEpost());
            return nomClient.save(resourceCopy);
        }

        return resource;
    }
}
