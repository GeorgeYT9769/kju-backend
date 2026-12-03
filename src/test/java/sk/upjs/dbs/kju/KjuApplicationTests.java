package sk.upjs.dbs.kju;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "api.password=test-password")
class KjuApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Test
    void contextLoads() {
    }

    @Test
    void apiRequestWithoutPasswordIsUnauthorized() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

        mockMvc.perform(get("/branches"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiRequestWithPasswordReachesController() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

        mockMvc.perform(post("/branches")
                        .header("X-API-Password", "test-password")
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\" \",\"code\":\"CTR\"}"))
                .andExpect(status().isBadRequest());
    }

}
