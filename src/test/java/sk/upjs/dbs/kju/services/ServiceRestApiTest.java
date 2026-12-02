package sk.upjs.dbs.kju.services;

import org.junit.jupiter.api.Test;
import sk.upjs.dbs.kju.exceptions.BadRequestException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ServiceRestApiTest {

    @Test
    void createsServiceWithNormalizedNameAndPrefix() throws Exception {
        ServiceDao serviceDao = mock(ServiceDao.class);
        var api = new ServiceRestApi(serviceDao);
        var createdService = new Service(2, "Packages", 'P', true);
        when(serviceDao.create("Packages", 'P')).thenReturn(createdService);

        var result = api.createService(new ServiceRestApi.CreateServiceRequest(" Packages ", 'p'));

        assertEquals(createdService, result);
        verify(serviceDao).create("Packages", 'P');
    }

    @Test
    void rejectsInvalidServicePrefix() {
        ServiceDao serviceDao = mock(ServiceDao.class);
        var api = new ServiceRestApi(serviceDao);

        assertThrows(BadRequestException.class,
                () -> api.createService(new ServiceRestApi.CreateServiceRequest("Packages", '1')));
        verifyNoInteractions(serviceDao);
    }
}