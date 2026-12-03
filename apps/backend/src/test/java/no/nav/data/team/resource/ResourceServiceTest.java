package no.nav.data.team.resource;

import no.nav.data.team.resource.domain.Resource;
import no.nav.nom.graphql.model.RessursDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.web.client.ResourceAccessException;

import java.util.Optional;

import static no.nav.data.team.TestDataHelper.createNavIdent;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResourceServiceTest {

    private static final String EMAIL = "resource@example.invalid";

    @Mock
    private NomClient nomClient;
    @Mock
    private NomGraphClient nomGraphClient;
    @InjectMocks
    private ResourceService service;

    private Resource resource;

    @BeforeEach
    void setUp() {
        resource = Resource.builder().navIdent(createNavIdent(1)).build();
        when(nomClient.getByNavIdent(resource.getNavIdent())).thenReturn(Optional.of(resource));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "previous@example.invalid"})
    void getResourceWithMissingOrChangedEmail(String email) {
        resource.setEmail(email);
        var nomResource = RessursDto.builder().setEpost(EMAIL).build();
        var savedResource = Resource.builder().navIdent(resource.getNavIdent()).email(EMAIL).build();
        when(nomGraphClient.getRessurs(resource.getNavIdent())).thenReturn(Optional.of(nomResource));
        when(nomClient.save(any(Resource.class))).thenReturn(savedResource);

        var result = service.getByNavIdent(resource.getNavIdent());

        var captor = ArgumentCaptor.forClass(Resource.class);
        verify(nomClient).save(captor.capture());
        var enrichedResource = captor.getValue();
        assertThat(enrichedResource).isNotSameAs(resource);
        assertThat(enrichedResource.getNavIdent()).isEqualTo(resource.getNavIdent());
        assertThat(enrichedResource.getEmail()).isEqualTo(EMAIL);
        assertThat(resource.getEmail()).isEqualTo(email);
        assertThat(result).isSameAs(savedResource);
    }

    @Test
    void getResourceWithUnchangedEmail() {
        resource.setEmail(EMAIL);
        var nomResource = RessursDto.builder().setEpost(EMAIL).build();
        var savedResource = new Resource(resource);
        when(nomGraphClient.getRessurs(resource.getNavIdent())).thenReturn(Optional.of(nomResource));
        when(nomClient.save(any(Resource.class))).thenReturn(savedResource);

        var result = service.getByNavIdent(resource.getNavIdent());

        assertThat(result).isSameAs(savedResource);
        assertThat(result.getEmail()).isEqualTo(EMAIL);
        verify(nomGraphClient).getRessurs(resource.getNavIdent());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void getResourceWithoutEmailInNom(String email) {
        resource.setEmail(EMAIL);
        var nomResource = RessursDto.builder().setEpost(email).build();
        when(nomGraphClient.getRessurs(resource.getNavIdent())).thenReturn(Optional.of(nomResource));

        var result = service.getByNavIdent(resource.getNavIdent());

        assertThat(result).isSameAs(resource);
        assertThat(resource.getEmail()).isEqualTo(EMAIL);
        verify(nomClient, never()).save(any(Resource.class));
    }

    @Test
    void getResourceWhenNomIsUnavailable() {
        resource.setEmail(EMAIL);
        when(nomGraphClient.getRessurs(resource.getNavIdent()))
                .thenThrow(new ResourceAccessException("NOM unavailable"));

        var result = service.getByNavIdent(resource.getNavIdent());

        assertThat(result).isSameAs(resource);
        assertThat(resource.getEmail()).isEqualTo(EMAIL);
        verify(nomClient, never()).save(any(Resource.class));
    }

    @Test
    void saveFailureDoesNotChangeLocalResource() {
        var nomResource = RessursDto.builder().setEpost(EMAIL).build();
        var failure = new DataAccessResourceFailureException("Database unavailable");
        when(nomGraphClient.getRessurs(resource.getNavIdent())).thenReturn(Optional.of(nomResource));
        when(nomClient.save(any(Resource.class))).thenThrow(failure);

        assertThatThrownBy(() -> service.getByNavIdent(resource.getNavIdent())).isSameAs(failure);
        assertThat(resource.getEmail()).isNull();
    }
}
