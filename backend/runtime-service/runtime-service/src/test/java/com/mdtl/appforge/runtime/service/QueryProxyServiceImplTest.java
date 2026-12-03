package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.client.DatasourceClient;
import com.mdtl.appforge.runtime.service.impl.QueryProxyServiceImpl;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QueryProxyServiceImplTest {

    @Test
    void forwardsParamsToDatasourceService() {
        DatasourceClient client = mock(DatasourceClient.class);
        JsonNode result = JsonMapper.builder().build().readTree("{\"rowCount\":1,\"rows\":[{\"a\":1}]}");
        when(client.execute("t1", 9L, Map.of("id", 1))).thenReturn(result);

        assertThat(new QueryProxyServiceImpl(client).run("t1", 5L, 9L, Map.of("id", 1)).path("rowCount").asInt())
                .isEqualTo(1);
    }
}
